package org.sakaiproject.component.app.scheduler.jobs.addtohome;

import java.util.*;
import org.apache.commons.lang.StringUtils;
import org.quartz.JobExecutionException;
import org.sakaiproject.component.app.scheduler.jobs.AbstractConfigurableJob;
import org.sakaiproject.component.cover.ServerConfigurationService;
import org.sakaiproject.email.api.EmailService;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.site.api.Site;
import org.sakaiproject.site.api.SitePage;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.tool.api.Session;
import org.sakaiproject.tool.api.SessionManager;
import org.sakaiproject.tool.api.ToolManager;
import org.sakaiproject.user.api.User;
import org.sakaiproject.user.api.UserDirectoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AddToolToHomeSitesJob extends AbstractConfigurableJob {

  private static final Logger log = LoggerFactory.getLogger(AddToolToHomeSitesJob.class);

  protected SessionManager sessionManager;
  protected UserDirectoryService userDirectoryService;
  protected SiteService siteService;
  protected EmailService emailService;
  protected ToolManager toolManager;
  public static String TOOL_ID = "tool.id";
  public static String PAGE_TITLE = "page.title";
  public static String EMAIL_TO = "email.to";

  @Override
  public void runJob() throws JobExecutionException {
    final String toolId = getConfiguredProperty(TOOL_ID);
    final String pageTitle = getConfiguredProperty(PAGE_TITLE);
    final String emailTo = getConfiguredProperty(EMAIL_TO);
    boolean errors = false;

    // error checking
    if (StringUtils.isEmpty(toolId)) { // required param
      log.error("missing tool id to add to Home sites; aborting.");
      return;
    }
    if (StringUtils.isEmpty(pageTitle)) { // required param
      log.error("missing page title to add to Home sites; aborting.");
      return;
    }

    final String toolLogName = pageTitle + " (" + toolId + ")";
    log.info("Adding " + toolLogName + " to existing Home sites started.");

    startSession(); // start admin user session to allow updates to any my workspace sites

    int totalCount = 0;
    int count = 0;
    try {
      // get special users
      String config =
          ServerConfigurationService.getString("sakai.specialUsers", "admin,postmaster");
      String[] items = StringUtils.split(config, ',');
      // get the myworkspace site id for those users
      List<String> specialUserWSIds = new ArrayList<String>();

      for (Iterator<String> userIds = Arrays.asList(items).iterator(); userIds.hasNext(); ) {
        String myWorkspaceId = siteService.getUserSiteId(userIds.next());
        specialUserWSIds.add(myWorkspaceId);
      }

      // get a list of all myworkspace site ids (seems to only return sites for provided users)
      // since there is not a SelectionType for User sites, only for NON-User sites,
      // we must do it this two-step way. A filter of 'myworkspace' no longer works either.
      List<String> allSiteIds =
          siteService.getSiteIds(
              org.sakaiproject.site.api.SiteService.SelectionType.ANY,
              null,
              null,
              null,
              null,
              null);
      List<String> nonUserSiteIds =
          siteService.getSiteIds(
              org.sakaiproject.site.api.SiteService.SelectionType.NON_USER,
              null,
              null,
              null,
              null,
              null);
      HashSet<String> siteIdSet = new HashSet<String>(allSiteIds);
      siteIdSet.removeAll(nonUserSiteIds);

      // now add additional myworkspace sites for native sakai users
      List<User> users = userDirectoryService.getUsers();
      for (Iterator<User> i = users.iterator(); i.hasNext(); ) {
        User user = i.next();
        String myWorkspaceId = siteService.getUserSiteId(user.getId());

        if (siteIdSet.contains(myWorkspaceId)) {
          log.debug("Contains site for " + myWorkspaceId);
          continue;
        }

        try {
          Site siteEdit = siteService.getSite(myWorkspaceId);
          siteIdSet.add(siteEdit.getId());
        } catch (IdUnusedException e) {
          log.debug("No workspace for user: " + myWorkspaceId + ", skipping...");
          continue;
        }
      }

      // set up count
      totalCount = siteIdSet.size();

      // now add a page to each site, and the tool to that page
      for (Iterator<String> j = siteIdSet.iterator(); j.hasNext(); ) {
        String siteId = j.next();
        Site siteEdit = siteService.getSite(siteId);
        String pageId = null;

        // if the site is not for special user
        if (!specialUserWSIds.contains(siteId) && !siteService.isSpecialSite(siteId)) {
          SitePage sitePageEdit = null;
          // check whether there is already a page with the page title
          List<SitePage> pageList = siteEdit.getOrderedPages();

          for (Iterator<SitePage> iPageList = pageList.iterator(); iPageList.hasNext(); ) {
            SitePage iPage = iPageList.next();

            if (StringUtils.equalsIgnoreCase(pageTitle, iPage.getTitle())) {
              // found the right page
              pageId = iPage.getId();
              break;
            }
          }

          if (pageId != null) {
            log.debug("Page found for site:" + siteId + " with pageId=" + pageId);
          } else {
            sitePageEdit = siteEdit.addPage();
            pageId = sitePageEdit.getId();
            sitePageEdit.setTitle(pageTitle);
            sitePageEdit.setLayout(0); // single column
            sitePageEdit.setPopup(false);
            sitePageEdit.addTool(toolManager.getTool(toolId));
            siteService.save(siteEdit);
            log.debug("Page added for site:" + siteId);
            count++;
          }

          // get the saved site
          siteEdit = siteService.getSite(siteId);
          sitePageEdit = siteEdit.getPage(pageId);
          siteService.save(siteEdit);
        }
      }

      log.info(
          "Added "
              + toolLogName
              + " to "
              + String.valueOf(count)
              + " of "
              + String.valueOf(totalCount)
              + " Home sites.");
      sendEmail(emailTo, toolLogName, totalCount, count, "COMPLETED");
    } catch (Exception e) {
      log.error(
          "Exception occured while adding "
              + toolLogName
              + " for existing users : "
              + e.getMessage());
      errors = true;
      sendEmail(emailTo, toolLogName, totalCount, count, "FAILED");
    } finally {
      // clean up admin session
      sessionManager.getCurrentSession().invalidate();
    }

    String errorStatus = "without error";
    if (errors) errorStatus = "with errors";
    log.info("Adding " + toolLogName + " to existing Home sites finished " + errorStatus + ".");
  }

  /** Starts an admin user session */
  protected void startSession() {
    // start a session for admin so we have full permissions
    Session session = sessionManager.startSession();
    sessionManager.setCurrentSession(session);
    session.setUserEid("admin");
    session.setUserId("admin");
  }

  /**
   * Sends an email to address specified in jobs.admin.email in sakai.properties
   *
   * @totalusers - total count of myworkspace sites found in platform
   * @updatedcount - number of myworkspace sites updated as part of this job execution
   * @status - COMPLETED - if no error was encountered during update , FAILED- if any errors occur
   */
  protected void sendEmail(
      String emailTo, String tool, int totalusers, int updatedcount, String status) {
    if (StringUtils.isEmpty(emailTo)) return;

    StringBuilder builder = new StringBuilder();
    String text = null;
    text = String.format("Add " + tool + " for Existing Users Job Run status: " + status);
    builder.append(text).append('\n').append('\n');
    text = String.format("Total number of Home sites:" + totalusers);
    builder.append(text).append('\n').append('\n');
    text = String.format("Number of Home sites updated:" + updatedcount);
    builder.append(text).append('\n');
    final String emailText = builder.toString();
    final String emailSubject = "Status: Adding " + tool + " to Home Sites";
    List<String> additionalHeaders = new ArrayList<String>(1);
    String content_type = "Content-Type: text/plain; charset=UTF-8";
    additionalHeaders.add(content_type);

    emailService.send(emailTo, emailTo, emailSubject, emailText, emailTo, null, additionalHeaders);
  }

  public void setSessionManager(SessionManager sessionManager) {
    this.sessionManager = sessionManager;
  }

  public void setUserDirectoryService(UserDirectoryService userDirectoryService) {
    this.userDirectoryService = userDirectoryService;
  }

  public void setSiteService(SiteService siteService) {
    this.siteService = siteService;
  }

  public void setEmailService(EmailService emailService) {
    this.emailService = emailService;
  }

  public void setToolManager(ToolManager toolManager) {
    this.toolManager = toolManager;
  }
}
