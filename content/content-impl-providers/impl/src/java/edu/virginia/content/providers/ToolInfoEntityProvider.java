package edu.virginia.content.providers;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.sakaiproject.component.cover.ComponentManager;
import org.sakaiproject.db.api.SqlService;
import org.sakaiproject.entitybroker.DeveloperHelperService;
import org.sakaiproject.entitybroker.EntityReference;
import org.sakaiproject.entitybroker.entityprovider.CoreEntityProvider;
import org.sakaiproject.entitybroker.entityprovider.capabilities.ActionsExecutable;
import org.sakaiproject.entitybroker.entityprovider.capabilities.Outputable;
import org.sakaiproject.entitybroker.entityprovider.capabilities.RESTful;
import org.sakaiproject.entitybroker.entityprovider.capabilities.RedirectDefinable;
import org.sakaiproject.entitybroker.entityprovider.extension.Formats;
import org.sakaiproject.entitybroker.entityprovider.extension.TemplateMap;
import org.sakaiproject.entitybroker.entityprovider.search.Restriction;
import org.sakaiproject.entitybroker.entityprovider.search.Search;
import org.sakaiproject.entitybroker.util.AbstractEntityProvider;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.site.api.SiteService.SortType;
import org.sakaiproject.tool.api.ToolManager;
import org.sakaiproject.tool.cover.SessionManager;
import org.sakaiproject.user.api.UserDirectoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ToolInfoEntityProvider extends AbstractEntityProvider
    implements CoreEntityProvider, RESTful, ActionsExecutable, Outputable, RedirectDefinable {

  public static final String ENTITY_PREFIX = "toolinfo";

  private static Logger LOG = LoggerFactory.getLogger(ToolInfoEntityProvider.class);

  private transient SqlService M_sql =
      (SqlService) ComponentManager.get(SqlService.class.getName());

  private static final UserDirectoryService userDirectoryService =
      (UserDirectoryService) ComponentManager.get(UserDirectoryService.class);

  public String getEntityPrefix() {
    return ENTITY_PREFIX;
  }

  public List<?> getEntities(EntityReference ref, Search search) {

    List<Tool> res = new ArrayList<Tool>();

    try {

      String userId = SessionManager.getCurrentSession().getUserId();

      org.sakaiproject.site.api.SiteService.SelectionType selType =
          org.sakaiproject.site.api.SiteService.SelectionType.ACCESS;
      Restriction modifier = search.getRestrictionByProperty("modifier");
      boolean allVer = ((modifier != null) && (modifier.getStringValue().equalsIgnoreCase("all")));
      if (allVer) {
        if (developerHelperService.isUserAdmin(developerHelperService.getCurrentUserReference()))
          selType = org.sakaiproject.site.api.SiteService.SelectionType.ANY;
        else
          throw new SecurityException(
              "Permission denied, must be admin to get info about all sites");
      }

      Restriction toolRest = search.getRestrictionByProperty("toolId");
      String toolContext = (toolRest != null) ? toolRest.getStringValue() : "";

      HashMap<String, Tool> tools = new HashMap<String, Tool>();

      if (allVer) { // SAK-6262
        if (toolContext.length() == 0)
          throw new IllegalArgumentException(
              "Must provide a tool ID when getting info"
                  + " about all sites; specify in URL e.g. "
                  + "/toolinfo/all/sakai.syllabus.xml");
        Connection c = null;
        Statement st = null;
        ResultSet rs = null;
        try {
          c = M_sql.borrowConnection();
          String sql = null;
          String ltiWhere = "";
          if (toolContext.startsWith("sakai.web.168-")) {
            String ltiToolId = toolContext.replaceAll("sakai.web.168-", "");
            toolContext = "sakai.web.168";
            ltiWhere =
                "and (select 1 from lti_content where placement=SAKAI_SITE_TOOL.TOOL_ID and tool_id='"
                    + ltiToolId
                    + "')";
          }
          org.sakaiproject.tool.api.Tool toolReg = toolManager.getTool(toolContext);
          if (toolReg == null)
            throw new IllegalArgumentException(
                "Invalid tool ID specified; can only get info about currently registered tools");
          Tool toolElem = new Tool();
          toolElem.setToolId(toolReg.getId());
          toolElem.setTitle(toolReg.getTitle());
          toolElem.setSites(new ArrayList<Site>());
          tools.put(toolReg.getId(), toolElem);
          sql =
              "select DISTINCT SAKAI_SITE_TOOL.SITE_ID,"
                  + "(select VALUE from SAKAI_SITE_PROPERTY where NAME = 'term' and SITE_ID = SAKAI_SITE.SITE_ID) as term,"
                  + "SAKAI_SITE.TITLE,"
                  + "SAKAI_SITE.TYPE,"
                  + "SAKAI_SITE.CREATEDBY,"
                  + "SAKAI_SITE.CREATEDON,"
                  + "SAKAI_SITE.MODIFIEDON"
                  + " from SAKAI_SITE_TOOL"
                  + "  left join SAKAI_SITE on SAKAI_SITE_TOOL.SITE_ID = SAKAI_SITE.SITE_ID"
                  + " where REGISTRATION = '"
                  + toolReg.getId()
                  + "'"
                  + ltiWhere
                  + "  and SAKAI_SITE.IS_SOFTLY_DELETED = 0";
          st = c.createStatement();
          rs = st.executeQuery(sql);
          while (rs.next()) {
            Site siteElem = new Site();
            toolElem.siteIds.add(rs.getString(1));
            siteElem.setSiteId(rs.getString(1));
            siteElem.setTerm(rs.getString(2));
            siteElem.setTitle(rs.getString(3));
            siteElem.setType(rs.getString(4));
            toolElem.getSites().add(siteElem);
            org.sakaiproject.user.api.User creator = null;
            try {
              creator = userDirectoryService.getUser(rs.getString(5));
            } catch (Exception e) {
              creator = null;
            }

            if (creator != null) {
              User createdBy = new User();
              createdBy.setUserId(creator.getDisplayId());
              createdBy.setUserName(creator.getDisplayName());
              createdBy.setUserEmail(creator.getEmail());
              siteElem.setCreatedBy(createdBy);
            } else {
              User createdBy = new User();
              createdBy.setUserId(null);
              createdBy.setUserName(null);
              createdBy.setUserEmail("");
              siteElem.setCreatedBy(createdBy);
            }
            siteElem.setCreatedOn(rs.getTimestamp(6));
            siteElem.setModifiedOn(rs.getTimestamp(7));
          }
        } catch (SQLException e) {
          LOG.error("SQL error occurred getting tool data" + e.getMessage(), e);
        } finally {
          try {
            if (rs != null) rs.close();
          } finally {
            try {
              if (st != null) st.close();
            } finally {
              if (c != null) M_sql.returnConnection(c);
            }
          }
        }
      } else {
        List<String> toolSearch = new ArrayList<String>();
        List<org.sakaiproject.site.api.Site> siteColl =
            new ArrayList<org.sakaiproject.site.api.Site>();
        siteColl = siteService.getSites(selType, null, null, null, SortType.TITLE_ASC, null);
        if (toolContext.length() == 0) {
          for (org.sakaiproject.tool.api.Tool toolReg : toolManager.findTools(null, null)) {
            toolSearch.add(toolReg.getId());
            Tool toolElem = new Tool();
            toolElem.setToolId(toolReg.getId());
            toolElem.setTitle(toolReg.getTitle());
            toolElem.setSites(new ArrayList<Site>());
            tools.put(toolReg.getId(), toolElem);
          }

        } else {
          org.sakaiproject.tool.api.Tool toolReg = toolManager.getTool(toolContext);
          if (toolReg == null)
            throw new IllegalArgumentException(
                "Invalid tool ID specified; can only get info about currently registered tools");
          toolSearch.add(toolReg.getId());
          Tool toolElem = new Tool();
          toolElem.setToolId(toolReg.getId());
          toolElem.setTitle(toolReg.getTitle());
          toolElem.setSites(new ArrayList<Site>());
          tools.put(toolReg.getId(), toolElem);
        }

        for (org.sakaiproject.site.api.Site site : siteColl) {

          String siteId = site.getId();

          Site siteElem = new Site();

          Boolean isUsed = false;
          for (String toolQuery : toolSearch) {
            if (site.getToolForCommonId(toolQuery) != null) {
              isUsed = true;
              Tool toolElem = tools.get(toolQuery);
              toolElem.siteIds.add(siteId);
              toolElem.getSites().add(siteElem);
            }
          }

          if (!isUsed) continue;

          siteElem.setSiteId(siteId);
          siteElem.setTitle(site.getTitle());
          siteElem.setType(site.getType());
          siteElem.setCreatedOn(site.getCreatedDate());
          siteElem.setModifiedOn(site.getModifiedDate());

          if ((siteElem.getType() != null) && (siteElem.getType().equalsIgnoreCase("course")))
            siteElem.setTerm((String) site.getProperties().get("term"));

          org.sakaiproject.user.api.User creator = site.getCreatedBy();
          if (creator != null) {
            User createdBy = new User();
            createdBy.setUserId(creator.getDisplayId());
            createdBy.setUserName(creator.getDisplayName());
            createdBy.setUserEmail(creator.getEmail());
            siteElem.setCreatedBy(createdBy);
          }
        }
      }
      for (Tool t : tools.values()) res.add(t);
    } catch (SecurityException e) {
      throw e;
    } catch (IllegalArgumentException e) {
      throw e;
    } catch (Exception e) {
    }
    return res;
  }

  public String[] getHandledInputFormats() {
    return new String[] {Formats.XML, Formats.JSON, Formats.HTML};
  }

  public TemplateMap[] defineURLMappings() {
    return new TemplateMap[] {
      new TemplateMap("/{prefix}/context/{toolId}", "{prefix}{dot-extension}"),
      new TemplateMap("/{prefix}/{modifier}/context/{toolId}", "{prefix}{dot-extension}")
    };
  }

  public String[] getHandledOutputFormats() {
    return new String[] {Formats.XML, Formats.JSON, Formats.JSONP};
  }

  public boolean entityExists(String id) {
    return true;
  }

  private DateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmm");

  private SiteService siteService;

  public void setSiteService(SiteService siteService) {
    this.siteService = siteService;
  }

  private DeveloperHelperService developerHelperService;

  public void setDeveloperHelperService(DeveloperHelperService developerHelperService) {
    this.developerHelperService = developerHelperService;
  }

  private ToolManager toolManager;

  public void setToolManager(ToolManager toolManager) {
    this.toolManager = toolManager;
  }

  public void deleteEntity(EntityReference ref, Map<String, Object> params) {
    // TODO Auto-generated method stub

  }

  public void updateEntity(EntityReference ref, Object entity, Map<String, Object> params) {
    // TODO Auto-generated method stub

  }

  public String createEntity(EntityReference ref, Object entity, Map<String, Object> params) {
    // TODO Auto-generated method stub
    return null;
  }

  public Object getSampleEntity() {
    // TODO Auto-generated method stub
    return null;
  }

  public Object getEntity(EntityReference ref) {
    // TODO Auto-generated method stub
    return null;
  }
}
