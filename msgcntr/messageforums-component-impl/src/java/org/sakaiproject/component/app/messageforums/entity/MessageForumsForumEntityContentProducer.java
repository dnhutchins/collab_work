package org.sakaiproject.component.app.messageforums.entity;

import java.io.Reader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.sakaiproject.api.app.messageforums.Attachment;
import org.sakaiproject.api.app.messageforums.DiscussionForum;
import org.sakaiproject.api.app.messageforums.ui.DiscussionForumManager;
import org.sakaiproject.api.app.messageforums.ui.UIPermissionsManager;
import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.entitybroker.DeveloperHelperService;
import org.sakaiproject.entitybroker.EntityBroker;
import org.sakaiproject.entitybroker.EntityReference;
import org.sakaiproject.event.api.Event;
import org.sakaiproject.search.api.EntityContentProducer;
import org.sakaiproject.search.api.PortalUrlEnabledProducer;
import org.sakaiproject.search.api.SearchIndexBuilder;
import org.sakaiproject.search.api.SearchService;
import org.sakaiproject.search.model.SearchBuilderItem;
import org.sakaiproject.util.FormattedText;

public class MessageForumsForumEntityContentProducer
    implements EntityContentProducer, PortalUrlEnabledProducer {

  private static Log log = LogFactory.getLog(MessageForumsForumEntityContentProducer.class);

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

  private ServerConfigurationService serverConfigurationService;

  public void setServerConfigurationService(ServerConfigurationService serverConfigurationService) {
    this.serverConfigurationService = serverConfigurationService;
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

  /** Forums Services */
  private DiscussionForumManager discussionForumManager;

  public void setDiscussionForumManager(DiscussionForumManager discussionForumManager) {
    this.discussionForumManager = discussionForumManager;
  }

  public void setUIPermissionManager(UIPermissionsManager permissionManager) {
    uIPermissionManager = permissionManager;
  }

  private UIPermissionsManager uIPermissionManager;

  private EntityBroker entityBroker;

  public void setEntityBroker(EntityBroker eb) {
    this.entityBroker = eb;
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
    String forumId = EntityReference.getIdFromRefByKey(reference, "Forum");
    boolean canRead = false;
    DiscussionForum df = discussionForumManager.getForumById(Long.valueOf(forumId));
    if (df != null) {
      canRead = uIPermissionManager.isRead(df);
    }
    return canRead;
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
    log.debug("getting content for " + reference);
    String forumId = EntityReference.getIdFromRefByKey(reference, "Forum");
    DiscussionForum df = discussionForumManager.getForumById(Long.valueOf(forumId));
    StringBuilder sb = new StringBuilder();
    if (df != null) {
      sb.append(FormattedText.convertFormattedTextToPlaintext(df.getShortDescription()) + "\n");
      sb.append(FormattedText.convertFormattedTextToPlaintext(df.getExtendedDescription()));
      List attachments = df.getAttachments();
      if (attachments != null && attachments.size() > 0) {
        for (int q = 0; q < attachments.size(); q++) {
          try {
            Attachment at = (Attachment) attachments.get(q);
            String id = "/content" + at.getAttachmentId();
            sb.append("\n");
            sb.append(at.getAttachmentName() + " ");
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
    return EntityReference.getIdFromRefByKey(ref, "Forum");
  }

  /** Deprecated method */
  public List getSiteContent(String context) {
    log.warn("DEPRECATED method getSiteContent called");
    return null;
  }

  public Iterator getSiteContentIterator(String context) {
    log.debug("getSiteContentIterator(String " + context + ")");
    List<DiscussionForum> forums = discussionForumManager.getDiscussionForums(context);
    log.debug("got a list of " + forums.size() + " forums");
    List<String> out = new ArrayList<String>();
    for (int i = 0; i < forums.size(); i++) {
      DiscussionForum df = (DiscussionForum) forums.get(i);
      String ref = buildRefForContextAndId(context, df.getId());
      log.debug("adding " + ref);
      out.add(ref);
    }

    return out.iterator();
  }

  private String buildRefForContextAndId(String context, Long forumId) {
    String ret = "/forums/site/" + context + "/Forum/" + forumId.toString();
    return ret;
  }

  public String getSiteId(String reference) {
    return EntityReference.getIdFromRefByKey(reference, "site");
  }

  public String getSubType(String ref) {
    log.debug("getSubType: " + ref);
    return "forum";
  }

  public String getTitle(String reference) {
    log.debug("getTitle: " + reference);
    String forumId = EntityReference.getIdFromRefByKey(reference, "Forum");
    DiscussionForum df = discussionForumManager.getForumById(Long.valueOf(forumId));
    if (df != null) return df.getTitle();

    return "";
  }

  public String getAuthor(String reference) {
    log.debug("getAuthor: " + reference);
    String forumId = EntityReference.getIdFromRefByKey(reference, "Forum");
    DiscussionForum df = discussionForumManager.getForumById(Long.valueOf(forumId));
    if (df != null) return df.getCreatedBy();

    return "";
  }

  public String getTool() {
    return toolName;
  }

  public String getType(String ref) {
    log.debug("getType: " + ref);
    return "Forum";
  }

  public String getUrl(String reference) {
    log.debug("getUrl(" + reference + ")");

    String url = null;
    Map<String, String> params = new HashMap<String, String>();
    String forumId = EntityReference.getIdFromRefByKey(reference, "Forum");
    DiscussionForum df = discussionForumManager.getForumById(Long.valueOf(forumId));

    if (df != null) {
      params.put("forumId", forumId);

      String context = "/site/" + this.getSiteId(reference);
      log.debug("context: " + context);

      String path = "/discussionForum/forum/dfForumDirect";

      try {
        url = developerHelperService.getToolViewPath("sakai.forums", path, params, context);
        log.debug("got url" + url);
      } catch (Exception e) {
        log.warn("Could not get the url for forum: " + forumId);
      }
    }
    return developerHelperService.getConfigurationSetting("portalPath", "/portal") + url;
  }

  public boolean isContentFromReader(String reference) {
    return false;
  }

  public boolean isForIndex(String reference) {
    String forumId = EntityReference.getIdFromRefByKey(reference, "Forum");
    DiscussionForum df = discussionForumManager.getForumById(Long.valueOf(forumId));
    if (df != null) {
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
      if (toolName.equals(prefix) && (getId(reference) != null)) return true;
    } catch (Exception e) {
      log.warn("unable to parse reference: " + reference + ", " + e);
      if (log.isDebugEnabled()) {
        log.debug(e);
      }
    }
    return false;
  }

  public boolean matches(Event event) {
    // TODO Auto-generated method stub
    return matches(event.getResource());
  }

  public String getMimeType(String ref) {
    return "text/plain";
  }

  public String getDigesterClass(String ref) {
    return this.getClass().getSimpleName();
  }
}
