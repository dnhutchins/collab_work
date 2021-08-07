package org.sakaiproject.component.app.syllabus;

import java.io.Reader;
import java.io.StringReader;
import java.net.URLDecoder;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.sakaiproject.api.app.syllabus.SyllabusAttachment;
import org.sakaiproject.api.app.syllabus.SyllabusData;
import org.sakaiproject.api.app.syllabus.SyllabusItem;
import org.sakaiproject.api.app.syllabus.SyllabusManager;
import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.entitybroker.DeveloperHelperService;
import org.sakaiproject.entitybroker.EntityReference;
import org.sakaiproject.event.api.Event;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.exception.PermissionException;
import org.sakaiproject.search.api.EntityContentProducer;
import org.sakaiproject.search.api.PortalUrlEnabledProducer;
import org.sakaiproject.search.api.SearchIndexBuilder;
import org.sakaiproject.search.api.SearchService;
import org.sakaiproject.search.model.SearchBuilderItem;
import org.sakaiproject.site.api.Site;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.site.api.ToolConfiguration;
import org.sakaiproject.tool.api.ToolManager;
import org.sakaiproject.util.api.FormattedText;

public class SyllabusEntityContentProducer
    implements EntityContentProducer, PortalUrlEnabledProducer {

  private static Log log = LogFactory.getLog(SyllabusEntityContentProducer.class);

  private FormattedText formattedText;

  public void setFormattedText(FormattedText formattedText) {
    this.formattedText = formattedText;
  }

  // runtime dependency
  private List addEvents = null;

  // runtime dependency
  private List removeEvents = null;

  /** @param addEvents The addEvents to set. */
  public void setAddEvents(List addEvents) {
    this.addEvents = addEvents;
  }

  public void setRemoveEvents(List removeEvents) {
    this.removeEvents = removeEvents;
  }

  // runtime dependency
  private String toolName = null;
  /** @param toolName The toolName to set. */
  public void setToolName(String toolName) {
    this.toolName = toolName;
  }

  private DeveloperHelperService developerHelperService;

  public void setDeveloperHelperService(DeveloperHelperService developerHelperService) {
    this.developerHelperService = developerHelperService;
  }

  private SiteService siteService;

  public void setSiteService(SiteService siteService) {
    this.siteService = siteService;
  }

  private ServerConfigurationService serverConfigurationService;

  public void setServerConfigurationService(ServerConfigurationService serverConfigurationService) {
    this.serverConfigurationService = serverConfigurationService;
  }

  private ToolManager toolManager;

  public void setToolManager(ToolManager toolManager) {
    this.toolManager = toolManager;
  }

  // injected dependency
  private SearchService searchService = null;
  /** @param searchService the searchService to set */
  public void setSearchService(SearchService searchService) {
    this.searchService = searchService;
  }

  // injected dependency
  private SearchIndexBuilder searchIndexBuilder = null;

  /** @param searchIndexBuilder the searchIndexBuilder to set */
  public void setSearchIndexBuilder(SearchIndexBuilder searchIndexBuilder) {
    this.searchIndexBuilder = searchIndexBuilder;
  }

  /** Syllabus Services */
  private SyllabusManager syllabusManager;

  public void setSyllabusManager(SyllabusManager syllabusManager) {
    this.syllabusManager = syllabusManager;
  }

  public void init() {

    if ("true".equals(serverConfigurationService.getString("search.enable", "false"))) {
      for (Iterator i = addEvents.iterator(); i.hasNext(); ) {
        searchService.registerFunction((String) i.next());
      }

      for (Iterator i = removeEvents.iterator(); i.hasNext(); ) {
        searchService.registerFunction((String) i.next());
      }

      searchIndexBuilder.registerEntityContentProducer(this);
    }
  }

  public boolean canRead(String reference) {
    String siteId = getSiteId(reference);
    String sdId = getId(reference);

    // check if user can access this site
    Site site;
    try {
      site = siteService.getSiteVisit(siteId);
    } catch (IdUnusedException e) {
      log.debug("Invalid siteId: " + siteId);
      return false;
    } catch (PermissionException e) {
      log.debug("No access to site: " + siteId);
      return false;
    }

    // check user can access the tool, it might be hidden
    ToolConfiguration toolConfig = site.getToolForCommonId("sakai.syllabus");
    if (toolConfig == null) return false;
    if (!toolManager.isVisible(site, toolConfig)) {
      log.debug("No access to tool in site: " + siteId);
      return false;
    }

    // don't display anything if syllabus is being redirected to an external URL
    SyllabusItem ss = syllabusManager.getSyllabusItemByContextId(getSiteId(reference));
    if (ss != null) {
      if (!StringUtils.isBlank(ss.getRedirectURL())) return false;
    }

    boolean isMaintain = siteService.allowUpdateSite(siteId);
    long currentTime = Calendar.getInstance().getTimeInMillis();
    SyllabusData sd = syllabusManager.getSyllabusData(sdId);

    // if item is draft and not maintainer, fail
    if (StringUtils.equals(sd.getStatus(), SyllabusData.ITEM_DRAFT) && !isMaintain) {
      return false;
    }

    // check dates are within range for normal users
    long startDate = dateToLong(sd.getStartDate());
    long endDate = dateToLong(sd.getEndDate());
    // only check dates if not maintain
    if (!isMaintain) {
      // if we have a startDate and our currentTime is before it, fail
      if (startDate > 0 && currentTime < startDate) {
        return false;
      }
      // if we have an endDate and our currentTime is after it, fail
      if (endDate > 0 && currentTime > endDate) {
        return false;
      }
    }

    // else succeed
    return true;
  }

  // conert date to long milliseconds, nullsafe.
  private long dateToLong(Date d) {
    if (d != null) {
      return d.getTime();
    } else {
      return 0;
    }
  }

  public Integer getAction(Event event) {
    String evt = event.getEvent();
    if (evt == null) return SearchBuilderItem.ACTION_UNKNOWN;
    for (Iterator i = addEvents.iterator(); i.hasNext(); ) {
      String match = (String) i.next();
      if (evt.equals(match)) {
        return SearchBuilderItem.ACTION_ADD;
      }
    }
    for (Iterator i = removeEvents.iterator(); i.hasNext(); ) {
      String match = (String) i.next();
      if (evt.equals(match)) {
        return SearchBuilderItem.ACTION_DELETE;
      }
    }
    return SearchBuilderItem.ACTION_UNKNOWN;
  }

  public String getContainer(String ref) {
    log.debug("getContainer(String " + ref + ")");
    return "/site/" + getSiteId(ref);
  }

  public String getContent(String reference) {

    SyllabusData sd = syllabusManager.getSyllabusData(getId(reference));

    StringBuilder sb = new StringBuilder();
    if (sd != null) {
      sb.append(formattedText.convertFormattedTextToPlaintext(sd.getAsset()));
      Set<SyllabusAttachment> attachments =
          syllabusManager.getSyllabusAttachmentsForSyllabusData(sd);
      if (attachments != null && attachments.size() > 0) {
        Iterator<SyllabusAttachment> iter = attachments.iterator();
        while (iter.hasNext()) {
          try {
            SyllabusAttachment at = iter.next();
            String id = URLDecoder.decode(at.getUrl());
            if (id.startsWith("/access/")) id = id.substring(7);
            sb.append("\n");
            sb.append(at.getName() + " ");
            EntityContentProducer ecp = searchIndexBuilder.newEntityContentProducer(id);
            String attachmentDigest = ecp.getContent(id);
            sb.append(attachmentDigest);
          } catch (Exception e) {
            log.info("Failed to digest attachment: " + e.getMessage());
          }
        }
      }
    }
    return sb.toString();
  }

  public Reader getContentReader(String reference) {
    return new StringReader(getContent(reference));
  }

  public Map getCustomProperties(String ref) {
    // TODO Auto-generated method stub
    return null;
  }

  public String getCustomRDF(String ref) {
    // TODO Auto-generated method stub
    return null;
  }

  public String getId(String ref) {
    String[] refParts = ref.split("/");
    if (refParts.length == 4) return refParts[3];
    else return "";
  }

  /** Deprecated method */
  public List getSiteContent(String context) {
    log.warn("DEPRECATED method getSiteContent called");
    return null;
  }

  public Iterator getSiteContentIterator(String context) {
    log.debug("getSiteContentIterator(String " + context + ")");
    List<String> out = new ArrayList<String>();

    SyllabusItem siteSyllabus = syllabusManager.getSyllabusItemByContextId(context);
    if (siteSyllabus == null) {
      log.debug("No syllabus for site: " + context);
      return out.iterator();
    }

    Set syllabusData = syllabusManager.getSyllabiForSyllabusItem(siteSyllabus);
    log.debug("got a list of " + syllabusData.size() + " syllabus items");
    Iterator iter = syllabusData.iterator();
    while (iter.hasNext()) {
      SyllabusData sd = (SyllabusData) iter.next();
      String ref = buildRefForContextAndId(context, sd.getSyllabusId());
      log.debug("adding " + ref);
      out.add(ref);
    }

    return out.iterator();
  }

  private String buildRefForContextAndId(String context, Long id) {
    String ret = "/syllabus/" + context + "/" + id.toString();
    return ret;
  }

  public String getSiteId(String reference) {
    return EntityReference.getIdFromRef(reference);
  }

  public String getSubType(String ref) {
    return "";
  }

  public String getTitle(String reference) {
    log.debug("getTitle: " + reference);
    SyllabusData sd = syllabusManager.getSyllabusData(getId(reference));
    if (sd != null) return sd.getTitle();

    return "";
  }

  public String getAuthor(String reference) {
    log.debug("getAuthor: " + reference);
    SyllabusData sd = syllabusManager.getSyllabusData(getId(reference));
    if (sd != null) {
      SyllabusItem sdi = sd.getSyllabusItem();
      SyllabusItem si = syllabusManager.getSyllabusItem(sdi.getSurrogateKey());
      if (si != null) {
        return si.getUserId();
      }
    }
    return "";
  }

  public String getTool() {
    return toolName;
  }

  public String getType(String ref) {
    log.debug("getType: " + ref);
    return "Syllabus";
  }

  public String getUrl(String reference) {
    log.debug("getUrl(" + reference + ")");

    String url = null;
    String context = "/site/" + this.getSiteId(reference);
    log.debug("context: " + context);

    try {
      url = developerHelperService.getToolViewPath("sakai.syllabus", null, null, context);
      log.debug("got url" + url);
    } catch (Exception e) {
      log.warn("Could not get the url");
    }
    return developerHelperService.getConfigurationSetting("portalPath", "/portal") + url;
  }

  public boolean isContentFromReader(String reference) {
    return false;
  }

  public boolean isForIndex(String reference) {
    SyllabusData sd = syllabusManager.getSyllabusData(getId(reference));
    if (sd != null) {
      log.debug("we will index " + reference);
      return true;
    }

    return false;
  }

  public boolean matches(String reference) {
    if (reference == null || "".equals(reference)) {
      return false;
    }
    try {
      String prefix = EntityReference.getPrefix(reference);
      log.debug("checking if " + prefix + " matches");
      if (toolName.equals(prefix)) return true;
    } catch (Exception e) {
      log.warn("unable to parse reference: " + reference + ", " + e);
      log.debug(e);
    }
    return false;
  }

  public boolean matches(Event event) {
    // TODO Auto-generated method stub
    return matches(event.getResource());
  }

  @Override
  public String getMimeType(String ref) {
    return "text/plain";
  }

  @Override
  public String getDigesterClass(String ref) {
    return this.getClass().getSimpleName();
  }
}
