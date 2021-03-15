/**
 * Copyright (c) 2016 Apereo Foundation
 *
 * <p>Licensed under the Educational Community License, Version 2.0 (the "License"); you may not use
 * this file except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://opensource.org/licenses/ecl2
 *
 * <p>Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.sakaiproject.elfinder.sakai.jforum;

import cn.bluejoe.elfinder.service.FsItem;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.sakaiproject.authz.api.SecurityService;
import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.db.cover.SqlService;
import org.sakaiproject.elfinder.sakai.ReadOnlyFsVolume;
import org.sakaiproject.elfinder.sakai.SakaiFsService;
import org.sakaiproject.elfinder.sakai.SiteVolume;
import org.sakaiproject.elfinder.sakai.SiteVolumeFactory;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.site.api.Site;
import org.sakaiproject.site.api.SitePage;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.site.api.ToolConfiguration;

/** Created by dmh2w on 04/17. */
public class JForumSiteVolumeFactory implements SiteVolumeFactory {

  private static final Log LOG = LogFactory.getLog(JForumSiteVolumeFactory.class);
  private ServerConfigurationService serverConfigurationService;
  private SecurityService securityService;
  private SiteService siteService;

  public void setServerConfigurationService(ServerConfigurationService serverConfigurationService) {
    this.serverConfigurationService = serverConfigurationService;
  }

  public void setSecurityService(SecurityService securityService) {
    this.securityService = securityService;
  }

  public void setSiteService(SiteService siteService) {
    this.siteService = siteService;
  }

  @Override
  public String getPrefix() {
    return "jforum";
  }

  @Override
  public SiteVolume getVolume(SakaiFsService sakaiFsService, String siteId) {
    return new JForumSiteVolume(sakaiFsService, siteId);
  }

  @Override
  public String getToolId() {
    return "sakai.jforum.tool";
  }

  public class JForumSiteVolume extends ReadOnlyFsVolume implements SiteVolume {

    private SakaiFsService service;
    private String siteId;
    private String toolPlacement;

    public JForumSiteVolume(SakaiFsService service, String siteId) {
      this.service = service;
      this.siteId = siteId;
      try {
        this.toolPlacement = toolPlacementInSite(siteId, "sakai.jforum.tool");
      } catch (Exception e) {
        LOG.warn("Failed to get jforum tool placement", e);
      }
    }

    public String getSiteId() {
      return this.siteId;
    }

    @Override
    public SiteVolumeFactory getSiteVolumeFactory() {
      return JForumSiteVolumeFactory.this;
    }

    public boolean exists(FsItem newFile) {
      return false;
    }

    public FsItem fromPath(String relativePath) {
      if (relativePath != null && !relativePath.isEmpty()) {
        String[] parts = relativePath.split("/");
        if (parts.length == 2 && (parts[0].equals(siteId))) {
          Map<String, String> topics = getTopicList(parts[0]);
          if (topics.containsKey(parts[1]))
            return new JForumFsItem(this, parts[1], topics.get(parts[1]));
        }
      }
      return this.getRoot();
    }

    public String getPath(FsItem fsi) throws IOException {
      if (this.getRoot().equals(fsi)) {
        return "/" + getPrefix() + "/" + siteId;
      } else if (fsi instanceof JForumFsItem) {
        JForumFsItem jForumFsItem1 = (JForumFsItem) fsi;
        return "/" + getPrefix() + "/" + siteId + "/" + jForumFsItem1.getId();
      } else {
        throw new IllegalArgumentException("Wrong type: " + fsi);
      }
    }

    public String getDimensions(FsItem fsi) {
      return null;
    }

    public long getLastModified(FsItem fsi) {
      return 0L;
    }

    public String getMimeType(FsItem fsi) {
      return this.isFolder(fsi) ? "directory" : "sakai/discussions";
    }

    public String getName() {
      return null;
    }

    public String getName(FsItem fsi) {
      if (this.getRoot().equals(fsi)) {
        // TO DO: I18n
        return "Discussions";
      } else if (fsi instanceof JForumFsItem) {
        JForumFsItem jForumFsItem1 = (JForumFsItem) fsi;
        return jForumFsItem1.getTitle();
      } else {
        throw new IllegalArgumentException("Could not get title for: " + fsi.toString());
      }
    }

    public FsItem getParent(FsItem fsi) {
      if (this.getRoot().equals(fsi)) {
        return service.getSiteVolume(siteId).getRoot();
      } else {
        return this.getRoot();
      }
    }

    public FsItem getRoot() {
      return new JForumFsItem(this, "", "");
    }

    public long getSize(FsItem fsi) throws IOException {
      return 0L;
    }

    public String getThumbnailFileName(FsItem fsi) {
      return null;
    }

    public boolean hasChildFolder(FsItem fsi) {
      return ((fsi instanceof JForumFsItem) && (listChildren(fsi).length > 0));
    }

    public boolean isFolder(FsItem fsi) {
      if (fsi instanceof JForumFsItem && ((JForumFsItem) fsi).getId().equals("")) {
        return true;
      } else {
        return false;
      }
    }

    public boolean isRoot(FsItem fsi) {
      return false;
    }

    public FsItem[] listChildren(FsItem fsi) {
      List<FsItem> items = new ArrayList<>();
      try {
        if (!securityService.unlock("site.upd", siteService.getSite(this.siteId).getReference()))
          return items.toArray(new FsItem[0]);
      } catch (Exception e) {
        LOG.warn("Failed to check site.upd permission", e);
        return items.toArray(new FsItem[0]);
      }
      if (this.getRoot().equals(fsi)) {
        Map<String, String> topics = getTopicList(this.siteId);
        Iterator topicsIterator = topics.keySet().iterator();
        while (topicsIterator.hasNext()) {
          String topicId = (String) topicsIterator.next();
          JForumFsItem topic = new JForumFsItem(this, topicId, topics.get(topicId));
          items.add(topic);
        }
      } else if (fsi instanceof JForumFsItem) {
        items.add(fsi);
      }
      return items.toArray(new FsItem[0]);
    }

    public InputStream openInputStream(FsItem fsi) throws IOException {
      return null;
    }

    public String getURL(FsItem f) {
      String serverUrlPrefix = serverConfigurationService.getServerUrl();
      if (f instanceof JForumFsItem) {
        JForumFsItem jForumFsItem1 = (JForumFsItem) f;
        if (!(jForumFsItem1.getId().equals(""))) {
          return serverUrlPrefix
              + "/portal/tool/"
              + toolPlacement
              + "/posts/list/"
              + jForumFsItem1.getId()
              + ".page";
        } else {
          return null;
        }
      } else {
        return null;
      }
    }

    public boolean isWriteable(FsItem fsi) {
      return false;
    }
  }

  public Map<String, String> getTopicList(String siteId) {
    Connection connection = null;
    Map<String, String> resultsList = new HashMap<String, String>();
    try {
      connection = SqlService.borrowConnection();
      StringBuffer resultsBuffer = null;

      String topicQuery =
          "SELECT t.topic_id, t.topic_title from "
              + "jforum_topics t,jforum_forums f,jforum_categories a,jforum_sakai_course_categories b where "
              + "t.forum_id = f.forum_id "
              + "and a.categories_id = b.categories_id "
              + "and f.categories_id = b.categories_id "
              + "and b.course_id = ? "
              + "and a.archived = 0";
      PreparedStatement topicQueryStatement = null;
      ResultSet rsJforumUserId = null;

      topicQueryStatement = connection.prepareStatement(topicQuery);
      topicQueryStatement.setString(1, siteId);
      rsJforumUserId = topicQueryStatement.executeQuery();
      while (rsJforumUserId.next()) {
        String thisResult0 = String.valueOf(rsJforumUserId.getInt("t.topic_id"));
        String thisResult1 = rsJforumUserId.getString("t.topic_title");
        resultsList.put(thisResult0, thisResult1);
      }
    } catch (Exception e) {
      LOG.warn("Failed to get JForum topics with error " + e.getMessage(), e);
    } finally {
      try {
        if (connection != null) {
          SqlService.returnConnection(connection);
        }
      } catch (Exception e1) {
      }
    }
    return resultsList;
  }

  private String toolPlacementInSite(String siteId, String toolId) throws Exception {
    Site thisSite = null;
    String placementId = null;
    try {
      thisSite = siteService.getSite(siteId);
    } catch (IdUnusedException e) {
      throw e;
    }
    List thisSitePages = thisSite.getPages();
    boolean toolNotFound = true;
    Iterator pageIterator = thisSitePages.iterator();
    while (pageIterator.hasNext() && toolNotFound) {
      SitePage thisPage = (SitePage) pageIterator.next();
      List sitePageTools = thisPage.getTools();
      Iterator sitePageToolIterator = sitePageTools.iterator();
      while (sitePageToolIterator.hasNext() && toolNotFound) {
        ToolConfiguration thisToolConfiguration = (ToolConfiguration) sitePageToolIterator.next();
        if (thisToolConfiguration.getToolId().equalsIgnoreCase(toolId)) {
          toolNotFound = false;
          placementId = thisToolConfiguration.getId();
        }
      }
    }
    if (toolNotFound) {
      throw new Exception("tool not placed in:" + siteId);
    } else {
      return placementId;
    }
  }
}
