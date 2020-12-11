package edu.virginia.content.providers;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.sakaiproject.content.api.ContentCollection;
import org.sakaiproject.content.api.ContentEntity;
import org.sakaiproject.content.api.ContentHostingService;
import org.sakaiproject.content.api.ContentResource;
import org.sakaiproject.entity.api.ResourceProperties;
import org.sakaiproject.entitybroker.EntityReference;
import org.sakaiproject.entitybroker.entityprovider.CoreEntityProvider;
import org.sakaiproject.entitybroker.entityprovider.capabilities.ActionsExecutable;
import org.sakaiproject.entitybroker.entityprovider.capabilities.DepthLimitable;
import org.sakaiproject.entitybroker.entityprovider.capabilities.Outputable;
import org.sakaiproject.entitybroker.entityprovider.capabilities.RESTful;
import org.sakaiproject.entitybroker.entityprovider.capabilities.RedirectDefinable;
import org.sakaiproject.entitybroker.entityprovider.extension.Formats;
import org.sakaiproject.entitybroker.entityprovider.extension.TemplateMap;
import org.sakaiproject.entitybroker.entityprovider.search.Restriction;
import org.sakaiproject.entitybroker.entityprovider.search.Search;
import org.sakaiproject.entitybroker.util.AbstractEntityProvider;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.user.api.UserDirectoryService;
import org.sakaiproject.user.api.UserNotDefinedException;

public class ResourceEntityProvider extends AbstractEntityProvider
    implements CoreEntityProvider,
        RESTful,
        ActionsExecutable,
        Outputable,
        RedirectDefinable,
        DepthLimitable {

  public static final String ENTITY_PREFIX = "resource";

  public String getEntityPrefix() {
    return ENTITY_PREFIX;
  }

  public List<?> getEntities(EntityReference ref, Search search) {

    Restriction locRes = search.getRestrictionByProperty("context");
    if (locRes == null) {
      locRes = search.getRestrictionByProperty("siteId");
    }
    String siteId = (String) locRes.value;
    String siteTitle = "";
    try {
      siteTitle = siteService.getSite(locRes.getStringValue()).getTitle();
    } catch (Exception e) {
    }

    ContentCollection tlResources = null;
    try {
      tlResources =
          contentHostingService.getCollection(contentHostingService.getSiteCollection(siteId));
    } catch (Exception e) {
    }

    List<Resource> ret = getSubContents(tlResources, siteTitle);
    return ret;
  }

  public String[] getHandledInputFormats() {
    return new String[] {Formats.XML, Formats.JSON, Formats.HTML};
  }

  public TemplateMap[] defineURLMappings() {
    return new TemplateMap[] {
      new TemplateMap("/{prefix}/context/{siteId}", "{prefix}{dot-extension}")
    };
  }

  public String[] getHandledOutputFormats() {
    return new String[] {Formats.XML, Formats.JSON, Formats.JSONP};
  }

  public boolean entityExists(String id) {
    return true;
  }

  private DateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmm");

  private List<Resource> getSubContents(ContentCollection subEnt, String site) {
    List<Resource> resourceInfo = new ArrayList<Resource>();
    ContentCollection collection = null;
    Resource tempRd = null;

    List contents = subEnt.getMemberResources();
    for (Iterator i = contents.iterator(); i.hasNext(); ) {

      tempRd = new Resource();

      ContentEntity ent = (ContentEntity) i.next();
      if (ent.isCollection()) {
        ContentCollection t = (ContentCollection) ent;
        List<Resource> children = getSubContents(t, site);
        tempRd.setChildren(children);

        tempRd.setType("collection");

      } else if (ent.isResource()) {
        tempRd.setType(((ContentResource) ent).getContentType());
        long size = ((ContentResource) ent).getContentLength();
        size = Math.round((double) (size / 1024L));
        tempRd.setSize(Long.toString(size));
      }

      tempRd.setId(ent.getId());
      tempRd.setUrl(ent.getUrl(false));
      tempRd.setSite(site);

      String name = ent.getProperties().getProperty(ResourceProperties.PROP_DISPLAY_NAME);
      tempRd.setName(name);

      String creationDate = ent.getProperties().getProperty(ResourceProperties.PROP_CREATION_DATE);
      try {
        tempRd.setCreationDate(dateFormat.parse(creationDate));
      } catch (ParseException pe) {
      }

      String modifiedDate = ent.getProperties().getProperty(ResourceProperties.PROP_MODIFIED_DATE);
      try {
        tempRd.setModifiedDate(dateFormat.parse(modifiedDate));
      } catch (ParseException pe) {
      }

      String creatorId = ent.getProperties().getProperty(ResourceProperties.PROP_CREATOR);
      try {
        tempRd.setCreator(userDirectoryService.getUser(creatorId).getDisplayName());
      } catch (UserNotDefinedException unde) {
        tempRd.setCreator(creatorId);
      }

      String modifiedById = ent.getProperties().getProperty(ResourceProperties.PROP_MODIFIED_BY);
      try {
        tempRd.setModifiedBy(userDirectoryService.getUser(modifiedById).getDisplayName());
      } catch (UserNotDefinedException unde) {
        tempRd.setModifiedBy(modifiedById);
      }

      tempRd.setCopyright(
          ent.getProperties().getProperty(ResourceProperties.PROP_COPYRIGHT_CHOICE));

      resourceInfo.add(tempRd);
    }

    return resourceInfo;
  }

  private int maxDepth = 7;

  public void setMaxDepth(int maxDepth) {
    this.maxDepth = maxDepth;
  }

  public int getMaxDepth() {
    return this.maxDepth;
  }

  private SiteService siteService;

  public void setSiteService(SiteService siteService) {
    this.siteService = siteService;
  }

  private UserDirectoryService userDirectoryService;

  public void setUserDirectoryService(UserDirectoryService userDirectoryService) {
    this.userDirectoryService = userDirectoryService;
  }

  private ContentHostingService contentHostingService;

  public void setContentHostingService(ContentHostingService contentHostingService) {
    this.contentHostingService = contentHostingService;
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
