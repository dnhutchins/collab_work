package org.sakaiproject.search.elasticsearch;

import static org.elasticsearch.index.query.QueryBuilders.boolQuery;
import static org.elasticsearch.index.query.QueryBuilders.termQuery;

import io.netty.util.ThreadDeathWatcher;
import io.netty.util.concurrent.GlobalEventExecutor;
import java.io.IOException;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.elasticsearch.action.admin.indices.analyze.AnalyzeRequestBuilder;
import org.elasticsearch.action.admin.indices.analyze.AnalyzeResponse;
import org.elasticsearch.action.admin.indices.analyze.AnalyzeResponse.AnalyzeToken;
import org.elasticsearch.action.search.SearchRequestBuilder;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.ClusterAdminClient;
import org.elasticsearch.client.transport.TransportClient;
import org.elasticsearch.common.SuppressForbidden;
import org.elasticsearch.common.network.NetworkModule;
import org.elasticsearch.common.settings.Settings;
import org.elasticsearch.common.transport.InetSocketTransportAddress;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.reindex.ReindexPlugin;
import org.elasticsearch.join.ParentJoinPlugin;
import org.elasticsearch.node.Node;
import org.elasticsearch.percolator.PercolatorPlugin;
import org.elasticsearch.plugins.Plugin;
import org.elasticsearch.script.mustache.MustachePlugin;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.transport.Netty4Plugin;
import org.elasticsearch.transport.client.PreBuiltTransportClient;
import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.event.api.EventTrackingService;
import org.sakaiproject.event.api.NotificationEdit;
import org.sakaiproject.event.api.NotificationService;
import org.sakaiproject.search.api.EntityContentProducer;
import org.sakaiproject.search.api.InvalidSearchQueryException;
import org.sakaiproject.search.api.SearchAggregatedList;
import org.sakaiproject.search.api.SearchClusterStatus;
import org.sakaiproject.search.api.SearchList;
import org.sakaiproject.search.api.SearchService;
import org.sakaiproject.search.api.SearchStatus;
import org.sakaiproject.search.api.TermFrequency;
import org.sakaiproject.search.model.SearchBuilderItem;
import org.sakaiproject.site.api.Site;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.tool.api.SessionManager;
import org.sakaiproject.user.api.UserDirectoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.ClassUtils;

/**
 * Drop in replacement for sakai's legacy search service which uses {@link <a
 * href="http://elasticsearch.org">elasticsearch</a>}. This service runs external to Sakai it
 * requires a standalone search server. Like the legacy search service docs are indexed by
 * notification sent via the event service. This handoff simply puts the reference and associated
 * metadata into ES. A timer task runs and looks for docs that do not have content, and then digests
 * the content and stores that in the ES index. This task is necessary to off load this work from
 * any user initiated thread so in the case of large files we aren't holding on to user threads for
 * log periods of time.
 *
 * <p>
 *
 * <p>Any elasticsearch properties are automatically fed to initialization by looking for properties
 * that start with "elasticsearch." For example to enable the REST access set the following in
 * sakai.properties:
 */
public class ElasticSearchService implements SearchService {
  private static final Logger log = LoggerFactory.getLogger(ElasticSearchService.class);

  /* constant config */
  public static final String CONFIG_PROPERTY_PREFIX = "elasticsearch.";
  public static final String SAKAI_DOC_TYPE = "sakai_doc";
  public static final String FACET_NAME = "tag";

  /* ElasticSearch handles */
  private Node node;
  private TransportClient client;

  /* Prefilter script params */
  private String prefilterApi = "";
  private String prefilterPort = "";
  private String prefilterProtocol = "";
  private String prefilterQuery = "";
  private String prefilterField = "";
  private String serverId = "";
  private ElasticSearchQueryFactory elasticSearchQueryFactory;

  /* injected dependencies */
  private NotificationEdit notification;
  private List<String> triggerFunctions;
  private NotificationService notificationService;
  private EventTrackingService eventTrackingService;
  private ServerConfigurationService serverConfigurationService;
  private ElasticSearchIndexBuilder indexBuilder;
  private SiteService siteService;

  /** dependency */
  private UserDirectoryService userDirectoryService;

  /** dependency */
  private SessionManager sessionManager;

  /**
   * set to true to force an index rebuild at startup time, defaults to false. This is probably
   * something you never want to use, other than in development or testing
   */
  private boolean rebuildIndexOnStartup = false;

  private ElasticSearchSettings esSettings;

  /** Register a notification action to listen to events and modify the search index */
  public void init() {
    if (!isEnabled()) {
      log.info("ElasticSearch is not enabled. Set search.enable=true to change that.");
      return;
    }

    prefilterApi =
        serverConfigurationService.getString("search.prefilter.api", "/api/search/checkAccess");
    prefilterPort = serverConfigurationService.getString("search.prefilter.port", "8080");
    prefilterProtocol = serverConfigurationService.getString("search.prefilter.protocol", "http");
    prefilterQuery = serverConfigurationService.getString("search.prefilter.query", "reference");
    prefilterField = serverConfigurationService.getString("search.prefilter.field", "reference");
    serverId = System.getProperty("sakai.serverId");

    elasticSearchQueryFactory =
        new ElasticSearchQueryFactory(
            prefilterProtocol,
            prefilterPort,
            prefilterApi,
            prefilterQuery,
            prefilterField,
            serverId);

    log.info("Initializing ElasticSearch...");

    System.setProperty("es.set.netty.runtime.available.processors", "false");

    esSettings = new ElasticSearchSettings(serverConfigurationService);

    initializeElasticSearch();

    log.debug("Register a notification to trigger indexation on new elements");

    // register a transient notification for resources
    notification = notificationService.addTransientNotification();

    // add all the functions that are registered to trigger search index modification
    notification.setFunction(SearchService.EVENT_TRIGGER_SEARCH);
    for (String function : triggerFunctions) {
      notification.addFunction(function);
    }

    // set the filter to any site related resource
    notification.setResourceFilter("/");

    // set the action
    notification.setAction(new SearchNotificationAction(indexBuilder));
  }

  protected void initializeElasticSearch() {

    buildClient();

    indexBuilder.setIndexName(esSettings.getIndexName());

    // init index and kick off rebuild if necessary
    if (rebuildIndexOnStartup) {
      indexBuilder.rebuildIndex();
    } else {
      indexBuilder.assureIndex();
    }
  }

  public boolean canRead(String reference) {
    EntityContentProducer ecp = indexBuilder.newEntityContentProducer(reference);
    return ecp != null ? ecp.canRead(reference) : false;
  }

  public void buildClient() {
    try {
      String searchEndpoint =
          serverConfigurationService.getString("search.server.hostname", "localhost");
      client = new SakaiTransportClient(esSettings.getSettings());
      client.addTransportAddress(
          new InetSocketTransportAddress(InetAddress.getByName(searchEndpoint), 9300));
      ;
    } catch (java.net.UnknownHostException ex) {
      log.warn("Could not get elasticsearch client: " + ex.getMessage());
    } catch (Exception ex) {
      throw ex;
    }

    // initialized indexBuilder with references it needs
    indexBuilder.setClient(client);
  }

  public SearchResponse search(
      String searchTerms,
      List<String> siteIds,
      int pageRequested,
      int pageSize,
      List<String> references)
      throws InvalidSearchQueryException {
    return search(searchTerms, siteIds, pageRequested, pageSize, null, null, references);
  }

  public SearchResponse search(
      String searchTerms,
      List<String> siteIds,
      int pageRequested,
      int pageSize,
      String filterName,
      String sorterName,
      List<String> references)
      throws InvalidSearchQueryException {
    return search(
        searchTerms,
        siteIds,
        pageRequested,
        pageSize,
        filterName,
        sorterName,
        references,
        false,
        0);
  }

  public SearchResponse searchAggregated(
      String searchTerms,
      List<String> siteIds,
      int pageRequestd,
      int pageSize,
      String filterName,
      String sorterName,
      List<String> references,
      int aggSize)
      throws InvalidSearchQueryException {
    return search(
        searchTerms,
        siteIds,
        pageRequestd,
        pageSize,
        filterName,
        sorterName,
        references,
        true,
        aggSize);
  }

  public SearchResponse search(
      String searchTerms,
      List<String> siteIds,
      int pageRequestd,
      int pageSize,
      String filterName,
      String sorterName,
      List<String> references,
      boolean aggregated,
      int aggCount)
      throws InvalidSearchQueryException {
    if (references == null) {
      references = new ArrayList<>();
    }
    if (siteIds == null) {
      siteIds =
          Arrays.asList(getAllUsersSites(sessionManager.getCurrentSessionUserId(), false, null));
    }

    BoolQueryBuilder outerQuery =
        elasticSearchQueryFactory.getQueryBuilder(
            searchTerms, references, sessionManager.getCurrentSession().getId());

    SearchRequestBuilder searchRequestBuilder =
        ElasticSearchRequestFactory.getRequestBuilder(
            outerQuery,
            esSettings.getIndexName(),
            client,
            siteIds,
            aggregated,
            pageRequestd,
            pageSize,
            aggCount);

    log.debug("search request: " + searchRequestBuilder.toString());

    SearchResponse response = searchRequestBuilder.get();

    log.debug("search request took: " + response.getTook().format());

    eventTrackingService.post(
        eventTrackingService.newEvent(
            EVENT_SEARCH,
            EVENT_SEARCH_REF + searchRequestBuilder.toString(),
            true,
            NotificationService.PREF_IMMEDIATE));

    return response;
  }

  @Override
  public SearchList search(
      String searchTerms, List<String> siteIds, int pageRequested, int pageSize)
      throws InvalidSearchQueryException {
    UUID uuid = UUID.randomUUID();
    String randomUUIDString = uuid.toString();
    long start = System.currentTimeMillis();
    SearchResponse response =
        search(searchTerms, siteIds, pageRequested, pageSize, null, null, new ArrayList<String>());
    long gotRes = System.currentTimeMillis();
    ElasticSearchList resList =
        new ElasticSearchList(
            searchTerms,
            response,
            this,
            indexBuilder,
            userDirectoryService,
            FACET_NAME,
            siteService,
            randomUUIDString);
    long gotList = System.currentTimeMillis();
    log.debug(
        "Direct Search Profile: Query="
            + (gotRes - start)
            + ", SearchList="
            + (gotList - gotRes)
            + " KEY:"
            + randomUUIDString);
    return resList;
  }

  @Override
  public SearchAggregatedList searchAggregated(
      String searchTerms, List<String> siteIds, int pageRequested, int pageSize)
      throws InvalidSearchQueryException {
    return searchAggregated(searchTerms, siteIds, pageRequested, pageSize, 0);
  }

  @Override
  public SearchAggregatedList searchAggregated(
      String searchTerms, List<String> siteIds, int pageRequested, int pageSize, int aggSize)
      throws InvalidSearchQueryException {
    UUID uuid = UUID.randomUUID();
    String randomUUIDString = uuid.toString();
    long start = System.currentTimeMillis();
    SearchResponse response =
        searchAggregated(
            searchTerms,
            siteIds,
            pageRequested,
            pageSize,
            null,
            null,
            new ArrayList<String>(),
            aggSize);
    long gotRes = System.currentTimeMillis();
    SearchAggregatedList sal =
        new ElasticSearchAggregatedList(
            searchTerms,
            response,
            this,
            indexBuilder,
            userDirectoryService,
            siteService,
            FACET_NAME,
            pageRequested,
            pageSize,
            randomUUIDString);
    long gotList = System.currentTimeMillis();
    log.debug(
        "Agg Search Profile: Query="
            + (gotRes - start)
            + ", SearchList="
            + (gotList - gotRes)
            + " Key:"
            + randomUUIDString);
    return sal;
  }

  @Override
  public SearchList search(
      String searchTerms,
      List<String> siteIds,
      int pageRequested,
      int pageSize,
      String filterName,
      String sorterName)
      throws InvalidSearchQueryException {
    return search(searchTerms, siteIds, pageRequested, pageSize);
  }

  @Override
  public void registerFunction(String function) {
    log.info("Register " + function + " as a trigger for the search service");

    if (!isEnabled()) {
      log.debug("ElasticSearch is not enabled. Set search.enable=true to change that.");
      return;
    }

    notification.addFunction(function);
  }

  public void refreshInstance() {
    indexBuilder.refreshIndex();
  }

  public void rebuildInstance() {
    indexBuilder.rebuildIndex();
  }

  public void rebuildInstanceIncremental() {
    indexBuilder.rebuildIndexIncremental();
  }

  public void refreshSite(String currentSiteId) {
    indexBuilder.refreshIndex(currentSiteId);
  }

  public void rebuildSite(String currentSiteId) {
    indexBuilder.rebuildIndex(currentSiteId);
  }

  @Override
  public void reload() {}

  @Override
  public String getStatus() {
    indexBuilder.assureIndex();
    StringBuffer sb = new StringBuffer();
    long pendingDocs = indexBuilder.getPendingDocuments();

    if (pendingDocs != 0) {
      sb.append("active. " + pendingDocs + " pending items in queue. ");
    } else {
      sb.append("idle. ");
    }
    return sb.toString();
  }

  @Override
  public int getNDocs() {
    indexBuilder.assureIndex();
    try {
      SearchResponse response =
          client
              .prepareSearch(esSettings.getIndexName())
              .setSource(
                  new SearchSourceBuilder()
                      .size(0)
                      .fetchSource(false)
                      .query(boolQuery().must(termQuery(SearchService.FIELD_INDEXED, true))))
              .execute()
              .actionGet();
      return (int) response.getHits().getTotalHits();
    } catch (Exception ex) {
      log.error("Could not count indexed docuemnts: " + ex.getMessage());
      return -1;
    }
  }

  @Override
  public int getPendingDocs() {
    return (int) indexBuilder.getPendingDocuments();
  }

  @Override
  public List<SearchBuilderItem> getAllSearchItems() {
    return Collections.emptyList();
  }

  @Override
  public SearchClusterStatus getClusterStatus() {
    ClusterAdminClient clusterAdminClient = client.admin().cluster();
    return new ElasticSearchClusterStatus(clusterAdminClient, esSettings.getIndexName());
  }

  @Override
  public SearchStatus getSearchStatus() {
    ClusterAdminClient clusterAdminClient = client.admin().cluster();
    return new ElasticSearchStatus(clusterAdminClient, getNDocs(), esSettings, indexBuilder);
  }

  @Override
  public boolean removeWorkerLock() {
    return true;
  }

  @Override
  public List<Object[]> getSegmentInfo() {
    return Collections.singletonList(
        new Object[] {"Index Segment Info is not implemented", "", ""});
  }

  @Override
  public void forceReload() {}

  @Override
  public TermFrequency getTerms(int documentId) throws IOException {
    throw new UnsupportedOperationException(
        "ElasticSearch can't does not support this operation at this time.");
  }

  @Override
  public boolean isEnabled() {
    return serverConfigurationService.getBoolean("search.enable", false);
  }

  @Override
  public String getDigestStoragePath() {
    return null;
  }

  /**
   * Get all the sites a user has access to.
   *
   * @return An array of site IDs.
   */
  protected String[] getAllUsersSites(
      String currentUser, boolean restrictAllMySitesToTabs, String currentSiteId) {
    List<Site> sites =
        siteService.getSites(
            org.sakaiproject.site.api.SiteService.SelectionType.ACCESS,
            null,
            null,
            null,
            null,
            null);

    List<Site> sitesPossiblyRestricted;
    sitesPossiblyRestricted = sites;
    List<String> siteIds = convertSitesToStringArray(sitesPossiblyRestricted);
    siteIds.add(siteService.getUserSiteId(currentUser));
    return siteIds.toArray(new String[siteIds.size()]);
  }

  protected List<String> convertSitesToStringArray(List<Site> sites) {
    List<String> siteIds = new ArrayList<String>(sites.size());
    for (Site site : sites) {
      if (site != null && site.getId() != null) {
        siteIds.add(site.getId());
      }
    }
    return siteIds;
  }

  public List<AnalyzeToken> tokenizeContent(String content) {
    AnalyzeRequestBuilder analyzeBuilder = client.admin().indices().prepareAnalyze(content);
    analyzeBuilder.setIndex(esSettings.getIndexName()).setField(SearchService.FIELD_CONTENTS);
    try {
      AnalyzeResponse analyzeResponse = analyzeBuilder.get();
      return analyzeResponse.getTokens();
    } catch (Exception ex) {
      log.error("Could not tokenize content" + ex.getMessage());
      return new ArrayList<>();
    }
  }

  @Override
  public boolean isSearchServer() {
    return true;
  }

  public void destroy() {
    if (node != null) {
      try {
        node.close();
      } catch (Exception ex) {
        log.warn("Failed to close node: " + ex.getMessage());
      }
    }
  }

  @Override
  public Map<String, String> getIndexStatus() {
    Map<String, String> indexStatus = new HashMap<String, String>();
    indexStatus.put("total", String.valueOf(totalDocs()));
    indexStatus.put("digested", String.valueOf(digestedDocs()));
    indexStatus.put("notdigested", String.valueOf(notDigestedDocs()));
    indexStatus.put("pendingsites", String.valueOf(pendingSiteDocs()));
    return indexStatus;
  }

  public int totalDocs() {
    indexBuilder.assureIndex();
    try {
      SearchResponse response =
          client
              .prepareSearch(esSettings.getIndexName())
              .setSource(new SearchSourceBuilder().size(0).fetchSource(false))
              .execute()
              .actionGet();
      return (int) response.getHits().getTotalHits();
    } catch (Exception ex) {
      log.error("Could not get total documents count: " + ex.getMessage());
      return 0;
    }
  }

  public int notDigestedDocs() {
    indexBuilder.assureIndex();
    try {
      SearchResponse response =
          client
              .prepareSearch(esSettings.getIndexName())
              .setSource(
                  new SearchSourceBuilder()
                      .size(0)
                      .fetchSource(false)
                      .query(boolQuery().mustNot(termQuery(SearchService.FIELD_INDEXED, true))))
              .execute()
              .actionGet();
      return (int) response.getHits().getTotalHits();
    } catch (Exception ex) {
      log.error("Could not get undigested document count: " + ex.getMessage());
      return 0;
    }
  }

  public int digestedDocs() {
    indexBuilder.assureIndex();
    try {
      SearchResponse response =
          client
              .prepareSearch(esSettings.getIndexName())
              .setSource(
                  new SearchSourceBuilder()
                      .size(0)
                      .fetchSource(false)
                      .query(boolQuery().must(termQuery(SearchService.FIELD_INDEXED, true))))
              .execute()
              .actionGet();
      return (int) response.getHits().getTotalHits();
    } catch (Exception ex) {
      log.error("Could not get digested document count: " + ex.getMessage());
      return 0;
    }
  }

  public int pendingSiteDocs() {
    indexBuilder.assureIndex();
    try {
      SearchResponse response =
          client
              .prepareSearch(esSettings.getIndexName())
              .setSource(
                  new SearchSourceBuilder()
                      .size(0)
                      .fetchSource(false)
                      .query(boolQuery().must(termQuery(SearchService.FIELD_LOADSITE, true))))
              .execute()
              .actionGet();
      return (int) response.getHits().getTotalHits();
    } catch (Exception ex) {
      log.error("Could not get pending documents count: " + ex.getMessage());
      return 0;
    }
  }

  // ------------------------------------------------------------------------------------------
  // As far as I know, this implementation isn't diagnosable, so this is a dummy implementation
  // ------------------------------------------------------------------------------------------
  @Override
  public void enableDiagnostics() {}

  @Override
  public void disableDiagnostics() {}

  @Override
  public boolean hasDiagnostics() {
    return false;
  }

  public void setTriggerFunctions(List<String> triggerFunctions) {
    this.triggerFunctions = triggerFunctions;
  }

  public void setNotificationService(NotificationService notificationService) {
    this.notificationService = notificationService;
  }

  public void setEventTrackingService(EventTrackingService eventTrackingService) {
    this.eventTrackingService = eventTrackingService;
  }

  public void setIndexBuilder(ElasticSearchIndexBuilder indexBuilder) {
    this.indexBuilder = indexBuilder;
  }

  public void setServerConfigurationService(ServerConfigurationService serverConfigurationService) {
    this.serverConfigurationService = serverConfigurationService;
  }

  public void setRebuildIndexOnStartup(boolean rebuildIndexOnStartup) {
    this.rebuildIndexOnStartup = rebuildIndexOnStartup;
  }

  public void setUserDirectoryService(UserDirectoryService userDirectoryService) {
    this.userDirectoryService = userDirectoryService;
  }

  public void setSessionManager(SessionManager sessionManager) {
    this.sessionManager = sessionManager;
  }

  public void setSiteService(SiteService siteService) {
    this.siteService = siteService;
  }

  /**
   * Pretty exact copy of {@link PreBuiltTransportClient} except that we're inspecting the classpath
   * for Netty dependencies to only include the ones available. {@link PreBuiltTransportClient}
   * expects both Netty 3 and Netty 4 to be present.
   *
   * @author Oliver Gierke
   * @see https://github.com/elastic/elasticsearch/issues/31240
   */
  @SuppressWarnings("unchecked")
  private static class SakaiTransportClient extends TransportClient {

    /**
     * Netty wants to do some unwelcome things like use unsafe and replace a private field, or use a
     * poorly considered buffer recycler. This method disables these things by default, but can be
     * overridden by setting the corresponding system properties.
     */
    private static void initializeNetty() {
      /*
       * We disable three pieces of Netty functionality here: - we disable Netty from being unsafe -
       * we disable Netty from replacing the selector key set - we disable Netty from using the
       * recycler
       *
       * While permissions are needed to read and set these, the permissions needed here are
       * innocuous and thus should simply be granted rather than us handling a security exception
       * here.
       */
      setSystemPropertyIfUnset("io.netty.noUnsafe", Boolean.toString(true));
      setSystemPropertyIfUnset("io.netty.noKeySetOptimization", Boolean.toString(true));
      setSystemPropertyIfUnset("io.netty.recycler.maxCapacityPerThread", Integer.toString(0));
    }

    @SuppressForbidden(reason = "set system properties to configure Netty")
    private static void setSystemPropertyIfUnset(final String key, final String value) {
      final String currentValue = System.getProperty(key);
      if (currentValue == null) {
        System.setProperty(key, value);
      }
    }

    private static final List<String> OPTIONAL_DEPENDENCIES =
        Arrays.asList( //
            "org.elasticsearch.transport.Netty3Plugin", //
            "org.elasticsearch.transport.Netty4Plugin");

    private static final Collection<Class<? extends Plugin>> PRE_INSTALLED_PLUGINS;

    static {
      initializeNetty();

      List<Class<? extends Plugin>> plugins = new ArrayList<>();
      boolean found = false;

      for (String dependency : OPTIONAL_DEPENDENCIES) {
        try {
          plugins.add(
              (Class<? extends Plugin>)
                  ClassUtils.forName(dependency, SakaiTransportClient.class.getClassLoader()));
          found = true;
        } catch (ClassNotFoundException | LinkageError e) {
          found = false;
        }
      }

      if (!found)
        log.error(
            "Neither Netty 3 or Netty 4 plugin found on the classpath. One of them is required to run the transport client!");

      plugins.add(ReindexPlugin.class);
      plugins.add(PercolatorPlugin.class);
      plugins.add(MustachePlugin.class);
      plugins.add(ParentJoinPlugin.class);

      PRE_INSTALLED_PLUGINS = Collections.unmodifiableList(plugins);
    }

    public SakaiTransportClient(Settings settings) {
      super(settings, PRE_INSTALLED_PLUGINS);
    }

    @Override
    public void close() {
      super.close();
      if (NetworkModule.TRANSPORT_TYPE_SETTING.exists(settings) == false
          || NetworkModule.TRANSPORT_TYPE_SETTING
              .get(settings)
              .equals(Netty4Plugin.NETTY_TRANSPORT_NAME)) {
        try {
          GlobalEventExecutor.INSTANCE.awaitInactivity(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        }
        try {
          ThreadDeathWatcher.awaitInactivity(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        }
      }
    }
  }

  @Override
  public void reconnectClient() {
    if (client != null) {
      client.close();
    }
    buildClient();
  }
}
