/*
 * FeedbackNotifyJob.java
 *
 * Created on June 19, 2008
 *
 */

package edu.yale.its.amt.component.app.feedback;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.sakaiproject.authz.api.AuthzGroupService;
import org.sakaiproject.db.cover.SqlService;
import org.sakaiproject.email.api.EmailService;
import org.sakaiproject.site.api.Site;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.user.api.User;
import org.sakaiproject.user.api.UserDirectoryService;

/** @author afz2 ( a.la. OciSyncJob ) */
public class FeedbackNotifyJob implements Job {

  private static final Log LOGGER = LogFactory.getLog(FeedbackNotifyJob.class);

  private Properties props = new Properties();

  private ResourceBundle rb;

  private Connection conSakai = null;

  private EmailService emailService;

  private SiteService siteService = null;

  private AuthzGroupService ags = null;

  private UserDirectoryService userDirectoryService;

  private static final long ONEDAY = 24 * 60 * 60 * 1000; // milli-seconds;

  // main hashmap of Syllabus URLs by title
  Map allSites = new HashMap();

  /** Creates a new instance */
  public FeedbackNotifyJob() {}

  /** init method */
  public void init() {
    try {
      InputStream is = getClass().getResourceAsStream("feedbacknotify.properties");
      props.load(is);
    } catch (IOException e) {
      LOGGER.error("FeedbackNotifyJob.ERROR reading properties file");
      return;
    }
  }

  /** destroy method */
  public void destroy() {}

  public EmailService getEmailService() {
    return emailService;
  }

  public void setEmailService(EmailService emailService) {
    this.emailService = emailService;
  }

  public UserDirectoryService getUserDirectoryService() {
    return userDirectoryService;
  }

  public void setUserDirectoryService(UserDirectoryService userDirectoryService) {
    this.userDirectoryService = userDirectoryService;
  }

  public void setSiteService(SiteService service) {
    siteService = service;
  }

  public void setGroupService(AuthzGroupService iags) {
    this.ags = iags;
  }

  public void execute(JobExecutionContext arg0) throws JobExecutionException {
    LOGGER.info("Starting Feedback Notification job");

    // Query for new comments
    PreparedStatement st1 = null;
    try {

      // Get Connection to Sakai Database
      // conSakai = getSakaiConnection();
      conSakai = borrowSqlConnection();

      // conSakai.setAutoCommit(false);

      // get all unread Feedback Comments
      st1 =
          conSakai.prepareStatement(
              " select distinct site_id from yu_anonymous_feedback where status_code = 'N' and post_date > ? and hidden = 0");

      java.sql.Date sqlDate = new java.sql.Date((new java.util.Date()).getTime() - ONEDAY);
      st1.setDate(1, sqlDate);

      LOGGER.info("Executing Feedback Query");

      // execute Sakai query
      ResultSet rs1 = st1.executeQuery();

      String site_id = null;
      String viewerPermission = FeedbackServiceImpl.VIEWER;

      while (rs1.next()) { // traverse result set

        StringBuilder toAddress = new StringBuilder();

        site_id = rs1.getString("site_id");
        String gid = "/site/" + site_id;
        String siteName = null;
        String siteTitle = null;

        if (siteService.siteExists(site_id)) {

          Site site = siteService.getSite(site_id);

          Set viewers = site.getUsersIsAllowed(viewerPermission);

          // Set members = site.getMembers();
          Iterator vit = viewers.iterator();

          List<User> sakaiUsers = new ArrayList<User>();
          while (vit.hasNext()) {

            // Member imemb = (Member) mit.next();
            // String uid = imemb.getUserId();

            String uid = (String) vit.next();

            boolean canDo = this.ags.isAllowed(uid, viewerPermission, gid);
            if (canDo) {
              // get email address
              User usr = userDirectoryService.getUser(uid);
              sakaiUsers.add(usr);
              // String userName = usr.getDisplayName();
            }
          }

          if (!sakaiUsers.isEmpty()) { // Compose and send email

            NewCommentEmail email = new NewCommentEmail(site_id, this.props);

            // emailService.send(fromAddress, toAddress.toString(), subject, content, null, null,
            // null);
            emailService.sendToUsers(sakaiUsers, email.getHeader(), email.getMessage());
          }

        } else {
          LOGGER.info("Feedback site: " + site_id + " DOES NOT EXIST AND NO EMAIL SENT AWAY");
        }
      } // end travers result set

      rs1.close();
    } catch (SQLException s) {
      LOGGER.error(s + " " + s.getMessage());
    } catch (Exception e) {
      LOGGER.error(e + " " + e.getMessage());
    } finally {
      if (st1 != null) {
        try {
          st1.close();
        } catch (SQLException ex) {
          // nothing
        }
      }
      returnConnection(conSakai);
    }

    LOGGER.info("Completed Feedback Notification job");
  }

  /** get DB connection from Sakai pool */
  private Connection borrowSqlConnection() throws SQLException {
    return SqlService.borrowConnection();
  }

  /** return connection to Sakai pool */
  private void returnConnection(Connection giveback) {
    SqlService.returnConnection(giveback);
  }
}
