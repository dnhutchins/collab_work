package org.sakaiproject.sitemanage.impl.toolrecommendation;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.sitemanage.api.model.GuidedSite;
import org.sakaiproject.sitemanage.toolrecommendation.spi.ToolRecommendationScoreProvider;
import org.sakaiproject.sitemanage.toolrecommendation.spi.ToolRecommendationScoreProviderRegistry;
import org.sakaiproject.tool.api.ToolManager;

/**
 * Implementation of {@link ToolRecommendationScoreProvider} that gets its data from
 * sakai.properties
 */
@Slf4j
public class FixedValueProvider implements ToolRecommendationScoreProvider {

  @Setter private ServerConfigurationService serverConfigurationService;
  @Setter private ToolManager toolManager;

  private static final String PROVIDER_ID = "FixedValueProvider";

  private static final String OVERVIEW_TOOL_ID = "sakai.overview";

  public void init() {
    ToolRecommendationScoreProviderRegistry.getInstance().register(PROVIDER_ID, this);
  }

  public void destroy() {
    ToolRecommendationScoreProviderRegistry.getInstance().unregister(PROVIDER_ID);
  }

  @Override
  public Map<String, Integer> getRecommendationScores(GuidedSite metadata) {

    Map<String, Integer> map = new HashMap<>();

    // This provider ignores the list of tools passed in and gets all tools that are configured with
    // values in sakai.properties optionally filtered by sitetype if provided in the passed in
    // metadata
    Set<String> categories = new HashSet<>();
    if (metadata != null && StringUtils.isNotBlank(metadata.getType())) {
      categories.add(metadata.getType());
    }

    Set<org.sakaiproject.tool.api.Tool> sakaiTools =
        this.toolManager.findTools(categories, Collections.emptySet());

    sakaiTools.forEach(
        sakaiTool -> {
          String toolId = sakaiTool.getId();

          log.info("FixedValueProvider.getRecommendationScores, looking for tool: {}", toolId);

          Integer score = getIntegerProperty("tool.recommendation.score-" + toolId);

          log.info("FixedValueProvider.getRecommendationScores, got score: {}", score);

          if (score != null) {
            map.put(toolId, score);
          }
        });

    Integer overviewScore = getIntegerProperty("tool.recommendation.score-" + OVERVIEW_TOOL_ID);
    if (overviewScore != null) map.put(OVERVIEW_TOOL_ID, overviewScore);

    return map;
  }

  /**
   * Wrapper to get an Integer value from sakai.properties. Returns null if not defined.
   *
   * @param property
   * @return
   */
  private Integer getIntegerProperty(String property) {
    String value =
        StringUtils.defaultIfBlank(this.serverConfigurationService.getString(property), null);
    try {
      return NumberUtils.createInteger(value);
    } catch (NumberFormatException e) {
      log.error("Property {} was not a valid number", property);
      return null;
    }
  }
}
