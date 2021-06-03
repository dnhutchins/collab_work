package org.sakaiproject.search.elasticsearch;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.elasticsearch.action.admin.cluster.node.info.NodeInfo;
import org.elasticsearch.action.admin.cluster.node.info.NodesInfoRequest;
import org.elasticsearch.action.admin.cluster.node.info.NodesInfoResponse;
import org.elasticsearch.action.admin.cluster.node.stats.NodeStats;
import org.elasticsearch.action.admin.cluster.node.stats.NodesStatsRequest;
import org.elasticsearch.action.admin.cluster.node.stats.NodesStatsResponse;
import org.elasticsearch.client.ClusterAdminClient;
import org.sakaiproject.search.api.SearchStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ElasticSearchStatus implements SearchStatus {
  private static final Logger log = LoggerFactory.getLogger(ElasticSearchService.class);

  private List<String> failures;
  private String lastLoad = "Unknown";
  private String loadTime = "Unknown";
  private String pdocs = "0";
  private String ndocs = "0";
  private ElasticSearchSettings esSettings;
  private List<Object[]> workers;
  private int pendingOps;
  private int failedRequests;
  private int currentPending;
  private List<String> currentList;
  private List<String> pendingList;
  private List<String> failedList;

  public ElasticSearchStatus(
      ClusterAdminClient clusterAdminClient,
      int indexedDocs,
      ElasticSearchSettings esSettings,
      ElasticSearchIndexBuilder indexBuilder) {
    this.currentList = new ArrayList<>(indexBuilder.getCurrentOps().keySet());
    this.pendingList = indexBuilder.getPendingOps();
    this.failedList = indexBuilder.getFailedRequests();
    this.pendingOps = indexBuilder.sizePendingOps();
    this.failedRequests = indexBuilder.sizeFailedRequets();
    this.currentPending = indexBuilder.sizeCurrentPending();
    this.failures = new ArrayList<>();
    this.lastLoad = new Date(indexBuilder.getLastLoad()).toString();
    this.loadTime = String.valueOf((double) (0.001 * (indexBuilder.getLastLoad())));
    this.pdocs = String.valueOf(indexBuilder.getPendingDocuments());
    this.ndocs = String.valueOf(indexedDocs);
    this.esSettings = esSettings;

    String[] nodes;
    try {
      final NodesInfoResponse nodesInfoResponse =
          clusterAdminClient.nodesInfo(new NodesInfoRequest()).actionGet();
      nodes = new String[nodesInfoResponse.getNodes().size()];
      int i = 0;
      for (NodeInfo nodeInfo : nodesInfoResponse.getNodes()) {
        nodes[i++] = nodeInfo.getNode().getName();
      }
    } catch (Exception ex) {
      nodes = new String[0];
      this.failures.add("(SearchStatus) NodesInfoResponse: " + ex.getMessage());
      log.error("NodesInfoResponse: " + ex.getMessage());
    }

    long pendingDocs = indexBuilder.getPendingDocuments();
    String status = "idle. ";
    if (pendingDocs != 0) {
      status = "active. " + pendingDocs + " pending items in queue. ";
    }

    this.workers = new ArrayList<>();
    try {
      final NodesStatsResponse nodesStatsResponse =
          clusterAdminClient.nodesStats(new NodesStatsRequest(nodes)).actionGet();
      for (NodeStats nodeStat : nodesStatsResponse.getNodes()) {
        this.workers.add(
            new Object[] {
              nodeStat.getNode().getName() + "(" + nodeStat.getHostname() + ")",
              indexBuilder.getStartTime(),
              status
            });
      }
    } catch (Exception ex) {
      this.failures.add("(SearchStatus) NodesStatsResponse: " + ex.getMessage());
      log.error("NodesStatsResponse: " + ex.getMessage());
    }
  }

  @Override
  public List<String> getFailures() {
    return this.failures;
  }

  @Override
  public String getLastLoad() {
    return this.lastLoad;
  }

  @Override
  public String getLoadTime() {
    return this.loadTime;
  }

  @Override
  public String getCurrentWorker() {
    return esSettings.getNodeName();
  }

  @Override
  public String getCurrentWorkerETC() {
    return esSettings.getNodeName();
  }

  @Override
  public List<Object[]> getWorkerNodes() {
    return this.workers;
  }

  @Override
  public String getNDocuments() {
    return this.ndocs;
  }

  @Override
  public String getPDocuments() {
    return this.pdocs;
  }

  @Override
  public int getPendingOps() {
    return this.pendingOps;
  }

  @Override
  public int getFailedOps() {
    return this.failedRequests;
  }

  @Override
  public int getCurrentOps() {
    return this.currentPending;
  }

  @Override
  public List<String> getCurrentList() {
    return this.currentList;
  }

  @Override
  public List<String> getPendingList() {
    return this.pendingList;
  }

  @Override
  public List<String> getFailedList() {
    return this.failedList;
  }
}
