package org.sakaiproject.component.app.messageforums.entity;

import java.io.Reader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.sakaiproject.api.app.messageforums.Attachment;
import org.sakaiproject.api.app.messageforums.DiscussionForum;
import org.sakaiproject.api.app.messageforums.DiscussionTopic;
import org.sakaiproject.api.app.messageforums.Topic;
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

public class MessageForumsTopicEntityContentProducer
    implements EntityContentProducer, PortalUrlEnabledProducer {

  private static Log log = LogFactory.getLog(MessageForumsTopicEntityContentProducer.class);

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
    String topicId = EntityReference.getIdFromRefByKey(reference, "Topic");
    boolean canRead = false;
    DiscussionTopic dt = discussionForumManager.getTopicById(Long.valueOf(topicId));
    final Date dateNow = new Date();
    if (dt != null) {
      DiscussionForum df = discussionForumManager.getForumById(dt.getOpenForum().getId());
      canRead = uIPermissionManager.isRead(dt, df);
      final Date dtOpenDate = dt.getOpenDate();
      final Date dtCloseDate = dt.getCloseDate();
      if (df != null) {
        final Date dfOpenDate = df.getOpenDate();
        final Date dfCloseDate = df.getCloseDate();
        if (dfOpenDate != null && df.getAvailabilityRestricted() && dateNow.before(dfOpenDate)) {
          canRead = false;
        }
        if (dfCloseDate != null && df.getAvailabilityRestricted() && dateNow.after(dfCloseDate)) {
          canRead = false;
        }
      }
      if (dtOpenDate != null && dt.getAvailabilityRestricted() && dateNow.before(dtOpenDate)) {
        canRead = false;
      }
      if (dtCloseDate != null && dt.getAvailabilityRestricted() && dateNow.after(dtCloseDate)) {
        canRead = false;
      }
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
    String topicId = EntityReference.getIdFromRefByKey(reference, "Topic");
    Topic dt = discussionForumManager.getTopicByIdWithAttachments(Long.valueOf(topicId));
    StringBuilder sb = new StringBuilder();
    if (dt != null) {
      sb.append(FormattedText.convertFormattedTextToPlaintext(dt.getShortDescription()) + "\n");
      sb.append(FormattedText.convertFormattedTextToPlaintext(dt.getExtendedDescription()));
      List attachments = dt.getAttachments();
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
    return EntityReference.getIdFromRefByKey(ref, "Topic");
  }

  /** Deprecated method */
  public List getSiteContent(String context) {
    log.warn("DEPRECATED method getSiteContent called");
    return null;
  }

  public Iterator getSiteContentIterator(String context) {
    log.debug("getSiteContentIterator(String " + context + ")");
    List<Topic> topics = discussionForumManager.getTopicsInSite(context);
    log.debug("got a list of " + topics.size() + " topics");
    List<String> out = new ArrayList<String>();
    for (int i = 0; i < topics.size(); i++) {
      Topic t = (Topic) topics.get(i);
      String ref = buildRefForContextAndId(context, t.getId());
      log.debug("adding " + ref);
      out.add(ref);
    }

    return out.iterator();
  }

  private String buildRefForContextAndId(String context, Long topicId) {
    /// forums/site/705b3a28-e04d-4858-8b66-77fa9d9c9121/Message/2
    String ret = "/forums/site/" + context + "/Topic/" + topicId.toString();
    return ret;
  }

  public String getSiteId(String reference) {
    return EntityReference.getIdFromRefByKey(reference, "site");
  }

  public String getSubType(String ref) {
    log.debug("getSubType: " + ref);
    return "topic";
  }

  public String getTitle(String reference) {
    log.debug("getTitle: " + reference);
    String topicId = EntityReference.getIdFromRefByKey(reference, "Topic");

    DiscussionTopic t = discussionForumManager.getTopicById(Long.valueOf(topicId));
    if (t != null) return t.getTitle();

    return "";
  }

  public String getAuthor(String reference) {
    log.debug("getTitle: " + reference);
    String topicId = EntityReference.getIdFromRefByKey(reference, "Topic");

    DiscussionTopic t = discussionForumManager.getTopicById(Long.valueOf(topicId));
    if (t != null) return t.getCreatedBy();

    return "";
  }

  public String getTool() {
    return toolName;
  }

  public String getType(String ref) {
    log.debug("getType: " + ref);
    return "Topic";
  }

  public String getUrl(String reference) {
    log.debug("getUrl(" + reference + ")");
    return "/direct/forum_topic/" + EntityReference.getIdFromRefByKey(reference, "Topic");
  }

  public boolean isContentFromReader(String reference) {
    return false;
  }

  public boolean isForIndex(String reference) {
    String topicId = EntityReference.getIdFromRefByKey(reference, "Topic");
    DiscussionTopic t = discussionForumManager.getTopicById(Long.valueOf(topicId));
    if (t != null) {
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
