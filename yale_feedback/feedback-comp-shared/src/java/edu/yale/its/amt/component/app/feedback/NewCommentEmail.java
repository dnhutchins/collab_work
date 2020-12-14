package edu.yale.its.amt.component.app.feedback;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Properties;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.sakaiproject.component.cover.ServerConfigurationService;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.site.api.Site;
import org.sakaiproject.site.api.SitePage;
import org.sakaiproject.site.api.ToolConfiguration;
import org.sakaiproject.site.cover.SiteService;
import org.sakaiproject.tool.cover.ToolManager;
import org.sakaiproject.user.api.User;

public class NewCommentEmail {

  private static final int SITE_DESCRIPTION_DISPLAY_LENGTH = 20;

  private Properties props;

  public static final String newline = "<BR>\r\n"; // System.getProperty("line.separator");\r\n

  public static final String space = " ";

  private String siteId;

  // UVa flag to enable immediateEmailNotification
  // Set this to false for the default tool behavior.  If true, an email is
  // sent immediately to the site instructor/owner when an anonymous comment
  // is submitted.
  private static final boolean IMMEDIATE_EMAIL_NOTIFY = true;

  // UVa change for immediate email notification
  private String commentText = "";

  // UVa change to include user email in "To" email header
  List<User> sakaiUsers = new ArrayList<User>();

  private static Log log = LogFactory.getLog(NewCommentEmail.class);

  public NewCommentEmail(String siteId, Properties props) {
    this.siteId = siteId;
    this.props = props;
  }

  /**
   * UVa ctor to pass in user's feedback text, and list of User objects representing valid viewers
   * of the anonymous feedback (i.e. instrutors and owners).
   */
  public NewCommentEmail(String siteId, Properties props, String text, List<User> users) {
    this.siteId = siteId;
    this.props = props;
    this.commentText = text;
    this.sakaiUsers = users;

    // UVa debug logging
    log.info("***NewCommentEmail.ctor(): commentText: " + text);
  }

  public List<String> getHeader() {
    List<String> rv = new ArrayList<String>();
    // Set the content type of the message body to HTML
    rv.add("Content-Type: text/html; charset=UTF-8");
    rv.add(
        "Subject: "
            + MessageFormat.format(
                props.getProperty("emailSubject"), new Object[] {getSiteTitle()}));
    rv.add(
        "From: "
            + getServiceName()
            + " <"
            + ServerConfigurationService.getString(
                "setup.request",
                props.getProperty("noReply@") + ServerConfigurationService.getServerName())
            + ">");

    // UVa: get the user(s) email address(es) to add (comma separated) to the header's To: list
    String userEmails = "";
    Iterator usersIter = this.sakaiUsers.iterator();
    while (usersIter.hasNext()) {
      // get the user email and append to string
      User user = (User) usersIter.next();
      if (usersIter.hasNext()) {
        userEmails = userEmails.concat(user.getEmail() + ", ");
      } else { // don't append comma
        userEmails = userEmails.concat(user.getEmail());
      }
    }
    log.info("***NewCommentEmail.getHeader(): add To: " + userEmails);
    rv.add("To: " + userEmails);

    // UVa
    log.info("***NewCommentEmail.getHeader(): rv: " + rv.toString());

    return rv;
  }

  /** {@inheritDoc} */
  public String getMessage() {

    StringBuilder message = new StringBuilder();

    Object[] params =
        new Object[] {getSiteTitleWithQuote(), getServiceName(), getAccessFeedBackMessages()};
    message.append(newline + MessageFormat.format(props.getProperty("emailText"), params));

    /* footer */
    message.append(newline + newline + getFooterWithAccessUrl(newline));

    return message.toString();
  }

  /** {@inheritDoc} UVa enhancement to send immediate email */
  public String getImmediateMessage() {

    StringBuilder message = new StringBuilder();

    Object[] params =
        new Object[] {getSiteTitleWithQuote(), getServiceName(), getAccessFeedBackMessages()};
    message.append(newline + MessageFormat.format(props.getProperty("emailTextImmediate"), params));

    /* add comment text here */
    message.append(newline + this.commentText);

    /* footer */
    message.append(newline + newline + getFooterWithAccessUrl(newline));

    // UVa debug logging
    log.info("***NewCommentEmail.getImmediateMessage(): message: " + message.toString());

    return message.toString();
  }

  /* footer for the email */
  private String getFooterWithAccessUrl(String newline) {
    String rv = new String("");

    /* tag the message - HTML version */
    if (IMMEDIATE_EMAIL_NOTIFY) {
      Object[] params =
          new Object[] {
            getServiceName(),
            "<a href=\"" + getServiceNameURL() + "\">" + getServiceNameURL() + "</a>",
            getSiteTitle(),
            "<a href=\"" + getSiteAccessUrl() + "\">" + getSiteAccessUrl() + "</a>",
            newline
          };
      rv =
          newline
              + props.getProperty("separator")
              + newline
              + MessageFormat.format(props.getProperty("body.footer.text"), params)
              + newline;
    } else {
      Object[] params =
          new Object[] {
            getServiceName(),
            "<a href=\"" + getSiteAccessUrl() + "\">" + getSiteAccessUrl() + "</a>",
            getSiteTitle(),
            newline
          };
      rv =
          newline
              + props.getProperty("separator")
              + newline
              + MessageFormat.format(props.getProperty("body.footer.text"), params)
              + newline;
    }
    return rv;
  }

  private String getAccessFeedBackMessages() {
    String st =
        "<a href=\"" + getSiteAccessUrl() + "\">" + props.getProperty("view.site.tool") + "</a>";
    return st;
  }

  /* get the site name */
  protected String getSiteTitle() {
    String title = "";
    try {
      title = SiteService.getSite(this.siteId).getTitle();
    } catch (IdUnusedException e) {
      log.warn(e.getMessage());
    }
    // UVa enhancement - do not include the short description
    if (!IMMEDIATE_EMAIL_NOTIFY) {
      title += getShortDescription(this.siteId);
    }
    return title;
  }

  /* get the site name with a quotation mark */
  protected String getSiteTitleWithQuote() {
    return "\"" + getSiteTitle() + "\"";
  }

  /* get the link to access the current-site signup tool page in a site */
  protected String getSiteAccessUrl() {
    // TODO May have efficiency issue with getPageId
    String siteUrl =
        ServerConfigurationService.getPortalUrl()
            + "/site/"
            + this.siteId
            + "/page/"
            + getSitePageId(siteId);
    return siteUrl;
  }

  /* get the link to access corresponding site - signup tool page in a site */
  protected String getSiteAccessUrl(String targetSiteId) {
    // TODO May have efficiency issue with getPageId
    String siteUrl =
        ServerConfigurationService.getPortalUrl()
            + "/site/"
            + targetSiteId
            + "/page/"
            + getSitePageId(siteId);
    return siteUrl;
  }

  /**
   * Make first letter of the string to Capital letter
   *
   * @param st a string value
   * @return a string with a first capital letter
   */
  protected String makeFirstCapLetter(String st) {
    String temp = "";
    if (st != null && st.length() > 0) temp = st.substring(0, 1).toUpperCase() + st.substring(1);

    return temp;
  }

  private String getShortDescription(String siteId) {
    Site site;
    try {
      site = SiteService.getSite(siteId);
    } catch (IdUnusedException e) {
      return "";
    }
    String shortDescription = "";
    if (site.getShortDescription() != null && !"".equals(site.getShortDescription())) {
      shortDescription = site.getShortDescription();
      if (shortDescription.length() > SITE_DESCRIPTION_DISPLAY_LENGTH)
        shortDescription = shortDescription.substring(0, 20);
      shortDescription = ": " + shortDescription;
    }
    return shortDescription;
  }

  /** {@inheritDoc} */
  protected String getSitePageId(String siteId) {
    try {
      Site appliedSite = SiteService.getSite(siteId);
      // TODO hardcoded here!!!
      String feedBackToolId = ToolManager.getTool("yale.feedback").getId();

      SitePage page = null;
      List pageList = appliedSite.getPages();
      for (int i = 0; i < pageList.size(); i++) {
        page = (SitePage) pageList.get(i);
        List pageToolList = page.getTools();
        if (pageToolList != null && !pageToolList.isEmpty()) {
          /* take first one only for efficiency */
          ToolConfiguration toolConf = (ToolConfiguration) pageToolList.get(0);
          if (toolConf != null) {
            String toolId = toolConf.getToolId();
            if (toolId.equalsIgnoreCase(feedBackToolId)) {
              return page.getId();
            }
          }
        }
      }
    } catch (Exception e) {
      log.warn("Failed to get current page id");
    }
    return "";
  }

  private static String myServiceName = null;

  private String getServiceName() {
    /* first look at email bundle since it's not a Sakai core tool yet */
    if (myServiceName == null) {
      myServiceName = ServerConfigurationService.getString("ui.service", "Sakai Service");
    }

    return myServiceName;
  }

  // UVa enhancement for footer message wording
  private static String myServiceNameURL = null;

  private String getServiceNameURL() {
    /* first look at email bundle since it's not a Sakai core tool yet */
    if (myServiceNameURL == null) {
      myServiceNameURL = ServerConfigurationService.getServerUrl();
    }
    return myServiceNameURL;
  }
}
