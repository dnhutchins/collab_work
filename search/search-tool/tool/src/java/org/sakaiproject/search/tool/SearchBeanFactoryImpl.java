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

import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletRequest;
import org.sakaiproject.authz.api.SecurityService;
import org.sakaiproject.component.api.ComponentManager;
import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.exception.PermissionException;
import org.sakaiproject.search.api.SearchService;
import org.sakaiproject.search.tool.api.SearchAdminBean;
import org.sakaiproject.search.tool.api.SearchBeanFactory;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.tool.api.SessionManager;
import org.sakaiproject.tool.api.ToolManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** @author ieb */
public class SearchBeanFactoryImpl implements SearchBeanFactory {

  private static Logger log = LoggerFactory.getLogger(SearchBeanFactoryImpl.class);

  private SearchService searchService;

  private SiteService siteService;

  private ToolManager toolManager;

  private SessionManager sessionManager;

  private ServletContext context;

  private SecurityService securityService;
  private ServerConfigurationService serverConfigurationService;

  public void init() {
    ComponentManager cm = org.sakaiproject.component.cover.ComponentManager.getInstance();
    sessionManager = (SessionManager) load(cm, SessionManager.class.getName());
    searchService = (SearchService) load(cm, SearchService.class.getName());
    siteService = (SiteService) load(cm, SiteService.class.getName());
    toolManager = (ToolManager) load(cm, ToolManager.class.getName());
    securityService = (SecurityService) load(cm, SecurityService.class.getName());
    serverConfigurationService =
        (ServerConfigurationService) load(cm, ServerConfigurationService.class.getName());
  }

  private Object load(ComponentManager cm, String name) {
    Object o = cm.get(name);
    if (o == null) {
      log.error("Cant find Spring component named " + name);
    }
    return o;
  }

  /**
   * {@inheritDoc}
   *
   * @throws PermissionException
   */
  public SearchAdminBean newSearchAdminBean(HttpServletRequest request) throws PermissionException {
    try {
      SearchAdminBeanImpl searchAdminBean =
          new SearchAdminBeanImpl(
              request,
              searchService,
              siteService,
              toolManager,
              sessionManager,
              securityService,
              serverConfigurationService);
      return searchAdminBean;
    } catch (IdUnusedException e) {
      throw new RuntimeException(Messages.getString("searchbeanfact_siteerror"));
    }
  }

  /** @return the context */
  public ServletContext getContext() {
    return context;
  }

  /** @param context the context to set */
  public void setContext(ServletContext context) {
    this.context = context;
  }
}
