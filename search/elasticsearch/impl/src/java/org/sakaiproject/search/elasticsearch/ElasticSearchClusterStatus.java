package org.sakaiproject.search.elasticsearch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.elasticsearch.action.ActionFuture;
import org.elasticsearch.action.admin.cluster.health.ClusterHealthResponse;
import org.elasticsearch.action.admin.cluster.node.info.NodesInfoRequest;
import org.elasticsearch.action.admin.cluster.node.info.NodesInfoResponse;
import org.elasticsearch.action.admin.cluster.node.tasks.list.ListTasksRequest;
import org.elasticsearch.action.admin.cluster.node.tasks.list.ListTasksResponse;
import org.elasticsearch.client.ClusterAdminClient;
import org.elasticsearch.cluster.health.ClusterHealthStatus;
import org.elasticsearch.cluster.health.ClusterIndexHealth;
import org.elasticsearch.tasks.TaskInfo;
import org.sakaiproject.search.api.SearchClusterStatus;
import org.sakaiproject.search.api.SearchNodeTasks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ElasticSearchClusterStatus implements SearchClusterStatus {

  private static final Logger log = LoggerFactory.getLogger(ElasticSearchService.class);

  private Map<String, SearchNodeTasks> CLUSTER_TASKS;

  private List<String> failures;

  private String CLUSTER_NAME = "Unknown";
  private String CLUSTER_STATUS = "Unknown";

  private String CLUSTER_NODES = "0";
  private String CLUSTER_INIT_SHARDS = "0";
  private String CLUSTER_UNASSIGNED_SHARDS = "0";
  private String CLUSTER_ACTIVE_SHARDS = "0";
  private String CLUSTER_RELOCATE_SHARDS = "0";

  private String INDEX_NAME = "Unknown";
  private String INDEX_SHARDS = "0";
  private String INDEX_REPLICAS = "0";
  private String INDEX_STATUS = "Unknown";

  public final String RED = "RED";
  public final String GREEN = "GREEN";
  public final String YELLOW = "YELLOW";

  public ElasticSearchClusterStatus(ClusterAdminClient clusterAdminClient, String indexName) {

    failures = new ArrayList<>();

    try {
      ClusterIndexHealth clusterIndexHealth =
          clusterAdminClient.prepareHealth(indexName).get().getIndices().get(indexName);
      this.INDEX_NAME = clusterIndexHealth.getIndex();
      this.INDEX_SHARDS = String.valueOf(clusterIndexHealth.getNumberOfShards());
      this.INDEX_REPLICAS = String.valueOf(clusterIndexHealth.getNumberOfReplicas());
    } catch (Exception ex) {
      this.failures.add("(SearchClusterStatus) ClusterIndexHealth: " + ex.getMessage());
      log.error("ClusterIndexHealth: " + ex.getMessage());
    }

    try {
      ClusterHealthStatus status =
          clusterAdminClient.prepareHealth(indexName).get().getIndices().get(indexName).getStatus();
      switch (status) {
        case RED:
          this.INDEX_STATUS = RED;
          break;
        case GREEN:
          this.INDEX_STATUS = GREEN;
          break;
        case YELLOW:
          this.INDEX_STATUS = YELLOW;
          break;
      }
    } catch (Exception ex) {
      this.failures.add("(SearchClusterStatus) ClusterHealthStatus: " + ex.getMessage());
      log.error("ClusterHealthStatus: " + ex.getMessage());
    }

    try {
      ClusterHealthResponse clusterHealthResponse = clusterAdminClient.prepareHealth().get();
      this.CLUSTER_NODES = String.valueOf(clusterHealthResponse.getNumberOfNodes());
      this.CLUSTER_INIT_SHARDS = String.valueOf(clusterHealthResponse.getInitializingShards());
      this.CLUSTER_UNASSIGNED_SHARDS = String.valueOf(clusterHealthResponse.getUnassignedShards());
      this.CLUSTER_ACTIVE_SHARDS = String.valueOf(clusterHealthResponse.getActiveShards());
      this.CLUSTER_RELOCATE_SHARDS = String.valueOf(clusterHealthResponse.getRelocatingShards());
      ClusterHealthStatus status = clusterHealthResponse.getStatus();
      switch (status) {
        case RED:
          this.CLUSTER_STATUS = RED;
          break;
        case GREEN:
          this.CLUSTER_STATUS = GREEN;
          break;
        case YELLOW:
          this.CLUSTER_STATUS = YELLOW;
          break;
      }
    } catch (Exception ex) {
      this.failures.add("(SearchClusterStatus) ClusterHealthResponse: " + ex.getMessage());
      log.error("ClusterHealthResponse: " + ex.getMessage());
    }

    try {
      NodesInfoRequest nodesInfoRequest = new NodesInfoRequest();
      NodesInfoResponse nodeInfo = clusterAdminClient.nodesInfo(nodesInfoRequest).actionGet();
      this.CLUSTER_NAME = nodeInfo.getClusterName().value();
    } catch (Exception ex) {
      this.failures.add("(SearchClusterStatus) NodesInfoRequest: " + ex.getMessage());
      log.error("NodesInfoRequest: " + ex.getMessage());
    }

    this.CLUSTER_TASKS = new HashMap<>();
    try {
      ListTasksRequest request2 =
          new ListTasksRequest().setDetailed(true).setWaitForCompletion(true).setTimeout("50s");
      ActionFuture<ListTasksResponse> response = clusterAdminClient.listTasks(request2);
      for (Map.Entry<String, List<TaskInfo>> entry :
          response.actionGet().getPerNodeTasks().entrySet()) {
        SearchNodeTasks taskList = new ElasticSearchNodeTasks(entry.getValue());
        String node = entry.getKey();
        this.CLUSTER_TASKS.put(node, taskList);
      }
    } catch (Exception ex) {
      this.failures.add("(SearchClusterStatus) SearchNodeTasks: " + ex.getMessage());
      log.error("SearchNodeTasks: " + ex.getMessage());
    }
  }

  @Override
  public String getClusterName() {
    return this.CLUSTER_NAME;
  }

  @Override
  public String getClusterStatus() {
    return this.CLUSTER_STATUS;
  }

  @Override
  public String getIndexStatus() {
    return this.INDEX_STATUS;
  }

  @Override
  public Map<String, SearchNodeTasks> getClusterTasks() {
    return this.CLUSTER_TASKS;
  }

  @Override
  public String getIndexName() {
    return this.INDEX_NAME;
  }

  @Override
  public String getIndexShards() {
    return this.INDEX_SHARDS;
  }

  @Override
  public String getIndexReplicas() {
    return this.INDEX_REPLICAS;
  }

  @Override
  public String getClusterNodes() {
    return this.CLUSTER_NODES;
  }

  @Override
  public String getClusterInitShards() {
    return this.CLUSTER_INIT_SHARDS;
  }

  @Override
  public String getClusterUnassignedShards() {
    return this.CLUSTER_UNASSIGNED_SHARDS;
  }

  @Override
  public String getClusterActiveShards() {
    return this.CLUSTER_ACTIVE_SHARDS;
  }

  @Override
  public String getClusterRelocatingShards() {
    return this.CLUSTER_RELOCATE_SHARDS;
  }

  @Override
  public List<String> getFailures() {
    return this.failures;
  }
}
