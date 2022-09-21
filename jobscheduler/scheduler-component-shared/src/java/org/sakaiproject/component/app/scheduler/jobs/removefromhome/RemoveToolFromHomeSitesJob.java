package org.sakaiproject.component.app.scheduler.jobs.removefromhome;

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
import org.sakaiproject.site.api.ToolConfiguration;
import org.sakaiproject.tool.api.Session;
import org.sakaiproject.tool.api.SessionManager;
import org.sakaiproject.tool.api.ToolManager;
import org.sakaiproject.user.api.User;
import org.sakaiproject.user.api.UserDirectoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RemoveToolFromHomeSitesJob extends AbstractConfigurableJob {

  private static final Logger log = LoggerFactory.getLogger(RemoveToolFromHomeSitesJob.class);

  protected SessionManager sessionManager;
  protected UserDirectoryService userDirectoryService;
  protected SiteService siteService;
  protected EmailService emailService;
  protected ToolManager toolManager;
  public static String TOOL_ID = "tool.id";
  public static String EMAIL_TO = "email.to";
  public static String LOG_INTERVAL = "log.interval";

  @Override
  public void runJob() throws JobExecutionException {
    final long jobStart = System.currentTimeMillis();

    final String toolId = getConfiguredProperty(TOOL_ID).trim();
    final String emailTo = getConfiguredProperty(EMAIL_TO).trim();

    int logInterval = 0; // 0 skips progress updates
    if (StringUtils.isNotEmpty(getConfiguredProperty(LOG_INTERVAL).trim())) {
      logInterval = 1000 * Integer.parseInt(getConfiguredProperty(LOG_INTERVAL).trim());
    }

    boolean errors = false;

    // log job start
    final String toolLogName = toolId;
    log.info("Removing " + toolLogName + " from existing Home sites started.");
    pause(1);

    // error checking
    if (StringUtils.isEmpty(toolId)) { // required param
      log.error("missing tool id to remove to Home sites; aborting.");
      return;
    }

    /* skip tool id validation, or tools removed from deploy won't be removed
    final Tool tool = toolManager.getTool(toolId);
    if (tool == null) {
      log.error("invalid or unknown tool id: " + toolId + "; aborting.");
      return;
    }
    */

    startSession(); // start admin user session to allow updates to any my workspace sites

    int totalCount = 0;
    int count = 0;
    int pagesRemovedCount = 0;
    int toolsRemovedCount = 0;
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

      // progress tracker
      int loopCount = 0;
      int progressCount = 1;

      // remove single-tool pages w/ tool id altogether, or tool from multi-tool pages
      for (Iterator<String> j = siteIdSet.iterator(); j.hasNext(); ) {
        String siteId = j.next();
        Site siteEdit = siteService.getSite(siteId);
        String pageId = null;

        boolean removedFromSite = false;

        // if the site is not for special user
        if (!specialUserWSIds.contains(siteId) && !siteService.isSpecialSite(siteId)) {
          SitePage sitePageEdit = null;
          // check whether there is already a page with the page title
          List<SitePage> pageList = siteEdit.getOrderedPages();
          List<SitePage> pagesToRemove = new ArrayList<SitePage>();

          for (Iterator<SitePage> iPageList = pageList.iterator(); iPageList.hasNext(); ) {
            SitePage iPage = iPageList.next();

            // get tools on page
            List<ToolConfiguration> toolList = iPage.getTools();
            if (toolList != null) {
              if (toolList.size() == 1) {
                // remove entire page if only tool is target tool
                ToolConfiguration thisTool = toolList.get(0);
                if (StringUtils.equals(toolId, thisTool.getToolId())) {
                  if (!pagesToRemove.contains(iPage)) pagesToRemove.add(iPage);
                }
              } else {
                // remove tool from page if multiple tools on page
                List<ToolConfiguration> toolsToRemove = new ArrayList<ToolConfiguration>();
                for (ToolConfiguration toolConfig : toolList) {
                  if (StringUtils.equals(toolId, toolConfig.getToolId())) {
                    if (!toolsToRemove.contains(toolConfig)) toolsToRemove.add(toolConfig);
                  }
                }
                if (toolsToRemove.size() > 0) {
                  for (ToolConfiguration ttr : toolsToRemove) {
                    iPage.removeTool(ttr);
                  }
                  toolsRemovedCount++;
                  removedFromSite = true;
                  siteService.save(siteEdit);
                }
              }
            }
          }

          // first, remove as needed
          if (pagesToRemove.size() > 0) {
            for (SitePage pageToRemove : pagesToRemove) {
              siteEdit.removePage(pageToRemove);
            }
            siteService.save(siteEdit);
            pagesRemovedCount++;
            removedFromSite = true;
          }
        }

        if (removedFromSite) count++;

        // log progress update
        if (logInterval > 0) {
          // pause(2000); // for debugging on systems where the job finishes quickly
          loopCount++;
          final long runningTime = System.currentTimeMillis() - jobStart;
          if (loopCount == totalCount || runningTime > progressCount * logInterval) {
            progressCount++;
            final int completionPercent = 100 * loopCount / totalCount;
            log.info(
                "processed "
                    + loopCount
                    + " of "
                    + totalCount
                    + " Home sites ("
                    + completionPercent
                    + " %)");
          }
        }
      }

      // slight pause for graylog continuity
      pause(1);

      log.info(
          "Removed "
              + toolLogName
              + " from "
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
              + e.getMessage(),
          e);
      errors = true;
      sendEmail(emailTo, toolLogName, totalCount, count, "FAILED");
    } finally {
      // clean up admin session
      sessionManager.getCurrentSession().invalidate();
    }

    pause(1);
    String errorStatus = "without error";
    if (errors) errorStatus = "with errors";
    log.info("Removing " + toolLogName + " from existing Home sites finished " + errorStatus + ".");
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
    text = String.format("Remove " + tool + " for Existing Users Job Run status: " + status);
    builder.append(text).append('\n').append('\n');
    text = String.format("Total number of Home sites:" + totalusers);
    builder.append(text).append('\n').append('\n');
    text = String.format("Number of Home sites updated:" + updatedcount);
    builder.append(text).append('\n');
    final String emailText = builder.toString();
    final String emailSubject = "Status: Removing " + tool + " from Home Sites";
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

  // pause job (for better graylog logging)
  protected void pause(int ms) {
    try {
      // pause for better log readability
      Thread.sleep(ms);
    } catch (Exception e) {
      // nothing
    }
  }
}
