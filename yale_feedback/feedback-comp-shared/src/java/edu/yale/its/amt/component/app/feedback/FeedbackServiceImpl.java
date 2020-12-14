/**
 * ******************************************************************************** $URL:
 * https://sakai-svn.its.yale.edu/svn/feedback/branches/2-6/feedback-comp-shared/src/java/edu/yale/its/amt/component/app/feedback/FeedbackServiceImpl.java
 * $ $Id: FeedbackServiceImpl.java 4266 2009-05-21 13:13:14Z afz2 $
 * **********************************************************************************
 *
 * <p>Copyright (c) 2007, 2008 Yale University
 *
 * <p>Licensed under the Educational Community License, Version 1.0 (the "License"); you may not use
 * this file except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.opensource.org/licenses/ecl1.php
 *
 * <p>Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * <p>********************************************************************************
 */
package edu.yale.its.amt.component.app.feedback;

import edu.yale.its.amt.app.feedback.CommentDAO;
import edu.yale.its.amt.app.feedback.FeedbackService;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.sakaiproject.authz.api.AuthzGroupService;
import org.sakaiproject.authz.api.Role;
import org.sakaiproject.authz.cover.SecurityService;
import org.sakaiproject.email.api.EmailService;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.site.api.Site;
import org.sakaiproject.site.cover.SiteService;
import org.sakaiproject.tool.api.Placement;
import org.sakaiproject.tool.api.SessionManager;
import org.sakaiproject.tool.api.ToolManager;
import org.sakaiproject.tool.api.ToolSession;
import org.sakaiproject.user.api.User;
import org.sakaiproject.user.api.UserDirectoryService;

/** @author afz2 */
public class FeedbackServiceImpl implements FeedbackService {

  public static String VIEWER = "feedback.view";
  public static String AUTHOR = "feedback.create";
  public static String DELETOR = "feedback.delete";

  // private String userRole = null;
  // private String userSite = null;
  private boolean doingTimeStamps = true;

  // Dependencies
  private CommentDAO dao = null;
  private ToolManager tm = null;
  private SessionManager sm = null;
  private AuthzGroupService ags = null;

  // logger
  private static Log logger = LogFactory.getLog(FeedbackServiceImpl.class);

  // UVa flag to enable immediateEmailNotification
  // Set this to false for the default tool behavior.  If true, an email is
  // sent immediately to the site instructor/owner when an anonymous comment
  // is submitted.
  private static final boolean IMMEDIATE_EMAIL_NOTIFY = true;

  // UVa
  private Properties props = new Properties();
  private EmailService emailService;
  private UserDirectoryService userDirectoryService;

  /** Dependency injection of dao */
  public void setCommentDAO(CommentDAO idao) {
    this.dao = idao;
  }

  /** Dependency injection of ToolManager */
  public void setToolManager(ToolManager itm) {
    this.tm = itm;
  }

  /** Dependency injection of SessionManager */
  public void setSessionManager(SessionManager ism) {
    this.sm = ism;
  }

  /** Dependency injection of AuthzGroupService */
  public void setGroupService(AuthzGroupService iags) {
    this.ags = iags;
  }

  /** Dependency injection of UserDirectoryService UVa enhancement. */
  public void setUserDirectoryService(UserDirectoryService uds) {
    this.userDirectoryService = uds;
  }

  /** Dependency injection of EmailService UVa enhancement. */
  public void setEmailService(EmailService eds) {
    this.emailService = eds;
  }

  /** init dependencies UVa enhanced to get properties. */
  public void init() {
    if (IMMEDIATE_EMAIL_NOTIFY) {
      // get the properties
      try {
        InputStream is = getClass().getResourceAsStream("feedbacknotify.properties");
        props.load(is);
      } catch (IOException e) {
        logger.error("FeedbackServiceImpl.ERROR reading properties file");
        return;
      }
    }
  }
  /** destroy UVa addition when issues arose with Sakai 10.2. */
  public void destroy() {
    return;
  }

  /** get Sakai userid */
  public String getUserId() {

    // Need Userid, permission, and AuthzGroup which is Site
    ToolSession session = sm.getCurrentToolSession();
    if (session == null) {
      return "session null";
    }
    String uid = session.getUserId();
    if (uid == null) {
      return "uid null";
    } else {
      return uid;
    }
  }

  /** get Current Site ID */
  public String getSiteId() {

    Placement placement = this.tm.getCurrentPlacement();
    String currentSiteId = placement.getContext();
    if (currentSiteId != null) {
      return currentSiteId;
    } else {
      return "";
    }
  }

  /** test a given permission */
  private boolean checkPermission(String permission) {

    String uid = getUserId();
    if (uid == null) {
      return false;
    }
    String currentSiteId = getSiteId();
    if (currentSiteId == null) {
      return false;
    }
    String gid = "/site/" + currentSiteId;
    boolean canDo = this.ags.isAllowed(uid, permission, gid);
    if (!canDo) {
      // find out if user is an admin. if so return true
      canDo = SecurityService.isSuperUser(uid);
    }
    return canDo;
  }

  /**
   * gets a specified tool parameter specified in tool xml as: <configuration name="parmname"
   * value="value"/>
   */
  public String getToolConfigParm(String parmName) {
    Placement placem = tm.getCurrentPlacement();
    String result = placem.getConfig().getProperty(parmName, "");
    return result;
  }

  public boolean addComment(String itext) {

    if (isAuthor()) {
      // UVa
      logger.info("***FeedbackServiceImpl.addComment(), isAuthor, comment: " + itext);

      String currentSiteId = getSiteId();
      FeedbackCommentImpl fc = new FeedbackCommentImpl(currentSiteId, itext);
      // if TimeStamps are enabled set a date
      if (isDoingTimestamps()) {
        fc.setPostDate(new Date());
      }

      dao.addUpdateComment(fc);
      // UVa
      logger.info("***FeedbackServiceImpl.addComment(), after dao.addUpdateComment");

      // --- begin UVA send immediate email to site instructor(s)/owners(s)
      if (IMMEDIATE_EMAIL_NOTIFY) {

        if (!sendEmailNotification(itext)) {
          logger.error(
              "Anonymous Feedback: error encountered attempting to send immediate email notification -- email not sent.");
          logger.error("                    Site Id: " + currentSiteId);
          logger.error("                    Anonymous comment text: " + itext);
        }
      }
      // --- end UVA send immediate email

      return true;
    } else {
      return false;
    } // not Author
  }

  /**
   * Send an immediate email notification when a comment is submitted. This is a UVa enhancement.
   */
  public boolean sendEmailNotification(String commentText) {

    logger.info("***FeedbackServiceImpl.sendEmailNotification(), now send email notification...");

    String viewerPermission = FeedbackServiceImpl.VIEWER;

    // get site Id
    Site site = null;
    String siteId = getSiteId();
    if (siteId.equals("")) {
      return false;
    }
    try {
      site = SiteService.getSite(siteId);
      logger.info(
          "***FeedbackServiceImpl.sendEmailNotification(), site object obtained for siteId "
              + siteId);
    } catch (IdUnusedException e) {
      logger.error(
          this
              + ".Yale FeedbackServiceImpl.sendEmailNotification(), unable to get Site object for siteId="
              + siteId);
      return false;
    }
    if (null == site) {
      logger.error(
          this
              + ".Yale FeedbackServiceImpl.sendEmailNotification(), Site object is null for siteId="
              + siteId);
      return false;
    }

    // get gid
    String gid = "/site/" + siteId;

    try {

      if (SiteService.siteExists(siteId)) {
        logger.error(
            this
                + ".Yale FeedbackServiceImpl.sendEmailNotification(), Site exists for siteId="
                + siteId);

        // get users in site allowed to view feedback (instructor, owner))
        Set viewers = site.getUsersIsAllowed(viewerPermission);
        if ((viewers != null) && (viewers.size() > 0)) {
          logger.info(
              "***FeedbackServiceImpl.sendEmailNotification(), we have viewers for the site: "
                  + viewers.size());
          Iterator vit = viewers.iterator();

          List<User> sakaiUsers = new ArrayList<User>();
          while (vit.hasNext()) {
            String uid = (String) vit.next();
            boolean canDo = this.ags.isAllowed(uid, viewerPermission, gid);
            if (canDo) {
              // get email address
              User usr = userDirectoryService.getUser(uid);
              if (usr != null) {
                logger.info(
                    "***FeedbackServiceImpl.sendEmailNotification(), get email addr for user (emailAddr): "
                        + usr.getDisplayName()
                        + " ("
                        + usr.getEmail()
                        + ")");
                sakaiUsers.add(usr);

              } else {
                logger.info("***FeedbackServiceImpl.sendEmailNotification(), usr is null");
                return false;
              }
            }
          }

          if (!sakaiUsers.isEmpty()) { // Compose and send email
            logger.info(
                "***FeedbackServiceImpl.sendEmailNotification(), now compose and send email...");

            // UVa
            NewCommentEmail email =
                new NewCommentEmail(siteId, this.props, commentText, sakaiUsers);

            logger.info(
                "***FeedbackServiceImpl.sendEmailNotification(), email text: "
                    + email.getImmediateMessage());

            if (emailService != null) {
              emailService.sendToUsers(sakaiUsers, email.getHeader(), email.getImmediateMessage());
            } else {
              logger.info("***FeedbackServiceImpl.sendEmailNotification(), emailService is null");
              return false;
            }
          }
        } else {
          logger.info(
              "***FeedbackServiceImpl.sendEmailNotification(), no users are allowed to view");
          return false;
        }
      } else {
        return false;
      } // if site exists

    } catch (Exception e) {
      logger.error(e + " " + e.getMessage());
      return false;
    }

    return true;
  }

  /** Hides a set of Comments */
  public void hideComments(Set commIds) {

    if ((commIds != null) && (commIds.size() > 0)) {
      dao.hideComments(commIds);
    }
  }

  /** Flags a set of Comments as read */
  public void readComments(Set commIds) {

    if ((commIds != null) && (commIds.size() > 0)) {
      dao.readComments(commIds);
    }
  }

  public List getComments() {
    String currentSiteId = getSiteId();
    return dao.listComments(currentSiteId);
  }

  /** determines if user can view comments */
  public boolean isViewer() {

    boolean isView = checkPermission(VIEWER);
    return isView;
  }

  /** determines if user can delete comments */
  public boolean isDeleter() {

    boolean isDeletor = checkPermission(DELETOR);
    return isDeletor;
  }

  /** determines if user can create comments */
  public boolean isAuthor() {

    boolean isAuthor = checkPermission(AUTHOR);
    return isAuthor;
  }

  /** determines if user is an Instructor */
  public boolean isInstructor() {
    // find users role, if instructor, we are good
    String uid = getUserId();
    if (uid == null) {
      return false;
    }
    String siteId = getSiteId();
    if (siteId.equals("")) {
      return false;
    }
    try {
      Site site = SiteService.getSite(siteId);
      Role role = site.getUserRole(uid);
      String irole = role.getId();
      if (irole.equalsIgnoreCase("instructor")) {
        return true;
      }
    } catch (IdUnusedException e) {
      logger.error(this + ".Yale FeedbackService.isInstructor()");
    }

    return false;
  }

  /** determines if user is a superuser */
  public boolean isAdmin() {
    String uid = getUserId();
    if (uid == null) {
      return false;
    }
    return SecurityService.isSuperUser(uid);
  }

  /** determines if configured to do timestamps */
  public boolean isDoingTimestamps() {
    String tsFlag = getToolConfigParm("feedback.timestamps");
    if (tsFlag.equalsIgnoreCase("false")) {
      doingTimeStamps = false;
    }
    return this.doingTimeStamps;
  }
}
