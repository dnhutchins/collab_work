package edu.virginia.content.providers;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.entity.api.ResourceProperties;
import org.sakaiproject.entitybroker.DeveloperHelperService;
import org.sakaiproject.entitybroker.EntityReference;
import org.sakaiproject.entitybroker.EntityView;
import org.sakaiproject.entitybroker.entityprovider.CoreEntityProvider;
import org.sakaiproject.entitybroker.entityprovider.annotations.EntityCustomAction;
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
import org.sakaiproject.site.api.ToolConfiguration;
import org.sakaiproject.tool.cover.SessionManager;

public class SiteInfoEntityProvider extends AbstractEntityProvider
    implements CoreEntityProvider, RESTful, ActionsExecutable, Outputable, RedirectDefinable {

  public static final String ENTITY_PREFIX = "siteinfo";

  public String getEntityPrefix() {
    return ENTITY_PREFIX;
  }

  @EntityCustomAction(action = "authenticate", viewKey = "")
  public boolean doExternalAuth(EntityView view, Map<String, Object> params) {
    if (EntityView.Method.POST.name().equals(view.getMethod())) {
      String pSecret = params.get("_secret") != null ? params.get("_secret").toString() : "";
      String actualSecret =
          serverConfigurationService.getString("entity.siteinfo.external-auth-secret", null);
      if ((actualSecret != null) && (actualSecret.equals(pSecret))) {
        SessionManager.getCurrentSession().setAttribute("siteInfoExternalAuth", "true");
        return true;
      } else {
        throw new SecurityException("Authentication failed");
      }
    } else {
      return false;
    }
  }

  public List<?> getEntities(EntityReference ref, Search search) {

    List<Site> res = new ArrayList<Site>();

    try {
      String currUserId = developerHelperService.getCurrentUserId();
      Restriction userIdRes = search.getRestrictionByProperty("userId");
      String userId;
      if (userIdRes != null) {
        String userIdNew = userIdRes.getStringValue();
        if (userIdNew.substring(0, 3).equalsIgnoreCase("id=")) userIdNew = userIdNew.substring(3);
        else
          userIdNew =
              developerHelperService.getUserIdFromRef(
                  developerHelperService.getUserRefFromUserEid(userIdNew));

        if (developerHelperService.isUserAdmin(developerHelperService.getCurrentUserReference())
            || userIdNew.equalsIgnoreCase(currUserId)
            || Boolean.valueOf(
                (String) SessionManager.getCurrentSession().getAttribute("siteInfoExternalAuth"))) {
          developerHelperService.setCurrentUser(
              developerHelperService.getUserRefFromUserId(userIdNew));
          userId = userIdNew;
        } else {
          throw new SecurityException(
              "Permission denied, cannot access information for user " + userIdNew);
        }
      } else {
        userId = currUserId;
      }

      List<org.sakaiproject.site.api.Site> siteColl =
          new ArrayList<org.sakaiproject.site.api.Site>();

      Restriction locRes = search.getRestrictionByProperty("siteId");

      if (locRes != null) {
        siteColl.clear();
        siteColl.add(siteService.getSite(locRes.getStringValue()));
      } else {
        siteColl =
            siteService.getSites(
                org.sakaiproject.site.api.SiteService.SelectionType.ACCESS,
                null,
                null,
                null,
                SortType.TITLE_ASC,
                null);
        siteColl.add(siteService.getSite(siteService.getUserSiteId(userId)));
      }

      Restriction modifier = search.getRestrictionByProperty("modifier");
      boolean liteVer =
          ((modifier != null) && (modifier.getStringValue().equalsIgnoreCase("lite")));

      for (org.sakaiproject.site.api.Site site : siteColl) {

        String siteId = site.getId();

        SiteLite siteElem;
        if (liteVer) {
          siteElem = new SiteLite();
        } else {
          siteElem = new SiteAdv();
        }
        siteElem.setSiteId(siteId);
        siteElem.setCurrentUserRole(site.getUserRole(userId).getId());
        siteElem.setDescription(site.getDescription());
        siteElem.setShortDescription(site.getShortDescription());
        siteElem.setTitle(site.getTitle());
        siteElem.setType(site.getType());

        List<SiteProperty> sitePropElem = new ArrayList<SiteProperty>();
        siteElem.setSiteProperties(sitePropElem);

        ResourceProperties thisSiteResourceProperties = site.getProperties();
        Iterator propertyNameIterator = thisSiteResourceProperties.getPropertyNames();
        while (propertyNameIterator.hasNext()) {
          SiteProperty prop = new SiteProperty();
          sitePropElem.add(prop);

          String propName = propertyNameIterator.next().toString();
          prop.setName(propName);
          prop.setValue(thisSiteResourceProperties.getProperty(propName));

          if (propName.equalsIgnoreCase("term"))
            siteElem.setTerm(thisSiteResourceProperties.getProperty(propName));
        }

        org.sakaiproject.user.api.User creator = site.getCreatedBy();
        if (creator != null) {
          User createdBy = new User();
          createdBy.setUserId(creator.getDisplayId());
          createdBy.setUserName(creator.getDisplayName());
          createdBy.setUserEmail(creator.getEmail());
          siteElem.setCreatedBy(createdBy);
        }

        List<Group> siteGroupElem = new ArrayList<Group>();
        siteElem.setGroups(siteGroupElem);

        if (site.hasGroups()) {
          Collection siteGroups = null;
          if ((site.getUserRole(userId).isAllowed("section.role.instructor"))
              || (developerHelperService.isUserAdmin(
                  developerHelperService.getCurrentUserReference()))) {
            siteGroups = site.getGroups();
          } else {
            siteGroups = site.getGroupsWithMember(userId);
          }
          Iterator groupIterator = siteGroups.iterator();

          while (groupIterator.hasNext()) {
            Group groupElem = new Group();
            siteGroupElem.add(groupElem);

            org.sakaiproject.site.api.Group thisGroup =
                (org.sakaiproject.site.api.Group) groupIterator.next();
            groupElem.setId(thisGroup.getId());
            groupElem.setDescription(thisGroup.getDescription());
            groupElem.setTitle(thisGroup.getTitle());
          }
        }

        if (!liteVer) {

          List<SitePage> sitePageElem = new ArrayList<SitePage>();
          ((SiteAdv) siteElem).setSitePages(sitePageElem);

          List sitePages = site.getPages();
          Iterator sitePagesIterator = sitePages.iterator();
          while (sitePagesIterator.hasNext()) {
            SitePage spElem = new SitePage();
            sitePageElem.add(spElem);

            org.sakaiproject.site.api.SitePage sitePage =
                (org.sakaiproject.site.api.SitePage) sitePagesIterator.next();
            spElem.setId(sitePage.getId());
            spElem.setTitle(sitePage.getTitle());

            List<SiteTool> spTools = new ArrayList<SiteTool>();
            spElem.setSiteTools(spTools);

            List toolList = sitePage.getTools();
            Iterator toolIterator = toolList.iterator();
            while (toolIterator.hasNext()) {
              SiteTool toolElem = new SiteTool();
              spTools.add(toolElem);

              ToolConfiguration toolConfiguration = (ToolConfiguration) toolIterator.next();
              toolElem.setToolId(toolConfiguration.getToolId());
              toolElem.setTitle(toolConfiguration.getTitle());
              toolElem.setPlacementId(toolConfiguration.getId());
              toolElem.setPlacementContext(toolConfiguration.getContext());
            }
          }
        }

        res.add(siteElem);
      }

    } catch (SecurityException e) {
      throw e;

    } catch (Exception e) {

    } finally {
      developerHelperService.restoreCurrentUser();
    }

    return res;
  }

  public String[] getHandledInputFormats() {
    return new String[] {Formats.XML, Formats.JSON, Formats.HTML};
  }

  public TemplateMap[] defineURLMappings() {
    return new TemplateMap[] {
      new TemplateMap("/{prefix}/context/{siteId}/user/{userId}", "{prefix}{dot-extension}"),
      new TemplateMap("/{prefix}/user/{userId}", "{prefix}{dot-extension}"),
      new TemplateMap("/{prefix}/context/{siteId}", "{prefix}{dot-extension}"),
      new TemplateMap(
          "/{prefix}/{modifier}/context/{siteId}/user/{userId}", "{prefix}{dot-extension}"),
      new TemplateMap("/{prefix}/{modifier}/context/{siteId}", "{prefix}{dot-extension}"),
      new TemplateMap("/{prefix}/{modifier}/user/{userId}", "{prefix}{dot-extension}"),
      new TemplateMap("/{prefix}/{modifier}", "{prefix}{dot-extension}")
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

  private ServerConfigurationService serverConfigurationService;

  public void setServerConfigurationService(ServerConfigurationService s) {
    this.serverConfigurationService = s;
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
