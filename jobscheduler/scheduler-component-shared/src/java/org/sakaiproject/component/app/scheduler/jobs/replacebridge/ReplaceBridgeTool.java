package org.sakaiproject.component.app.scheduler.jobs.replacebridge;

import java.util.List;
import java.util.Properties;
import org.quartz.JobExecutionException;
import org.sakaiproject.component.app.scheduler.jobs.AbstractConfigurableJob;
import org.sakaiproject.lti.api.LTIService;
import org.sakaiproject.site.api.Site;
import org.sakaiproject.site.api.SitePage;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.site.api.ToolConfiguration;
import org.sakaiproject.tool.api.Session;
import org.sakaiproject.tool.api.SessionManager;
import org.sakaiproject.tool.api.ToolManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ReplaceBridgeTool extends AbstractConfigurableJob {

  private static final Logger log = LoggerFactory.getLogger(ReplaceBridgeTool.class);

  protected SessionManager sessionManager;
  protected SiteService siteService;
  protected ToolManager toolManager;
  protected LTIService ltiService;

  public static String TOOL_ID = "tool.id";
  public static String LTI_TOOL_ID = "lti.tool.id";

  @Override
  public void runJob() throws JobExecutionException {
    final String toolId = getConfiguredProperty(TOOL_ID);
    final String ltiToolId = getConfiguredProperty(LTI_TOOL_ID);
    startSession();
    List<String> siteIds =
        siteService.getSiteIds(
            SiteService.SelectionType.ANY, null, null, null, SiteService.SortType.NONE, null);
    for (String siteId : siteIds) {
      try {
        Site workSite = siteService.getSite(siteId);
        ToolConfiguration workTool = workSite.getToolForCommonId(toolId);
        if (workTool != null) {
          log.info("Site has Tool, Site: " + siteId + ", Tool: " + workTool.getId());
          SitePage workPage = workTool.getContainingPage();
          String workTitle = workPage.getTitle();
          workPage.removeTool(workTool);
          workSite.removePage(workPage);
          siteService.save(workSite);
          Properties workProperties = new Properties();
          workProperties.put(LTIService.LTI_TOOL_ID, ltiToolId);
          Object retval =
              ltiService.insertToolContent(null, ltiToolId, workProperties, workSite.getId());
          if (retval instanceof String) {
            // error inserting tool content
            log.error("Could not insert LTI tool content for site: " + workSite.getId());
            continue;
          } else {
            // success inserting tool content
            log.info(
                "Success: Added LTI content for tool "
                    + ltiToolId
                    + " to site "
                    + workSite.getId());
            retval =
                ltiService.insertToolSiteLink(
                    ((Long) retval).toString(), workTitle, workSite.getId());
            if (retval instanceof String) {
              // error inserting tool link
              log.error("Could not insert LTI tool link for site: " + workSite.getId());
              continue;
            } else {
              log.info(
                  "Success: Added LTI Tool "
                      + ltiToolId
                      + " to site "
                      + workSite.getId()
                      + " as "
                      + workTitle);
            }
          }

        } else {
          log.info("Site does not have tool, Site: " + siteId + ", Tool:" + toolId);
        }
      } catch (Exception e) {
        log.error("Site does not exist:" + siteId);
        // Do Nothing
      }
    }
    sessionManager.getCurrentSession().invalidate();
  }

  /** Starts an admin user session */
  protected void startSession() {
    // start a session for admin so we have full permissions
    Session session = sessionManager.startSession();
    sessionManager.setCurrentSession(session);
    session.setUserEid("admin");
    session.setUserId("admin");
  }

  public void setSessionManager(SessionManager sessionManager) {
    this.sessionManager = sessionManager;
  }

  public void setSiteService(SiteService siteService) {
    this.siteService = siteService;
  }

  public void setToolManager(ToolManager toolManager) {
    this.toolManager = toolManager;
  }

  public void setLtiService(LTIService ltiService) {
    this.ltiService = ltiService;
  }
}
