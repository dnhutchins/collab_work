package org.sakaiproject.user.impl;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Vector;
import java.util.stream.Collectors;
import org.apache.commons.lang.ArrayUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.sakaiproject.component.cover.ServerConfigurationService;
import org.sakaiproject.user.api.Authentication;
import org.sakaiproject.user.api.AuthenticationException;
import org.sakaiproject.user.api.Evidence;
import org.sakaiproject.user.api.ExternalTrustedEvidence;
import org.sakaiproject.user.api.IdPwEvidence;

/**
 * An Authentication component working with the UserDirectoryService.
 *
 * <p>This subclass blocks user authentication attempts for all but "required" users, based on
 * Apache directives. Required users include those directly configured to be allowed, and also those
 * indirectly configured by their belonging to configured groups.
 *
 * <p>This blocked authentication is effectively the same as failed user authentication. Required
 * users are passed in the sense of allowing them authn attempts, but must still then pass the usual
 * authentication.
 *
 * <p>This covers both container logins and guest/admin xlogins, and also webdav auth. An admin user
 * among required users can nevertheless do a su-login to a user who would be blocked from login by
 * this code.
 *
 * @see https://httpd.apache.org/docs/2.4/mod/mod_authz_core.html
 * @author Bill Niebel <wdn5e@virginia.edu>
 */
public abstract class RestrictedUserAuthnComponent extends UserAuthnComponent {
  static Log M_log = LogFactory.getLog(RestrictedUserAuthnComponent.class);

  static final String[] COMMENT_PREFIXES = new String[] {"#", "//"};

  /* whether this subclass is active.  if not, allow user ids to pass through to super.authenticate().
   */
  private boolean authnRestrict = false;

  /* allow these user ids to pass through to super.authenticate(). All others are blocked and so fail authn immediately.
   */
  private Set<String> usersAllowedAuthn = null;

  /**
   * Finds the position in the input line of the leftmost instance of each string delimiter which
   * could divide content from comment. Among these, the leftmost of the various delimiters begins
   * the actual full (longest) comment. The input line string preceding that comment is the content
   * to return.
   *
   * @param line text string, ending optionally in a comment
   * @param commentPrefixes strings which can begin comment = delimiters which can separate content
   *     from comment
   * @return contents before the first-occurring comment prefix
   */
  String getContent(String line, String[] commentPrefixes) {
    final String method = "getContent()";
    try {
      M_log.debug(method + " enter => {");

      line = line == null ? "" : line.trim();
      M_log.debug(method + " trimmed line=[" + line + "]");

      String content = line;
      String comment = "";

      for (String commentPrefix : commentPrefixes) {
        M_log.debug(method + " consider comment prefix=" + commentPrefix);
        if (StringUtils.startsWith(line, commentPrefix)) {
          content = "";
          comment = line;
          break;
        }
        if (!StringUtils.contains(line, commentPrefix)) {
          continue;
        }
        M_log.debug(method + " " + commentPrefix + " seen at " + line.indexOf(commentPrefix));

        String localContent = StringUtils.substringBefore(line, commentPrefix);
        if (localContent.length() < content.length()) {
          content = localContent;
          comment = commentPrefix + StringUtils.substringAfter(line, commentPrefix);
          M_log.debug(method + " new shortest-seen content=[" + content + "]");
          M_log.debug(method + " new longest-seen comment=[" + comment + "]");
        }
      }
      content = content.trim();
      M_log.debug(
          method
              + " returning content.trim()=["
              + content
              + "], discarding comment=["
              + comment
              + "]");
      return content;
    } finally {
      M_log.debug(method + " }  => exit");
    }
  }

  /**
   * Reads a single text file.
   *
   * @param path file system path to the text file
   * @return the lines from the file, retaining original order
   * @throws IOException
   */
  List<String> readFile(String path) throws IOException {
    final String method = "readFile()";
    try {
      M_log.debug(method + " enter => {");
      M_log.debug(method + " about to read " + path + " . . .");
      BufferedReader br = null;
      try {
        br = new BufferedReader(new FileReader(path));
      } catch (IOException e) {
        M_log.error(method + " couldn't open " + path);
        throw e;
      }

      List<String> lines = new Vector<String>();
      try {
        String line;
        int nLines = 0;
        while ((line = br.readLine()) != null) {
          lines.add(line);
          M_log.debug(method + " line(" + ++nLines + ")=" + line);
        }
        M_log.info(method + " read " + nLines + " lines from " + path);
      } catch (IOException e) {
        M_log.error(method + " couldn't read " + path);
        throw e;
      } finally {
        try {
          br.close();
        } catch (IOException e) {
          M_log.warn(method + " couldn't close " + path + ", threw e=" + e);
        }
      }
      return lines;
    } finally {
      M_log.debug(method + " }  => exit");
    }
  }

  /**
   * Expands groups which are allowed authn attempts into their constituent users, and includes
   * these among users allowed authn attempts. This init-phase setup enables authn-time processing
   * to check authn access for all users uniformly, whether their access is defined directly as a
   * user or indirectly as a group belonged to. Order of multiple calls does not effect results.
   *
   * <p>groupsAllowed values are set to TRUE if that group (identified by the corresponding key) is
   * found defined in input "inlines". otherwise, its values are unmodified here. so after all
   * needed calls, values show groups which were in fact processed.
   *
   * <p>Example line from input "inlines" follows: group7: user1 user2 user3
   *
   * @param usersAllowed users who will be allowed authn attempts. updated here, adds only.
   * @param groupsAllowedAuthn groups of users whose members will be allowed authn attempts. keys
   *     only read here. values sometimes updated.
   * @param groupsExpanded groups actually used to allow auth, used in one of the calls to this
   *     method (there will be 1 call per groupDef file)
   * @param inlines text lines, each listing the users who are members of one named group. only
   *     read, not updated, here.
   */
  private void expandGroups(
      Set<String> usersAllowedAuthn,
      Set<String> groupsAllowedAuthn,
      Set<String> groupsExpanded,
      List<String> inlines)
      throws Exception {
    final String method = "expandGroups()";
    try {
      M_log.debug(method + " enter => {");
      int nLines = 0;
      for (String line : inlines) {
        nLines++;
        String linemsg = " line(" + nLines + ")=" + line;
        M_log.debug(method + linemsg);

        String cleanedLine = getContent(line, COMMENT_PREFIXES);
        String cleanedLineMsg = " cleanedLine=[" + cleanedLine + "]";
        M_log.debug(method + cleanedLineMsg);

        String groupDefined, membersString;
        String[] members;
        {
          String[] parts;
          {
            if ("".equals(cleanedLine)) {
              M_log.debug(method + " skipping blank cleanedLine");
              continue;
            }
            parts = cleanedLine.split(":");
            M_log.debug(method + " parts.length=" + parts.length);
          }
          if (parts.length != 2) {
            M_log.error(method + linemsg);
            throw new Exception(
                "skipping unexpected parts.length=" + parts.length + cleanedLineMsg);
          }
          groupDefined = parts[0].trim();
          membersString = parts[1].trim();
          members = membersString.split("[ \t]+");
        }

        if (groupsAllowedAuthn.contains(groupDefined)) {
          // this allows an audit later to warn about which groups were allowed but never defined
          groupsExpanded.add(groupDefined);
          M_log.info(
              method + " expanding group=" + groupDefined + ", which has members=" + membersString);
          for (String member : members) {
            usersAllowedAuthn.add(member);
            M_log.debug(method + " added user=" + member + " from group=" + groupDefined);
          }
        } else {
          // safe config file editing error, but give it some visibility
          M_log.warn(
              method
                  + " not expanding group="
                  + groupDefined
                  + ", which has members="
                  + membersString);
        }
      }
    } finally {
      M_log.debug(method + " }  => exit");
    }
  }

  /**
   * initialize for this subclass, including calling super.init()
   *
   * <p>Reads configuration needed for the single overridden method. call super.init() and let it do
   * all other class initialization.
   *
   * <p>Get sakai properties for n config files to read and associated n regex patterns. Read m>=n
   * sections of those files.
   *
   * <p>Over all sections, directly get users to allow authentication attempts. This is by Apache
   * "Require user . . ." directive.
   *
   * <p>Within each section individually, indirectly get users to allow authentication attempts, by
   * virtue of their group memberships. This is by Apache "Require group . . ." directive.
   *
   * <p>Group memberships are defined in external file(s). This is by Apache "AuthGroupFile . . ."
   * directive.
   *
   * <p>The AuthGroupFile is required only if "Require group" is used, and is effective only in the
   * section in which it appears. The same file path may appear, though, in multiple sections.
   * Multiple AuthGroupFile directives are allowed per section and all their lookups used, though
   * more than one is unexpected.
   *
   * <p>All users over all sections, directly or indirectly configured, are allowed authentication
   * attempts. There is no configuration to give exceptions. So the order of the sections as
   * configured doesn't matter.
   */
  @Override
  public void init() {
    final String method = "init()";
    init:
    try {
      M_log.debug(method + " enter => {");

      authnRestrict = ServerConfigurationService.getBoolean("authn.restrict", false);
      if (!authnRestrict) {
        this.usersAllowedAuthn = null; // added precaution to prevent inadvertent filtering
        M_log.info(method + " property 'authn.restrict' false or not found");
        break init;
      }

      /* for failsafe operation:
       * if this init() method code doesn't complete / throws an exception,
       * this empty set will cause authenticate() to block all users from authn attempts.
       * it's important to instantiate it here instead of at its declaration,
       * in case init() is called again without first reloading this class.
       */
      this.usersAllowedAuthn = new HashSet();

      Set<String> usersAllowedAuthn = new HashSet<String>(); // these users are allowed.
      Set<String> groupsAllowedAuthn =
          new HashSet<String>(); // user members of these groups are allowed
      Set<String> groupsExpanded = new HashSet<String>(); // these groups have been expanded
      Set<String> groupDefPaths = new HashSet<String>(); // get group memberships from these files

      usersAllowedAuthn.addAll(
          Arrays.asList(
              ArrayUtils.nullToEmpty(
                  ServerConfigurationService.getStrings("authn.allowed.users"))));
      groupsAllowedAuthn.addAll(
          Arrays.asList(
              ArrayUtils.nullToEmpty(
                  ServerConfigurationService.getStrings("authn.allowed.groups"))));
      List<String> authnGroupsFiles =
          Arrays.asList(
              ArrayUtils.nullToEmpty(
                  ServerConfigurationService.getStrings("authn.allowed.groupfiles")));
      authnGroupsFiles =
          authnGroupsFiles
              .stream()
              .map(s -> ServerConfigurationService.getSakaiHomePath() + s)
              .collect(Collectors.toList());
      groupDefPaths.addAll(authnGroupsFiles);

      M_log.info(
          "after parse(), usersAllowedAuthn.size()="
              + usersAllowedAuthn.size()
              + " groupsAllowedAuthn.size()="
              + groupsAllowedAuthn.size()
              + " groupDefPaths.size()="
              + groupDefPaths.size());

      if (groupDefPaths.size() < 1) {
        String msg = method + " no AuthGroupFiles to expand";
        if (groupsAllowedAuthn.size() < 1) {
          msg += " (and no groups used)";
          M_log.info(msg);
        } else {
          msg += " (but " + groupsAllowedAuthn.size() + " groups used)";
          M_log.error(msg);
          throw new Exception(msg);
        }
      } else {
        if (groupsAllowedAuthn.size() < 1) {
          String msg = method + " no groups used so none to expand";
          M_log.debug(msg);
        } else {
          for (String groupDefPath : groupDefPaths) {
            String msg = method + " expanding groups to users using " + groupDefPath;
            if (groupDefPaths.size() == 1) { // expected
              M_log.info(msg);
            } else { // unexpected but thought ok
              M_log.warn(msg);
            }
            List<String> fileLines = readFile(groupDefPath);
            expandGroups(usersAllowedAuthn, groupsAllowedAuthn, groupsExpanded, fileLines);
            M_log.debug(
                "after expandGroups(), usersAllowedAuthn.size()="
                    + usersAllowedAuthn.size()
                    + " groupsAllowedAuthn.size()"
                    + groupsAllowedAuthn.size()
                    + " fileLines.size()"
                    + fileLines.size());
          }
          for (String groupAllowedAuthn : groupsAllowedAuthn) {
            if (!groupsExpanded.contains(groupAllowedAuthn)) {
              M_log.warn(
                  method
                      + " referenced group="
                      + groupAllowedAuthn
                      + " wasn't found in any groupDefPaths");
            }
          }
        }
      }

      /* for failsafe operation:
       * only now at successful and complete init()
       * replace initially empty set with the local data structure as initialized
       */
      this.usersAllowedAuthn = usersAllowedAuthn;

      StringBuffer usersString = new StringBuffer();
      String sep = "";
      for (String userAllowedAuthn : this.usersAllowedAuthn) {
        usersString.append(sep + userAllowedAuthn);
        sep = ",";
      }
      M_log.info(method + " restricted to users=" + usersString);

    } catch (Throwable th) { // can't throw this further, since the inherited signature doesn't
      M_log.fatal(method + " " + th.getMessage(), th);
      M_log.fatal(method + " initialization failed due to errors");
    } finally {
      super.init();
      M_log.debug(method + " }  => exit");
    }
  }

  /**
   * Block authentication attempts unless user is allowed by configuration.
   *
   * <p>Filter user authentication attempts, allowing only configured users to pass to super method
   * for actual authentication. Users to pass are configured directly, or indirectly by group
   * membership, using the same format as Apache restrictions.
   *
   * @param e evidence to authenticate
   * @return super.authenticate()
   * @throws AuthenticationException if user is not configured to allow authentication (including
   *     init failure)
   * @see https://httpd.apache.org/docs/2.4/mod/mod_authz_core.html
   */
  @Override
  public Authentication authenticate(Evidence e) throws AuthenticationException {
    final String method = "authenticate()";
    try {
      M_log.debug(method + " enter => {");

      String id = null;
      if (e instanceof IdPwEvidence) {
        id = ((IdPwEvidence) e).getIdentifier();
      } else if (e instanceof ExternalTrustedEvidence) {
        id = ((ExternalTrustedEvidence) e).getIdentifier();
      }
      String msg = " user=" + id;

      if (authnRestrict) {
        M_log.debug(method + " configuration active");

        msg += " usersAllowedAuthn.size()=" + usersAllowedAuthn.size();
        if (id == null
            || "".equals(id)
            || !usersAllowedAuthn.contains(id)) { // isEmpty() is covered
          msg = method + " block" + msg;
          M_log.warn(msg); // draw attn to bad behavior, config, or code
          throw new AuthenticationException("authn-blocked");
        }
      } else {
        M_log.debug(method + " configuration inactive");
      }

      msg = method + " pass" + msg;
      M_log.debug(msg);
      return super.authenticate(e);
    } finally {
      M_log.debug(method + " }  => exit");
    }
  }
}
