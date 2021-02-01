package org.sakaiproject.uitool.controller;

import javax.servlet.http.HttpServletRequest;
import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.tool.api.Session;
import org.sakaiproject.tool.api.SessionManager;
import org.sakaiproject.tool.api.Tool;
import org.sakaiproject.tool.api.ToolManager;
import org.sakaiproject.tool.api.ToolSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class UIToolController {

  @Autowired private ServerConfigurationService serverConfigurationService;
  @Autowired private ToolManager toolManager;
  @Autowired private SiteService siteService;
  @Autowired private SessionManager sessionManager;

  @GetMapping("/")
  public String indexRedirect(HttpServletRequest request) {
    return "redirect:/index";
  }

  private boolean isReset() {
    Session s = sessionManager.getCurrentSession();
    String placementId = toolManager.getCurrentPlacement().getId();
    ToolSession ts = s.getToolSession(placementId);
    if (ts.getAttribute("loaded") == null) {
      ts.setAttribute("loaded", true);
      return true;
    }
    return false;
  }

  @GetMapping("/index")
  public String index(HttpServletRequest request, ModelMap model) {
    // Get the SiteId for the current tool placement
    String siteId = toolManager.getCurrentPlacement().getContext();
    boolean userSite = siteService.isUserSite(siteId);
    // Get the Tool instance from the request
    Tool tool = (Tool) request.getAttribute("sakai.tool");
    String toolId = tool.getId();
    // Load the default endpoint and load type from tool registration
    String defaultEndpoint = tool.getRegisteredConfig().getProperty("endpoint");
    boolean defaultDynamic =
        Boolean.parseBoolean(tool.getRegisteredConfig().getProperty("dynamic"));
    // Override endpoint and load type with server configuration if present
    String endpoint = serverConfigurationService.getString(toolId + ".endpoint", defaultEndpoint);
    boolean dynamic = serverConfigurationService.getBoolean(toolId + ".dynamic", defaultDynamic);

    endpoint = endpoint.replaceAll("\\{siteId\\}", siteId);
    endpoint = endpoint.replaceAll("\\{toolId\\}", toolId);
    endpoint = endpoint.replaceAll("\\{userSite\\}", Boolean.toString(userSite));
    endpoint = endpoint.replaceAll("\\{notUserSite\\}", Boolean.toString(!userSite));
    endpoint = endpoint.replaceAll("\\{notUserSiteId\\}", userSite ? "" : siteId);

    String resetChar = "&";
    if (!endpoint.contains("?")) resetChar = "?";
    if (isReset()) endpoint = endpoint.concat(resetChar + "reset=true");
    resetChar = "&";
    if (!endpoint.contains("?")) resetChar = "?";
    if (userSite) endpoint = endpoint.concat(resetChar + "type=grouped");

    model.addAttribute("endpoint", endpoint);
    if (dynamic) {
      return "index_dyn";
    } else {
      return "index";
    }
  }
}
