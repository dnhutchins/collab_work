/**
 * ******************************************************************************** $URL$ $Id$
 * **********************************************************************************
 *
 * <p>Copyright (c) 2003, 2004, 2005, 2006, 2007, 2008 The Sakai Foundation
 *
 * <p>Licensed under the Educational Community License, Version 2.0 (the "License"); you may not use
 * this file except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.opensource.org/licenses/ECL-2.0
 *
 * <p>Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * <p>********************************************************************************
 */
package org.sakaiproject.search.tool;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import javax.servlet.ServletConfig;
import javax.servlet.ServletContext;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.VelocityEngine;
import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.exception.PermissionException;
import org.sakaiproject.portal.util.PortalUtils;
import org.sakaiproject.search.tool.api.SearchAdminBean;
import org.sakaiproject.search.tool.api.SearchBeanFactory;
import org.sakaiproject.tool.api.SessionManager;
import org.sakaiproject.tool.api.Tool;
import org.sakaiproject.tool.cover.ToolManager;
import org.sakaiproject.util.ResourceLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.support.WebApplicationContextUtils;

/** @author ieb */
public class ControllerServlet2 extends HttpServlet {
  private static final Logger log = LoggerFactory.getLogger(ControllerServlet2.class);

  private static final String MACROS = "/WEB-INF/vm/macros.vm";

  private static final String BUNDLE_NAME =
      "org.sakaiproject.search.tool.bundle.Messages"; // $NON-NLS-1$

  private static final ResourceLoader rlb = new ResourceLoader(BUNDLE_NAME);

  /** Required for serialization... also to stop eclipse from giving me a warning! */
  private static final long serialVersionUID = 676743152200357708L;

  public static final String SAVED_REQUEST_URL = "org.sakaiproject.search.api.last-request-url";

  private static final String PANEL = "panel";

  private static final Object TITLE_PANEL = "Title";

  private WebApplicationContext wac;

  private SearchBeanFactory searchBeanFactory = null;

  private SessionManager sessionManager;

  private Map<String, String> contentTypes = new HashMap<String, String>();

  private Map<String, String> characterEncodings = new HashMap<String, String>();

  private VelocityEngine vengine;

  private String inlineMacros;

  private String serverUrl;

  @Override
  public void init(ServletConfig servletConfig) throws ServletException {
    super.init(servletConfig);

    ServletContext sc = servletConfig.getServletContext();

    wac = WebApplicationContextUtils.getWebApplicationContext(sc);
    if (wac == null) {
      throw new ServletException("Unable to get WebApplicationContext ");
    }
    searchBeanFactory = (SearchBeanFactory) wac.getBean("search-searchBeanFactory");
    if (searchBeanFactory == null) {
      throw new ServletException("Unable to get search-searchBeanFactory ");
    }
    sessionManager = (SessionManager) wac.getBean(SessionManager.class.getName());
    if (sessionManager == null) {
      throw new ServletException("Unable to get " + SessionManager.class.getName());
    }

    ServerConfigurationService serverConfigurationService =
        (ServerConfigurationService) wac.getBean(ServerConfigurationService.class.getName());
    if (serverConfigurationService == null) {
      throw new ServletException("Unable to get " + ServerConfigurationService.class.getName());
    }
    serverUrl = serverConfigurationService.getServerUrl();

    searchBeanFactory.setContext(sc);

    inlineMacros = MACROS;
    InputStream is = null;
    try {
      vengine = new VelocityEngine();

      vengine.setApplicationAttribute(ServletContext.class.getName(), sc);

      Properties p = new Properties();
      is = this.getClass().getResourceAsStream("searchvelocity.config");
      p.load(is);
      vengine.init(p);
      vengine.getTemplate(inlineMacros);

    } catch (Exception ex) {
      throw new ServletException(ex);
    } finally {
      if (is != null) {
        try {
          is.close();
        } catch (IOException e) {
          log.debug("exception thrown in Finally block");
        }
      }
    }
  }

  protected void doGet(final HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {

    execute(request, response);
  }

  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    execute(request, response);
  }

  public void execute(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    request.setAttribute(Tool.NATIVE_URL, Tool.NATIVE_URL);

    VelocityContext vc = new VelocityContext();

    String sakaiHeader = (String) request.getAttribute("sakai.html.head");
    String toolPlacement = (String) request.getAttribute("sakai.tool.placement.id");
    String toolPlacementJs = toolPlacement.toString().replace('-', 'x');
    String skin = "default/"; // this could be changed in the future to
    // make search skin awaire

    vc.put("lang", (new ResourceLoader()).getLocale().toString());
    vc.put("skin", skin);
    vc.put("sakaiheader", sakaiHeader);
    vc.put("includeLatestJQuery", PortalUtils.includeLatestJQuery("Search"));
    vc.put("rlb", rlb);
    vc.put("currentSiteId", ToolManager.getCurrentPlacement().getContext());
    vc.put("sakai_tool_placement_id", toolPlacement);
    vc.put("sakai_tool_placement_id_js", toolPlacementJs);
    vc.put("serverurl", serverUrl);

    String template = "index";

    try {
      SearchAdminBean searchAdminBean = searchBeanFactory.newSearchAdminBean(request);
      if (searchAdminBean.isRedirectRequired()) {
        response.sendRedirect(request.getRequestURL().toString());
        return;
      }
      vc.put("adminModel", searchBeanFactory.newSearchAdminBean(request));
    } catch (PermissionException e1) {
      log.debug(e1.getMessage());
    }

    try {

      String filePath = "/WEB-INF/vm/" + template + ".vm";
      String contentType = contentTypes.get(template);
      if (contentType == null) {
        contentType = "text/html";
      }
      String characterEncoding = characterEncodings.get(template);
      if (characterEncoding == null) {
        characterEncoding = "UTF-8";
      }

      response.setContentType(contentType);
      response.setCharacterEncoding(characterEncoding);
      vengine.mergeTemplate(filePath, characterEncoding, vc, response.getWriter());

      request.removeAttribute(Tool.NATIVE_URL);
    } catch (Exception e) {
      throw new ServletException("Search Failed ", e);
    }
  }

  public void addLocalHeaders(HttpServletRequest request) {}
}
