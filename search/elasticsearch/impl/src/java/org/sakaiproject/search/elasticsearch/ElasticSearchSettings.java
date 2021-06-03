package org.sakaiproject.search.elasticsearch;

import java.util.HashMap;
import java.util.Map;
import org.elasticsearch.common.settings.Settings;
import org.sakaiproject.component.api.ServerConfigurationService;

public class ElasticSearchSettings {

  public static final String CONFIG_PROPERTY_PREFIX = "elasticsearch.";

  private Map<String, Object> properties = new HashMap<>();
  private Settings settings;
  private String indexName;

  public ElasticSearchSettings(ServerConfigurationService serverConfigurationService) {

    indexName = serverConfigurationService.getString("search.index.name", "sakai_index");

    // load anything set into the ServerConfigurationService that starts with "elasticsearch."
    for (ServerConfigurationService.ConfigItem configItem :
        serverConfigurationService.getConfigData().getItems()) {
      if (configItem.getName().startsWith(ElasticSearchService.CONFIG_PROPERTY_PREFIX + "index.")) {
        continue;
      }
      if (configItem.getName().startsWith(CONFIG_PROPERTY_PREFIX)) {
        properties.put(
            configItem.getName().replaceFirst(CONFIG_PROPERTY_PREFIX, ""), configItem.getValue());
      }
    }

    // these properties are required at an minimum, assure they are set to reasonable defaults.
    if (!this.properties.containsKey("node.name")) {
      this.properties.put("node.name", serverConfigurationService.getServerId());
    }
    if (!this.properties.containsKey("cluster.name")) {
      this.properties.put("cluster.name", serverConfigurationService.getServerName());
    }

    // initialize elasticsearch
    this.properties.put("transport.type", "netty4");
    this.properties.put("http.type", "netty4");
    this.settings = Settings.builder().put(properties).build();
  }

  public String getNodeName() {
    return (String) this.properties.get("node.name");
  }

  public String getClusterName() {
    return (String) this.properties.get("cluster.name");
  }

  public Settings getSettings() {
    return this.settings;
  }

  public String getIndexName() {
    return this.indexName;
  }
}
