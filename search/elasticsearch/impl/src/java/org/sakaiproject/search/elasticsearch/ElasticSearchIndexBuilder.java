/**
 * ******************************************************************************** $URL$ $Id$
 * **********************************************************************************
 *
 * <p>Copyright (c) 2003, 2004, 2005, 2006, 2007, 2008 The Sakai Foundation
 *
 * <p>Licensed under the Educational Community License, Version 2.0 (the "License"); you may not use
 * this file except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.osedu.org/licenses/ECL-2.0
 *
 * <p>Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * <p>********************************************************************************
 */
package org.sakaiproject.search.elasticsearch;

import static org.elasticsearch.common.xcontent.XContentFactory.jsonBuilder;
import static org.elasticsearch.index.query.QueryBuilders.boolQuery;
import static org.elasticsearch.index.query.QueryBuilders.functionScoreQuery;
import static org.elasticsearch.index.query.QueryBuilders.termQuery;

import java.io.IOException;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Timer;
import java.util.TimerTask;
import java.util.TreeMap;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang.StringUtils;
import org.elasticsearch.action.ActionListener;
import org.elasticsearch.action.DocWriteRequest;
import org.elasticsearch.action.DocWriteRequest.OpType;
import org.elasticsearch.action.ListenableActionFuture;
import org.elasticsearch.action.admin.indices.create.CreateIndexRequest;
import org.elasticsearch.action.admin.indices.create.CreateIndexResponse;
import org.elasticsearch.action.admin.indices.delete.DeleteIndexRequest;
import org.elasticsearch.action.admin.indices.exists.indices.IndicesExistsRequest;
import org.elasticsearch.action.admin.indices.exists.indices.IndicesExistsResponse;
import org.elasticsearch.action.admin.indices.flush.FlushRequest;
import org.elasticsearch.action.admin.indices.refresh.RefreshRequest;
import org.elasticsearch.action.admin.indices.refresh.RefreshResponse;
import org.elasticsearch.action.bulk.BulkItemResponse;
import org.elasticsearch.action.bulk.BulkRequestBuilder;
import org.elasticsearch.action.bulk.BulkResponse;
import org.elasticsearch.action.delete.DeleteRequest;
import org.elasticsearch.action.delete.DeleteRequestBuilder;
import org.elasticsearch.action.delete.DeleteResponse;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.index.IndexRequestBuilder;
import org.elasticsearch.action.index.IndexResponse;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.search.SearchType;
import org.elasticsearch.action.update.UpdateRequest;
import org.elasticsearch.action.update.UpdateRequestBuilder;
import org.elasticsearch.client.Client;
import org.elasticsearch.common.settings.loader.JsonSettingsLoader;
import org.elasticsearch.common.util.concurrent.EsRejectedExecutionException;
import org.elasticsearch.common.xcontent.XContentBuilder;
import org.elasticsearch.common.xcontent.XContentType;
import org.elasticsearch.index.query.functionscore.FunctionScoreQueryBuilder;
import org.elasticsearch.index.query.functionscore.ScoreFunctionBuilders;
import org.elasticsearch.index.reindex.BulkByScrollResponse;
import org.elasticsearch.index.reindex.DeleteByQueryAction;
import org.elasticsearch.rest.RestStatus;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.sakaiproject.authz.api.SecurityAdvisor;
import org.sakaiproject.authz.api.SecurityService;
import org.sakaiproject.cluster.api.ClusterNode;
import org.sakaiproject.cluster.api.ClusterService;
import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.component.cover.ComponentManager;
import org.sakaiproject.event.api.Event;
import org.sakaiproject.event.api.Notification;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.exception.PermissionException;
import org.sakaiproject.exception.TypeException;
import org.sakaiproject.search.api.EntityContentProducer;
import org.sakaiproject.search.api.SearchIndexBuilder;
import org.sakaiproject.search.api.SearchService;
import org.sakaiproject.search.model.SearchBuilderItem;
import org.sakaiproject.site.api.Site;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.site.api.ToolConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ElasticSearchIndexBuilder implements SearchIndexBuilder {

  private static Logger log = LoggerFactory.getLogger(ElasticSearchIndexBuilder.class);

  public static final String SEARCH_TOOL_ID = "sakai.search";
  private static final SecurityAdvisor allowAllAdvisor;

  private SiteService siteService;
  private SecurityService securityService;
  private ServerConfigurationService serverConfigurationService;

  private List<EntityContentProducer> producers = new ArrayList<EntityContentProducer>();
  private Client client;
  private String indexName;

  /**
   * Number of documents to index at a time for each run of the context indexing task (defaults to
   * 500). Setting this too low will slow things down, setting it to high won't allow all nodes in
   * the cluster to share the load.
   */
  private int contentIndexBatchSize = 500;

  /**
   * Number of actions to send in one elasticsearch bulk index call defaults to 10. Setting this to
   * too high a number will have memory implications as you'll be keeping more content in memory
   * until the request is executed.
   */
  private int bulkRequestSize = 10;

  /**
   * by default the mapping in configured in the mapping.json file. This can be overridden by
   * injecting json into this property.
   *
   * <p>See {@link <a href="http://www.elasticsearch.org/guide/reference/mapping/">elasticsearch
   * mapping reference</a> } for more information on configuration that is available. For example,
   * if you want to change the analyzer config for a particular field this is the place to do it.
   */
  private String mapping = null;

  /**
   * Expects a JSON string of ElasticSearch index settings. You can set this in your
   * sakai.properties files and inject a value using the
   * indexSettings@org.sakaiproject.search.api.SearchIndexBuilder property. By default this value is
   * configured by the indexSettings.json files.
   *
   * <p>See {@link <a
   * href="http://www.elasticsearch.org/guide/reference/index-modules/">elasticsearch index
   * modules</a>} for more information on configuration that is available.
   */
  private String indexSettings = null;

  /** indexing thread that performs loading the actual content into the index. */
  private Timer contentIndexTimer;

  /** indexing thread that retries failed operations */
  private Timer retryIndexTimer = new Timer("[elasticsearch retry indexer]", true);

  /** thread that processes bulk rebuild operations */
  private Timer rebuildTimer = new Timer("[elasticsearch rebuild process]", true);

  /**
   * number seconds of wait after startup before starting the BulkContentIndexerTask (defaults to 3
   * minutes)
   */
  private int delay = 180;

  /** how often the BulkContentIndexerTask runs in seconds (defaults to 1 minute) */
  private int period = 60;

  /** how long a write request waits for unavailable shards (defaults to 5 seconds) */
  private String writeTimeout = "5s";

  /** the write consistency level to use (defaults to ONE) */
  // private WriteConsistencyLevel writeConsistencyLevel = WriteConsistencyLevel.ONE;

  /**
   * set to false if you want to index all content, not just sites that have the search tool placed
   */
  private boolean onlyIndexSearchToolSites = true;

  /** set to false to include user site content in index */
  private boolean excludeUserSites = true;

  private long startTime;
  private long lastLoad;

  /**
   * comma separated list of sites to always ignore when indexing. Defaults to ~admin, !admin,
   * PortfolioAdmin use injection to set this value.
   */
  private String ignoredSites = null;

  /**
   * parsed list of ignoredSites configuration. If you wish to change this use the ignoredSites
   * field not this one to avoid having to change Spring xml
   */
  private List<String> ignoredSitesList = new ArrayList<>();

  private String thisNodeName;

  private Map<String, String> settings = new HashMap<>();

  private Set<String> pendingUpdates = Collections.synchronizedSet(new HashSet<>());

  @SuppressWarnings("rawtypes")
  private Set<ListenableActionFuture> pendingOps = Collections.synchronizedSet(new HashSet<>());

  @SuppressWarnings("rawtypes")
  private List<DocWriteRequest> failedRequests = Collections.synchronizedList(new ArrayList<>());

  // Currently pending documents, and their failure counts
  private Map<String, Integer> currentPending = Collections.synchronizedMap(new HashMap<>());

  private long querySeed = 0;

  private boolean isLoadingIndex = false;

  @SuppressWarnings("rawtypes")
  public List<String> getPendingOps() {
    Set<ListenableActionFuture> pending;
    synchronized (pendingOps) {
      pending = new HashSet<>(pendingOps);
    }
    List<String> response = new ArrayList<>();
    for (ListenableActionFuture laf : pending) {
      try {
        response.add(laf.get().getClass().getName());
      } catch (Exception ex) {
        log.error("Error getting pending op class: " + ex.getMessage());
      }
    }
    return response;
  }

  @SuppressWarnings("rawtypes")
  public List<String> getFailedRequests() {
    List<DocWriteRequest> subRequests;
    synchronized (failedRequests) {
      subRequests = new ArrayList<>(failedRequests.subList(0, failedRequests.size()));
    }
    List<String> response = new ArrayList<>();
    for (DocWriteRequest subRequest : subRequests) {
      switch (subRequest.opType()) {
        case CREATE:
        case INDEX:
          response.add("INDEX: " + ((IndexRequest) subRequest).id());
          break;
        case UPDATE:
          response.add("UPDATE: " + ((UpdateRequest) subRequest).id());
          break;
        case DELETE:
          response.add("DELETE: " + ((DeleteRequest) subRequest).id());
          break;
      }
    }
    return response;
  }

  public Map<String, Integer> getCurrentOps() {
    synchronized (currentPending) {
      return new HashMap<>(currentPending);
    }
  }

  public int sizePendingOps() {
    return pendingOps.size();
  }

  public int sizeFailedRequets() {
    return failedRequests.size();
  }

  public int sizeCurrentPending() {
    return currentPending.size();
  }

  static {
    allowAllAdvisor =
        new SecurityAdvisor() {
          public SecurityAdvice isAllowed(String userId, String function, String reference) {
            return SecurityAdvice.ALLOWED;
          }
        };
  }

  public boolean isEnabled() {
    return serverConfigurationService.getBoolean("search.enable", false);
  }

  public boolean hasPendingOps() {
    return !pendingOps.isEmpty();
  }

  public void init() {
    if (!isEnabled()) {
      log.debug("ElasticSearch is not enabled. Set search.enable=true to change that.");
      return;
    }

    querySeed = new Date().getTime();

    if (ignoredSites != null) {
      ignoredSitesList = Arrays.asList(ignoredSites.split(","));
    } else {
      ignoredSitesList.add("~admin");
      ignoredSitesList.add("!admin");
      ignoredSitesList.add("PortfolioAdmin");
    }

    // if there is a value here its been overridden by injection, we will use the overridden
    // configuration
    if (org.apache.commons.lang.StringUtils.isEmpty(mapping)) {
      try {
        StringWriter writer = new StringWriter();
        IOUtils.copy(
            ElasticSearchService.class.getResourceAsStream(
                "/org/sakaiproject/search/elastic/bundle/mapping.json"),
            writer,
            "UTF-8");
        mapping = writer.toString();
      } catch (Exception ex) {
        log.error("Failed to load mapping config: " + ex.getMessage(), ex);
      }
    }
    log.debug("ElasticSearch mapping will be configured as follows:" + mapping);

    if (org.apache.commons.lang.StringUtils.isEmpty(indexSettings)) {
      try {
        StringWriter writer = new StringWriter();
        IOUtils.copy(
            ElasticSearchService.class.getResourceAsStream(
                "/org/sakaiproject/search/elastic/bundle/indexSettings.json"),
            writer,
            "UTF-8");
        indexSettings = writer.toString();
      } catch (Exception ex) {
        log.error("Failed to load indexSettings config: " + ex.getMessage(), ex);
      }
    }

    JsonSettingsLoader loader = new JsonSettingsLoader(true);

    try {
      settings = loader.load(indexSettings);
    } catch (IOException e) {
      log.error("problem loading indexSettings:" + e.getMessage(), e);
    }

    // load anything set into the ServerConfigurationService that starts with "elasticsearch.index."
    // this will
    // override anything set in the indexSettings config
    for (ServerConfigurationService.ConfigItem configItem :
        serverConfigurationService.getConfigData().getItems()) {
      if (configItem.getName().startsWith(ElasticSearchService.CONFIG_PROPERTY_PREFIX + "index.")) {
        String propertyName =
            configItem.getName().replaceFirst(ElasticSearchService.CONFIG_PROPERTY_PREFIX, "");
        settings.put(propertyName, (String) configItem.getValue());
      }
    }

    if (log.isDebugEnabled()) {
      for (String name : settings.keySet()) {
        log.debug("index property '" + name + "' set to: " + settings.get(name));
      }
    }

    startContentTimer();
    retryIndexTimer.schedule(new RetryIndexerTask(), 0, (period * 1000));
  }

  private void startContentTimer() {
    startContentTimer(false);
  }

  private void startContentTimer(Boolean immediate) {
    contentIndexTimer = new Timer("[elasticsearch content indexer]", true);
    if (serverConfigurationService.getBoolean("content.digestion.enable", false)) {
      contentIndexTimer.schedule(
          new BulkContentIndexerTask(), immediate ? 0 : (delay * 1000), (period * 1000));
    } else {
      log.info("ElasticSearch Bulk Content Indexing is disabled");
    }
  }

  private void stopContentTimer() {
    contentIndexTimer.cancel();
  }

  /** register an entity content producer to provide content to the search engine {@inheritDoc} */
  public void registerEntityContentProducer(EntityContentProducer ecp) {
    log.debug("register " + ecp);
    producers.add(ecp);
  }

  /** Add a resource to the indexing queue {@inheritDoc} */
  public void addResource(Notification notification, Event event) {

    log.debug("Add resource " + notification + "::" + event);

    if (!isEnabled()) {
      log.debug("ElasticSearch is not enabled. Set search.enable=true to change that.");
      return;
    }

    String resourceName = event.getResource();
    if (resourceName == null) {
      // default if null
      resourceName = "";
    }
    if (resourceName.length() > 255) {
      log.warn(
          "Entity Reference is longer than 255 characters, not indexing. Reference="
              + resourceName);
      return;
    }
    EntityContentProducer ecp = newEntityContentProducer(event);

    if (ecp == null || ecp.getSiteId(resourceName) == null) {
      log.debug("Not indexing " + resourceName + " as it has no context");
      return;
    }

    String siteId = ecp.getSiteId(resourceName);

    if (onlyIndexSearchToolSites) {
      try {
        Site s = siteService.getSite(siteId);
        ToolConfiguration t = s.getToolForCommonId(SEARCH_TOOL_ID);
        if (t == null) {
          log.debug("Not indexing " + resourceName + " as it has no search tool");
          return;
        }
      } catch (Exception ex) {
        log.debug("Not indexing  " + resourceName + " as it has no site", ex);
        return;
      }
    }

    IndexAction action = IndexAction.getAction(ecp.getAction(event));

    if (action == IndexAction.ADD && pendingUpdates.contains(resourceName)) {
      // Leaving the code below commented out, in case I need to go back to it.
      // After testing with the below logic, I concluded that there is no need to retry since
      // the digestion is still pending, and when that takes place, it will alway digest the
      // latest content
      //
      // N/A: There is already an ADD action pending, we will wait 30 seconds for the next bulk
      // N/A: proccessing before retrying this action
      // N/A: Timer updateTimer = new Timer("[elasticsearch update retry timer]", false);
      // N/A: updateTimer.schedule(new UpdateTimerTask(notification,event), 30000);
      // N/A: log.debug("addResource() called for resource already in queue, retruing in 30
      // seconds");
      log.debug("addResource() called for resource already in queue, ignoring request");
      return;
    }

    log.debug("Action on '" + resourceName + "' detected as " + action.name());

    switch (action) {
      case ADD:
        synchronized (pendingUpdates) {
          pendingUpdates.add(resourceName);
        }
        try {
          RefreshRequest request = new RefreshRequest(indexName);
          client.admin().indices().refresh(request);
          deleteDocumentsByReference(resourceName, siteId);
          indexAdd(resourceName, ecp);
        } catch (Exception ex) {
          log.warn("Error indexing content", ex);
        }
        break;
      case DELETE:
        deleteDocumentsByReference(resourceName, siteId);
        break;
      default:
        throw new UnsupportedOperationException(action + " is not yet supported");
    }
  }

  // See comments in method above as to why this is here
  //
  // N/A:   protected class UpdateTimerTask extends TimerTask {
  // N/A:     Notification notification;
  // N/A:     Event event;
  // N/A:     public UpdateTimerTask(Notification notification, Event event) {
  // N/A:       this.notification = notification;
  // N/A:       this.event = event;
  // N/A:     }
  // N/A:     public void run() {
  // N/A:       try {
  // N/A:         addResource(notification,event);
  // N/A:       } catch (Exception e) {
  // N/A:         log.error("content indexing failure: " + e.getMessage(), e);
  // N/A:       }
  // N/A:     }
  // N/A:   }

  /**
   * Establish a security advisor to allow the "embedded" work to occur with no need for additional
   * security permissions.
   */
  protected void enableAzgSecurityAdvisor() {
    // put in a security advisor so we can do our work without need of further permissions
    securityService.pushAdvisor(allowAllAdvisor);
  }

  /** Disable the security advisor. */
  protected void disableAzgSecurityAdvisor() {
    SecurityAdvisor popped = securityService.popAdvisor(allowAllAdvisor);
    if (!allowAllAdvisor.equals(popped)) {
      if (popped == null) {
        log.debug("Someone has removed our advisor.");
      } else {
        log.debug("Removed someone elses advisor, adding it back.");
        securityService.pushAdvisor(popped);
      }
    }
  }

  /**
   * @param resourceName
   * @param ecp
   * @return
   */
  protected IndexRequestBuilder prepareIndex(
      String resourceName, EntityContentProducer ecp, boolean includeContent) throws IOException {
    return client
        .prepareIndex(indexName, ElasticSearchService.SAKAI_DOC_TYPE, null)
        .setSource(buildIndexRequest(ecp, resourceName, includeContent))
        .setTimeout(writeTimeout);
  }

  /**
   * @param resourceName
   * @param ecp
   * @return
   */
  protected UpdateRequestBuilder prepareUpdate(
      String docId, String resourceName, EntityContentProducer ecp, boolean includeContent)
      throws IOException {
    return client
        .prepareUpdate(indexName, ElasticSearchService.SAKAI_DOC_TYPE, docId)
        .setDoc(buildIndexRequest(ecp, resourceName, includeContent))
        .setTimeout(writeTimeout);
  }

  /**
   * @param resourceName
   * @param ecp
   * @param includeContent
   * @return
   */
  protected void indexAdd(
      final String resourceName, EntityContentProducer ecp, boolean includeContent) {
    if (!ecp.isForIndex(resourceName)) {
      log.debug("isForIndex false for " + resourceName + " so not adding resource to index");
      return;
    }
    try {
      final IndexRequestBuilder requestBuilder = prepareIndex(resourceName, ecp, includeContent);
      final ListenableActionFuture<IndexResponse> op = requestBuilder.execute();
      ActionListener<IndexResponse> listener =
          new ActionListener<IndexResponse>() {
            public void onResponse(IndexResponse response) {
              pendingOps.remove(op);
              log.debug("Resource " + resourceName + " indexed successfully");
            }

            public void onFailure(Exception t) {
              pendingOps.remove(op);
              log.error(
                  "Document " + resourceName + " failed to index with error " + t.getMessage(), t);
              failedRequests.add(requestBuilder.request());
            }
          };
      op.addListener(listener);
      pendingOps.add(op);
    } catch (IOException e) {
      log.error("Document " + resourceName + " failed to index with error " + e.getMessage(), e);
    }
  }

  /**
   * schedules content for indexing.
   *
   * @param resourceName
   * @param ecp
   * @return
   */
  protected void indexAdd(final String resourceName, EntityContentProducer ecp) {
    indexAdd(resourceName, ecp, false);
  }

  /**
   * build up the elasticsearch request
   *
   * @param ecp
   * @param resourceName
   * @return
   * @throws IOException
   */
  protected XContentBuilder buildIndexRequest(
      EntityContentProducer ecp, String resourceName, boolean includeContent) throws IOException {
    XContentBuilder xContentBuilder;
    if (ecp == null && includeContent == false) {
      xContentBuilder =
          jsonBuilder()
              .startObject()
              .field(SearchService.FIELD_SITEID, resourceName)
              .field(SearchService.FIELD_LOADSITE, true);
    } else {
      xContentBuilder =
          jsonBuilder()
              .startObject()
              .field(SearchService.FIELD_SITEID, ecp.getSiteId(resourceName))
              .field(SearchService.FIELD_REFERENCE, resourceName);
    }
    if (includeContent) {
      // Add the custom properties
      Map<String, Collection<String>> properties = extractCustomProperties(resourceName, ecp);
      for (Map.Entry<String, Collection<String>> entry : properties.entrySet()) {
        xContentBuilder.field(entry.getKey(), entry.getValue());
      }

      String title = ecp.getTitle(resourceName);
      title = title != null ? title : "";

      xContentBuilder
          .field(SearchService.FIELD_TITLE, title)
          .field(SearchService.FIELD_URL, ecp.getUrl(resourceName))
          .field(SearchService.FIELD_TOOL, ecp.getTool())
          .field(SearchService.FIELD_CONTAINER, ecp.getContainer(resourceName))
          .field(SearchService.FIELD_AUTHOR, ecp.getAuthor(resourceName))
          .field(SearchService.FIELD_TYPE, ecp.getType(resourceName))
          .field(SearchService.FIELD_MIME, ecp.getMimeType(resourceName))
          .field(SearchService.FIELD_DIGESTER, ecp.getDigesterClass(resourceName));
      String content = "";

      // To allow "empty" documents to be searchable by metadata, null ecp may get passed along
      // in that case we will set the content to an empty string and let it get marked as indexed
      if (ecp != null) {
        try {
          content = ecp.getContent(resourceName);
        } catch (Exception e) {
          log.warn("Failed to get content for resource " + resourceName, e);
        }
      }

      // when the content is whitespace, we will mark the document as indexed to keep the metadata
      if (StringUtils.isNotBlank(content)) {
        xContentBuilder
            // cannot rely on ecp for providing something reliable to maintain index state
            // indexed field indicates if the document was indexed
            .field(SearchService.FIELD_INDEXED, true)
            .field(SearchService.FIELD_CONTENTS, content)
            .field(SearchService.FIELD_INDEXEDBY, thisNodeName);
      } else {
        xContentBuilder
            .field(SearchService.FIELD_INDEXED, true)
            .field(SearchService.FIELD_INDEXEDBY, thisNodeName);
      }
    }

    return xContentBuilder.endObject();
  }

  public long getLastLoad() {
    return lastLoad;
  }

  protected void loadSiteIndex(List<String> siteIds) {
    BulkRequestBuilder bulkRequest = client.prepareBulk();
    for (String siteId : siteIds) {
      try {
        bulkRequest.add(
            client
                .prepareIndex(indexName, ElasticSearchService.SAKAI_DOC_TYPE, null)
                .setSource(buildIndexRequest(null, siteId, false))
                .setTimeout(writeTimeout));
      } catch (Exception e) {
        log.error("Unable to add site loader '" + siteId + " to bulk request");
        log.error(e.getMessage(), e);
      }

      if (bulkRequest.numberOfActions() >= bulkRequestSize) {
        executeBulkRequest(bulkRequest);
        bulkRequest = client.prepareBulk();
      }
    }

    if (bulkRequest.numberOfActions() > 0) {
      executeBulkRequest(bulkRequest);
      bulkRequest = client.prepareBulk();
    }
  }

  protected void rebuildSiteIndex(String siteId) {
    rebuildSiteIndex(siteId, false);
  }

  protected void rebuildSiteIndex(String siteId, boolean incremental) {

    log.info("Rebuilding the index for '" + siteId + "'" + (incremental ? " : incremental" : ""));

    int numberOfDocs = 0;

    try {

      enableAzgSecurityAdvisor();

      if (!incremental) {
        boolean couldDeleteAll = deleteAllDocumentForSite(siteId);
        if (!couldDeleteAll) {
          log.error(
              "Unable to delete all documents for site " + siteId + " so rebuild operation failed");
          return;
        }
      }

      long start = System.currentTimeMillis();

      BulkRequestBuilder bulkRequest = client.prepareBulk();

      for (final EntityContentProducer ecp : getProducers()) {

        if (ecp == null) continue; // null ecp, no need to continue here.
        if (ecp.getSiteContentIterator(siteId) == null) continue; // or iterator back from ECP
        for (Iterator<String> i = ecp.getSiteContentIterator(siteId); i.hasNext(); ) {

          String reference = i.next();
          String docId = ecp.getId(reference);

          if (!ecp.isForIndex(reference)) {
            log.debug("isForIndex false for doc " + docId + " so skipping");
            continue;
          }

          if (incremental) {
            Boolean alreadyExists =
                client
                    .prepareGet(indexName, ElasticSearchService.SAKAI_DOC_TYPE, docId)
                    .setStoredFields(new String[0])
                    .get()
                    .isExists();

            if (alreadyExists) {
              // skip previously indexed documents
              log.debug("Skipping existing doc with id '" + docId + "'");
              continue;
            }
          }

          try {
            log.debug("Adding document with id '" + docId + "' to bulk request");
            bulkRequest.add(prepareIndex(reference, ecp, false));
            numberOfDocs++;
          } catch (Exception e) {
            log.error(
                "Unable to add document id '"
                    + docId
                    + "' with reference '"
                    + reference
                    + "' for site "
                    + siteId
                    + " to bulk request");
            log.error(e.getMessage(), e);
          }

          if (bulkRequest.numberOfActions() >= bulkRequestSize) {
            executeBulkRequest(bulkRequest);
            bulkRequest = client.prepareBulk();
          }
        }

        // execute any remaining bulks requests not executed yet
        if (bulkRequest.numberOfActions() > 0) {
          executeBulkRequest(bulkRequest);
          bulkRequest = client.prepareBulk();
        }
      }

      log.info(
          "Queued "
              + numberOfDocs
              + " docs for indexing from site: "
              + siteId
              + " in "
              + (System.currentTimeMillis() - start)
              + " ms");

    } catch (Exception e) {
      log.error(
          "An exception occurred while rebuilding the index for site: "
              + siteId
              + " after "
              + numberOfDocs
              + " were queued",
          e);
    } finally {
      disableAzgSecurityAdvisor();
    }
  }

  protected class RebuildIndexTask extends TimerTask {

    public RebuildIndexTask() {}

    /** Rebuild the index from the entities own stored state {@inheritDoc} */
    public void run() {
      // let's not hog the whole CPU just in case you have lots of sites with lots of data this
      // could take a bit
      Thread.currentThread().setPriority(Thread.NORM_PRIORITY - 1);
      rebuildIndexForAllIndexableSites();
      startContentTimer(true);
    }
  }

  protected class RebuildIndexIncrementalTask extends TimerTask {

    public RebuildIndexIncrementalTask() {}

    /** Rebuild the index from the entities own stored state incrementally {@inheritDoc} */
    public void run() {
      // let's not hog the whole CPU just in case you have lots of sites with lots of data this
      // could take a bit
      Thread.currentThread().setPriority(Thread.NORM_PRIORITY - 1);
      rebuildIndexIncrementalForAllIndexableSites();
      startContentTimer(true);
    }
  }

  @SuppressWarnings("rawtypes")
  protected class RetryIndexerTask extends TimerTask {

    public RetryIndexerTask() {}

    public void run() {
      List<DocWriteRequest> requests;
      synchronized (failedRequests) {
        requests = new ArrayList<DocWriteRequest>(failedRequests);
        failedRequests.clear();
      }
      log.debug("Processing previously failed elasticsearch operations queue");
      if (requests.size() > 0) {
        log.warn("Retrying " + requests.size() + " previously failed elasticsearch operations");
        stopContentTimer();
        BulkRequestBuilder bulkRequest = client.prepareBulk();
        while (requests.size() > 0) {
          List<DocWriteRequest> subRequests =
              requests.subList(0, Math.min(bulkRequestSize, requests.size()));
          for (DocWriteRequest subRequest : subRequests) {
            switch (subRequest.opType()) {
              case CREATE:
              case INDEX:
                bulkRequest.add((IndexRequest) subRequest);
                break;
              case UPDATE:
                bulkRequest.add((UpdateRequest) subRequest);
                break;
              case DELETE:
                bulkRequest.add((DeleteRequest) subRequest);
            }
          }
          executeBulkRequest(bulkRequest, false);
          subRequests.clear();
          bulkRequest = client.prepareBulk();
        }
        startContentTimer();
      }
    }
  }

  protected void rebuildIndexForAllIndexableSites() {
    // rebuild index
    log.info("START INDEX LOAD");
    isLoadingIndex = true;
    loadSiteIndex(
        siteService.getSiteIds(
            SiteService.SelectionType.ANY, null, null, null, SiteService.SortType.NONE, null));
    isLoadingIndex = false;
    log.info("FINISH INDEX LOAD");
  }

  protected void rebuildIndexIncrementalForAllIndexableSites() {
    // rebuild index
    log.info("START INDEX LOAD");
    isLoadingIndex = true;
    for (String s :
        siteService.getSiteIds(
            SiteService.SelectionType.ANY, null, null, null, SiteService.SortType.NONE, null)) {
      if (isSiteIndexable(s)) {
        rebuildSiteIndex(s, true);
      }
    }
    isLoadingIndex = false;
    log.info("FINISH INDEX LOAD");
  }

  protected class RebuildSiteTask extends TimerTask {
    private final String siteId;

    public RebuildSiteTask(String siteId) {
      this.siteId = siteId;
    }

    /**
     * Rebuild the index from the entities own stored state {@inheritDoc}, for just the supplied
     * siteId
     */
    public void run() {
      stopContentTimer();
      try {
        // let's not hog the whole CPU just in case you have lots of sites with lots of data this
        // could take a bit
        Thread.currentThread().setPriority(Thread.NORM_PRIORITY - 1);
        rebuildSiteIndex(siteId);
      } catch (Exception e) {
        log.error(
            "problem queuing content indexing for site: " + siteId + " error: " + e.getMessage());
      } finally {
        startContentTimer();
      }
    }
  }

  /**
   * This is the task that searches for any docs in the search index that do not have content yet,
   * digests the content and loads it into the index. Any docs with empty content will be removed
   * from the index. This timer task is run by the timer thread based on the period set above
   */
  protected class BulkContentIndexerTask extends TimerTask {

    public void run() {
      try {
        log.debug("running content indexing task");
        enableAzgSecurityAdvisor();
        processContentQueue();
      } catch (Exception e) {
        log.error("content indexing failure: " + e.getMessage(), e);
      } finally {
        disableAzgSecurityAdvisor();
      }
    }
  }

  /**
   * Searches for any docs in the search index that have not been indexed yet, digests the content
   * and loads it into the index. Any docs with empty content will be removed from the index.
   */
  public void processContentQueue() {
    startTime = System.currentTimeMillis();

    int nodeCount = 0;
    int thisNodeId = -1;

    thisNodeName = System.getProperty("sakai.serverId");
    ClusterService clusterService = (ClusterService) ComponentManager.get(ClusterService.class);
    TreeMap<String, ClusterNode> nodes = new TreeMap<String, ClusterNode>();
    nodes.putAll(clusterService.getServerStatus());
    String slot =
        thisNodeName.substring(thisNodeName.lastIndexOf("-") + 1, thisNodeName.indexOf("."));

    for (ClusterNode node : nodes.values()) {
      if (node.getServerId().equals(thisNodeName)) thisNodeId = nodeCount;
      if (node.getServerId().contains("-" + slot + ".")) nodeCount++;
    }

    // If there are a lot of docs queued up this could take awhile we don't want
    // to eat up all the CPU cycles.
    Thread.currentThread().setPriority(Thread.NORM_PRIORITY - 1);

    if (getPendingDocuments() == 0) {
      log.debug("no pending docs.");
      return;
    }

    int myDocs = 0;

    BulkRequestBuilder bulkRequest = client.prepareBulk();
    SearchHit[] hits = null;

    try {
      FunctionScoreQueryBuilder funcQuery =
          functionScoreQuery(
              boolQuery().mustNot(termQuery(SearchService.FIELD_INDEXED, true)),
              ScoreFunctionBuilders.randomFunction(querySeed));
      SearchResponse response =
          client
              .prepareSearch(indexName)
              .setSource(
                  new SearchSourceBuilder()
                      .size(contentIndexBatchSize * nodeCount)
                      .query(funcQuery))
              .addStoredField(SearchService.FIELD_REFERENCE)
              .addStoredField(SearchService.FIELD_SITEID)
              .addStoredField(SearchService.FIELD_LOADSITE)
              .execute()
              .actionGet();

      querySeed = new Date().getTime();

      log.debug(getPendingDocuments() + " pending docs.");
      hits = response.getHits().getHits();

      for (SearchHit hit : hits) {

        String docId = hit.getId();
        String reference = getFieldFromSearchHit(SearchService.FIELD_REFERENCE, hit);
        String siteId = getFieldFromSearchHit(SearchService.FIELD_SITEID, hit);
        boolean loadSite = isFieldFromSearchHit(SearchService.FIELD_LOADSITE, hit);

        // Hash out the siteid to determine if this work is for this node
        if (Math.abs(siteId.hashCode()) % nodeCount != thisNodeId) {
          continue;
        }

        // This could be a site that needs to be be indexed
        if (loadSite) {
          rebuildSiteIndex(siteId);
          continue;
        }

        // Now lets check that we are not already waiting on this document in
        // another operation.
        if (currentPending.containsKey(docId)) {
          // This is a pending document, not going to add it agian
          continue;
        } else {
          // Not already pending, so we will put it on the list, with a fresh failure count
          currentPending.put(docId, 0);
        }

        myDocs++;
        EntityContentProducer ecp = getContentProducerForReference(reference);

        if (ecp == null) {
          log.error("NULL content producer for reference: " + reference);
          deleteDocument(docId, siteId);
          continue;
        }

        try {
          // Just going to update the indexed metadata with the content
          bulkRequest.add(prepareUpdate(docId, reference, ecp, true));
        } catch (Exception e) {
          log.error(e.getMessage(), e);
        }

        if (bulkRequest.numberOfActions() >= bulkRequestSize) {
          executeBulkRequest(bulkRequest);
          bulkRequest = client.prepareBulk();
        }
      }

      // execute any remaining bulks requests not executed yet
      if (bulkRequest.numberOfActions() > 0) {
        executeBulkRequest(bulkRequest);
        bulkRequest = client.prepareBulk();
      }

    } catch (Exception e) {
      log.error("problem getting pending docs: " + e.getMessage());
    }

    lastLoad = System.currentTimeMillis();

    if (hits != null && hits.length > 0) {
      log.info("Finished indexing " + myDocs + " docs in " + ((lastLoad - startTime)) + " ms");
    }
  }

  private void deleteDocumentsByReference(String ref, String siteId) {
    DeleteByQueryAction.INSTANCE
        .newRequestBuilder(client)
        .filter(
            boolQuery()
                .must(termQuery("_type", ElasticSearchService.SAKAI_DOC_TYPE))
                .must(termQuery(SearchService.FIELD_REFERENCE, ref))
                .must(termQuery(SearchService.FIELD_SITEID, siteId)))
        .source(indexName)
        .get();
  }

  public void deleteDocument(final String id, String siteId) {
    final DeleteRequestBuilder requestBuilder = prepareDelete(id, siteId);
    final ListenableActionFuture<DeleteResponse> op = requestBuilder.execute();
    ActionListener<DeleteResponse> listener =
        new ActionListener<DeleteResponse>() {
          public void onResponse(DeleteResponse response) {
            pendingOps.remove(op);
            if (response.status() != RestStatus.NOT_FOUND) {
              log.debug("Document with id '" + id + "' deleted successfully");
            } else {
              log.error(
                  "Could not delete document with id '"
                      + id
                      + "' and siteid '"
                      + siteId
                      + "' because it was not found");
            }
          }

          public void onFailure(Exception t) {
            pendingOps.remove(op);
            log.error(
                "Document with id '" + id + "' failed to delete with error " + t.getMessage(), t);
            failedRequests.add(requestBuilder.request());
          }
        };

    op.addListener(listener);
    pendingOps.add(op);
  }

  protected void executeBulkRequest(final BulkRequestBuilder bulkRequest) {
    executeBulkRequest(bulkRequest, true);
  }

  @SuppressWarnings("rawtypes")
  protected void executeBulkRequest(
      final BulkRequestBuilder bulkRequest, final Boolean retryFailed) {
    if (bulkRequest.numberOfActions() < 1) return;
    final ListenableActionFuture<BulkResponse> op = bulkRequest.setTimeout(writeTimeout).execute();
    ActionListener<BulkResponse> listener =
        new ActionListener<BulkResponse>() {
          public void onResponse(BulkResponse bulkResponse) {
            pendingOps.remove(op);
            log.info(
                "Bulk request of batch size: "
                    + bulkRequest.numberOfActions()
                    + " took "
                    + bulkResponse.getTookInMillis()
                    + " ms");

            synchronized (pendingUpdates) {
              pendingUpdates.clear();
            }

            for (BulkItemResponse response : bulkResponse.getItems()) {
              final String docId =
                  response.getResponse() != null ? response.getResponse().getId() : null;
              // Remove from the currentPending list regardless of outcome
              if (docId != null) currentPending.remove(docId);
              if (response.isFailed()) {
                if (retryFailed) {
                  failedRequests.add(bulkRequest.request().requests().get(response.getItemId()));
                  log.warn(
                      "Retrying failed action: "
                          + response.getOpType().name()
                          + ": "
                          + bulkRequest.request().requests().get(response.getItemId()).toString()
                          + " Reason: "
                          + response.getFailureMessage());
                } else {
                  // If this is rejected because of a full queue, we will just retry it until the
                  // queue can take it.
                  if (response.getFailure().getCause() instanceof EsRejectedExecutionException) {
                    failedRequests.add(bulkRequest.request().requests().get(response.getItemId()));
                    log.warn(
                        "RemoteTransportException encountered, This is likely temporary, Retrying");
                  } else {
                    log.error(
                        "Problem encountered with ("
                            + response.getOpType().name()
                            + ") operation for document "
                            + response.getId()
                            + " MESSAGE: "
                            + response.getFailureMessage());
                  }
                }
              } else if (response.getOpType() == OpType.DELETE
                  && ((DeleteResponse) response.getResponse()).status() == RestStatus.NOT_FOUND) {
                log.warn("Could not find a doc with id " + response.getId() + " to delete.");
              } else {
                log.debug(
                    "Completed ("
                        + response.getOpType().name()
                        + ") operation for: "
                        + response.getId());
              }
            }
          }

          public void onFailure(Exception t) {
            pendingOps.remove(op);
            for (DocWriteRequest action : bulkRequest.request().requests()) {
              String docId = action.id();
              Integer fails = 0;
              // Only INDEX operations may have a null id, so bump the fail counter to kill this
              // operation here
              if (action.opType() != OpType.INDEX) {
                fails = docId != null ? currentPending.get(docId) : 4;
              }
              if (fails < 3) {
                if (docId != null) currentPending.put(docId, fails + 1);
                failedRequests.add(action);
                final String msg = docId != null ? docId : ((IndexRequest) action).getDescription();
                log.error(
                    "Failed Action: "
                        + action.type()
                        + ":"
                        + action.opType().name()
                        + " for "
                        + msg);
              } else {
                if (docId != null) currentPending.remove(docId);
                final String msg =
                    docId != null
                        ? docId + " failed too many times, not retrying"
                        : action.opType().name()
                            + " a null document on a non INDEX/CREATE operation, not retrying";
                log.error("Failed Action: " + action.type() + " for " + msg);
              }
            }
            log.error(
                "Bulk request of batch size: "
                    + bulkRequest.numberOfActions()
                    + " failed with error "
                    + org.apache.commons.lang.exception.ExceptionUtils.getStackTrace(t));
          }
        };
    op.addListener(listener);
    pendingOps.add(op);
  }

  /**
   * Extract properties from the {@link EntityContentProducer}
   *
   * <p>The {@link EntityContentProducer#getCustomProperties(String)} method returns a map of
   * different kind of elements. To avoid casting and calls to {@code instanceof},
   * extractCustomProperties does all the work and returns a formated map containing only {@link
   * java.lang.Stringtion<String>}.
   *
   * @param resourceName affected resource
   * @param contentProducer producer providing properties for the given resource
   * @return a formated map of {@link java.lang.Stringtion<String>}
   */
  @SuppressWarnings("unchecked")
  private Map<String, Collection<String>> extractCustomProperties(
      String resourceName, EntityContentProducer contentProducer) {
    Map<String, ?> m = contentProducer.getCustomProperties(resourceName);

    if (m == null) return Collections.emptyMap();

    Map<String, Collection<String>> properties = new HashMap<String, Collection<String>>(m.size());
    for (Map.Entry<String, ?> propertyEntry : m.entrySet()) {
      String propertyName = propertyEntry.getKey();
      Object propertyValue = propertyEntry.getValue();
      Collection<String> values;

      // Check for basic data type that could be provided by the EntityContentProducer
      // If the data type can't be defined, nothing is stored. The toString method could be called,
      // but some values
      // could be not meant to be indexed.
      if (propertyValue instanceof String) values = Collections.singleton((String) propertyValue);
      else if (propertyValue instanceof String[]) values = Arrays.asList((String[]) propertyValue);
      else if (propertyValue instanceof Collection) values = (Collection<String>) propertyValue;
      else {
        if (propertyValue != null)
          log.warn(
              "Couldn't find what the value for '"
                  + propertyName
                  + "' was. It has been ignored. "
                  + propertyName.getClass());
        values = Collections.emptyList();
      }

      // If this property was already present there (this shouldn't happen, but if it does
      // everything must be stored
      if (properties.containsKey(propertyName)) {
        log.warn(
            "Two properties had a really similar name and were merged. This shouldn't happen! "
                + propertyName);
        log.debug("Merged values '" + properties.get(propertyName) + "' with '" + values);
        values = new ArrayList<String>(values);
        values.addAll(properties.get(propertyName));
      }

      properties.put(propertyName, values);
    }

    return properties;
  }

  /** refresh the index from the current stored state {@inheritDoc} */
  public void refreshIndex() {
    RefreshResponse response =
        client.admin().indices().refresh(new RefreshRequest(indexName)).actionGet();
    log.debug("Refresh failed shards: " + response.getFailedShards());
  }

  public void destroy() {}

  @Override
  public int getPendingDocuments() {
    if (isLoadingIndex) return 0;
    int nodeCount = 0;
    int thisNodeId = -1;

    thisNodeName = System.getProperty("sakai.serverId");
    ClusterService clusterService = (ClusterService) ComponentManager.get(ClusterService.class);
    TreeMap<String, ClusterNode> nodes = new TreeMap<String, ClusterNode>();
    nodes.putAll(clusterService.getServerStatus());
    String slot =
        thisNodeName.substring(thisNodeName.lastIndexOf("-") + 1, thisNodeName.indexOf("."));

    for (ClusterNode node : nodes.values()) {
      if (node.getServerId().equals(thisNodeName)) thisNodeId = nodeCount;
      if (node.getServerId().contains("-" + slot + ".")) nodeCount++;
    }

    try {
      FunctionScoreQueryBuilder funcQuery =
          functionScoreQuery(
              boolQuery().mustNot(termQuery(SearchService.FIELD_INDEXED, true)),
              ScoreFunctionBuilders.randomFunction(querySeed));
      SearchResponse response =
          client
              .prepareSearch(indexName)
              .setSource(
                  new SearchSourceBuilder()
                      .size(contentIndexBatchSize * nodeCount)
                      .query(funcQuery))
              .addStoredField(SearchService.FIELD_SITEID)
              .execute()
              .actionGet();

      SearchHit[] hits = response.getHits().getHits();
      int myDocs = 0;

      for (SearchHit hit : hits) {
        String siteId = getFieldFromSearchHit(SearchService.FIELD_SITEID, hit);
        if (Math.abs(siteId.hashCode()) % nodeCount != thisNodeId) {
          continue;
        }
        myDocs++;
      }
      return myDocs;
    } catch (Exception e) {
      log.error("problem getting pending docs: " + e.getMessage());
    }
    return 0;
  }

  /** creates a new index if one does not exist */
  public void assureIndex() {
    try {
      IndicesExistsResponse response =
          client.admin().indices().exists(new IndicesExistsRequest(indexName)).actionGet();
      if (!response.isExists()) {
        createIndex();
      }
    } catch (Exception ex) {
      log.error("Could not check index: " + ex.getMessage());
    }
  }

  /** creates a new index, does not check if the exist exists */
  public void createIndex() {
    try {
      CreateIndexResponse createResponse =
          client
              .admin()
              .indices()
              .create(
                  new CreateIndexRequest(indexName)
                      .settings(settings)
                      .mapping(ElasticSearchService.SAKAI_DOC_TYPE, mapping, XContentType.JSON))
              .actionGet();
      if (!createResponse.isAcknowledged()) {
        log.error("Index wasn't created, can't rebuild");
      }
    } catch (Exception ex) {
      log.warn("Could not create index: " + ex.getMessage());
    }
  }

  /** removes any existing index and creates a new one */
  public void recreateIndex() {
    IndicesExistsResponse response =
        client.admin().indices().exists(new IndicesExistsRequest(indexName)).actionGet();
    if (response.isExists()) {
      client.admin().indices().delete(new DeleteIndexRequest(indexName)).actionGet();
    }

    // create index
    createIndex();
  }

  /**
   * Removes any existing index, creates a new index, and rebuilds the index from the entities own
   * stored state {@inheritDoc}
   */
  public void rebuildIndex() {
    log.info("START INDEX RECREATE");

    // reset the indexer
    pendingOps.clear();
    failedRequests.clear();
    currentPending.clear();

    recreateIndex();
    log.info("FINISH INDEX RECREATE");

    stopContentTimer();
    rebuildTimer.schedule(new RebuildIndexTask(), 0);
  }

  /** Rebuilds the index from the entities own stored state incrementally {@inheritDoc} */
  public void rebuildIndexIncremental() {
    stopContentTimer();
    rebuildTimer.schedule(new RebuildIndexIncrementalTask(), 0);
  }

  /** causes elasticsearch write any in memory index changes to storage */
  protected void flushIndex() {
    // flush
    client.admin().indices().flush(new FlushRequest(indexName)).actionGet();
  }

  /**
   * Check if a site is considered as indexable based on the current server configuration.
   *
   * <p>Not indexable sites are:
   *
   * <ul>
   *   <li>Special sites
   *   <li>Sites without the search tool (if the option is enabled)
   *   <li>User sites (if the option is enabled)
   *   <li>Any sites included in the ignoreSitesList (~admin and !admin are the default ignored
   *       sites)
   * </ul>
   *
   * @param site site which may be indexable
   * @return true if the site can be index, false otherwise
   */
  private boolean isSiteIndexable(String siteId) {
    log.debug("Check if '" + siteId + "' is indexable.");
    try {
      return !(siteService.isSpecialSite(siteId)
          || (isOnlyIndexSearchToolSites()
              && siteService.getSite(siteId).getToolForCommonId(SEARCH_TOOL_ID) == null)
          || (isExcludeUserSites() && siteService.isUserSite(siteId))
          || (ignoredSitesList.contains(siteId)));
    } catch (Exception e) {
      log.warn(
          "Could not check for indexability for site:"
              + siteId
              + " With exception:"
              + e.getMessage());
      return false;
    }
  }

  @Override
  public boolean isBuildQueueEmpty() {
    return getPendingDocuments() == 0;
  }

  /**
   * Generates a SearchableEntityProducer
   *
   * @param ref
   * @return
   * @throws PermissionException
   * @throws IdUnusedException
   * @throws TypeException
   */
  public EntityContentProducer newEntityContentProducer(String ref) {
    log.debug(" new entitycontent producer");
    for (Iterator<EntityContentProducer> i = producers.iterator(); i.hasNext(); ) {
      EntityContentProducer ecp = i.next();
      if (ecp.matches(ref)) {
        return ecp;
      }
    }
    return null;
  }

  @Override
  public List<SearchBuilderItem> getSiteMasterSearchItems() {
    return Collections.emptyList();
  }

  @Override
  public List<SearchBuilderItem> getGlobalMasterSearchItems() {
    return Collections.emptyList();
  }

  /**
   * get hold of an entity content producer using the event
   *
   * @param event
   * @return
   */
  public EntityContentProducer newEntityContentProducer(Event event) {
    log.debug(" new entitycontent producer");
    for (Iterator<EntityContentProducer> i = producers.iterator(); i.hasNext(); ) {
      EntityContentProducer ecp = i.next();
      if (ecp.matches(event)) {
        log.debug(" Matched Entity Content Producer for event " + event + " with " + ecp);
        return ecp;
      } else {
        log.debug("Skipped ECP " + ecp);
      }
    }
    log.debug("Failed to match any Entity Content Producer for event " + event);
    return null;
  }

  protected EntityContentProducer getContentProducerForReference(String ref) {
    for (EntityContentProducer ecp : producers) {
      if (ecp.matches(ref)) {
        return ecp;
      }
    }
    return null;
  }

  /**
   * get all the producers registered, as a clone to avoid concurrent modification exceptions
   *
   * @return
   */
  public List<EntityContentProducer> getContentProducers() {
    return new ArrayList<EntityContentProducer>(producers);
  }

  /**
   * Rebuild the index from the entities own stored state {@inheritDoc}, for just the supplied
   * siteId
   */
  public void rebuildIndex(String siteId) {
    rebuildTimer.schedule(new RebuildSiteTask(siteId), 0);
  }

  protected boolean deleteAllDocumentForSite(String siteId) {
    log.debug("removing all documents from search index for siteId: " + siteId);
    BulkByScrollResponse response =
        DeleteByQueryAction.INSTANCE
            .newRequestBuilder(client)
            .filter(
                boolQuery()
                    .must(termQuery("_type", ElasticSearchService.SAKAI_DOC_TYPE))
                    .must(termQuery(SearchService.FIELD_SITEID, siteId)))
            .source(indexName)
            .get();

    if (response == null) return false;

    return true;
  }

  protected DeleteRequestBuilder prepareDelete(String id, String siteId) {
    return client
        .prepareDelete(indexName, ElasticSearchService.SAKAI_DOC_TYPE, id)
        .setTimeout(writeTimeout);
  }

  /**
   * Refresh the index for the supplied site. This simply refreshes the docs that ES already knows
   * about. It does not create any new docs. If you want to reload all site content you need to do a
   * {@see rebuildIndex()}
   */
  public void refreshIndex(String siteId) {
    log.info("Refreshing the index for '" + siteId + "'");
    // Get the currently indexed resources for this site

    try {
      Site site = siteService.getSite(siteId);
      log.debug("site with siteid=" + site.getId() + " exists");
    } catch (IdUnusedException e) {
      log.error("site with siteId=" + siteId + " does not exist can't refresh its index");
      return;
    }

    if (!isSiteIndexable(siteId)) {
      log.debug("ignoring request to refreshIndex for site:" + siteId + " as its not indexable");
      return;
    }

    Collection<String> resourceNames = getResourceNames(siteId);
    log.debug(resourceNames.size() + " elements will be refreshed");
    for (String resourceName : resourceNames) {
      EntityContentProducer entityContentProducer = getContentProducerForReference(resourceName);

      // If there is no matching entity content producer or no associated site, skip the resource
      // it is either not available anymore, or the corresponding entityContentProducer doesn't
      // exist anymore
      if (entityContentProducer == null || entityContentProducer.getSiteId(resourceName) == null) {
        log.warn(
            "Couldn't either find an entityContentProducer or the resource itself for '"
                + resourceName
                + "'");
        continue;
      }

      indexAdd(resourceName, entityContentProducer);
    }
  }

  /**
   * Get all indexed resources for a site
   *
   * @param siteId Site containing indexed resources
   * @return a collection of resource references or an empty collection if no resource was found
   */
  protected Collection<String> getResourceNames(String siteId) {
    log.debug("Obtaining indexed elements for site: '" + siteId + "'");

    SearchResponse response =
        client
            .prepareSearch(indexName)
            .setSearchType(SearchType.QUERY_THEN_FETCH)
            .setQuery(termQuery(SearchService.FIELD_SITEID, siteId))
            .setTypes(ElasticSearchService.SAKAI_DOC_TYPE)
            .setSize(Integer.MAX_VALUE)
            .addStoredField(SearchService.FIELD_REFERENCE)
            .get();

    Collection<String> resourceNames = new ArrayList<String>();
    for (SearchHit hit : response.getHits().getHits()) {
      resourceNames.add(getFieldFromSearchHit(SearchService.FIELD_REFERENCE, hit));
    }
    return resourceNames;
  }

  /**
   * loads the field from the SearchHit. Loads from field not from source since we aren't storing
   * the source.
   *
   * @param field
   * @param hit
   * @return
   */
  public static String getFieldFromSearchHit(String field, SearchHit hit) {
    if (hit != null && hit.getFields() != null && hit.getFields().get(field) != null) {
      return hit.getFields().get(field).getValue();
    }
    return null;
  }

  /**
   * checks a boolean field from the SearchHit. Loads from field not from source since we aren't
   * storing the source.
   *
   * @param field
   * @param hit
   * @return
   */
  public static boolean isFieldFromSearchHit(String field, SearchHit hit) {
    if (hit != null && hit.getFields() != null && hit.getFields().get(field) != null) {
      return hit.getFields().get(field).getValue();
    }
    return false;
  }

  @Override
  public List<SearchBuilderItem> getAllSearchItems() {
    return null;
  }

  public static enum IndexAction {
    /** Action Unknown, usually because the record has just been created */
    UNKNOWN(SearchBuilderItem.ACTION_UNKNOWN),

    /**
     * Action ADD the record to the search engine, if the doc ID is set, then remove first, if not
     * set, check its not there.
     */
    ADD(SearchBuilderItem.ACTION_ADD),

    /** Action DELETE the record from the search engine, once complete delete the record */
    DELETE(SearchBuilderItem.ACTION_DELETE),

    /**
     * The action REBUILD causes the indexer thread to rebuild the index from scratch, re-fetching
     * all entities This should only ever appear on the master record
     */
    REBUILD(SearchBuilderItem.ACTION_REBUILD),

    /**
     * The action REFRESH causes the indexer thread to refresh the search index from the current set
     * of entities. If a Rebuild is in progress, the refresh will not override the rebuild
     */
    REFRESH(SearchBuilderItem.ACTION_REFRESH);

    private final int itemAction;

    private IndexAction(int itemAction) {
      this.itemAction = itemAction;
    }

    /**
     * Generate an IndexAction based on an action ID provided by the Search API
     *
     * @param itemActionId action ID used by the Search API
     * @return IndexAction matching the given ID, null if nothing has been found
     */
    public static IndexAction getAction(int itemActionId) {
      for (IndexAction indexAction : values()) {
        if (indexAction.getItemAction() == itemActionId) return indexAction;
      }

      return null;
    }

    public int getItemAction() {
      return itemAction;
    }
  }

  /** @return the onlyIndexSearchToolSites */
  public boolean isOnlyIndexSearchToolSites() {
    return onlyIndexSearchToolSites;
  }

  /** @param onlyIndexSearchToolSites the onlyIndexSearchToolSites to set */
  public void setOnlyIndexSearchToolSites(boolean onlyIndexSearchToolSites) {
    this.onlyIndexSearchToolSites = onlyIndexSearchToolSites;
  }

  public void setExcludeUserSites(boolean excludeUserSites) {
    this.excludeUserSites = excludeUserSites;
  }

  public boolean isExcludeUserSites() {
    // TODO Auto-generated method stub
    return excludeUserSites;
  }

  public void setClient(Client client) {
    this.client = client;
  }

  public void setIndexName(String indexName) {
    this.indexName = indexName;
  }

  public void setSiteService(SiteService siteService) {
    this.siteService = siteService;
  }

  public void setDelay(int delay) {
    this.delay = delay;
  }

  public void setPeriod(int period) {
    this.period = period;
  }

  public void setSecurityService(SecurityService securityService) {
    this.securityService = securityService;
  }

  public Date getStartTime() {
    return new Date(startTime);
  }

  public String getMapping() {
    return mapping;
  }

  public void setMapping(String mapping) {
    this.mapping = mapping;
  }

  public void setContentIndexBatchSize(int contentIndexBatchSize) {
    this.contentIndexBatchSize = contentIndexBatchSize;
  }

  public List<EntityContentProducer> getProducers() {
    return producers;
  }

  public void setServerConfigurationService(ServerConfigurationService serverConfigurationService) {
    this.serverConfigurationService = serverConfigurationService;
  }

  public void setBulkRequestSize(int bulkRequestSize) {
    this.bulkRequestSize = bulkRequestSize;
  }

  public void setIgnoredSites(String ignoredSites) {
    this.ignoredSites = ignoredSites;
  }

  public void setIgnoredSitesList(List<String> ignoredSitesList) {
    this.ignoredSitesList = ignoredSitesList;
  }

  public void setIndexSettings(String indexSettings) {
    this.indexSettings = indexSettings;
  }
}
