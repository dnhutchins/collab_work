package org.sakaiproject.sitemanage.toolrecommendation.spi;

import java.util.Map;
import org.sakaiproject.sitemanage.api.model.GuidedSite;

/**
 * SPI that providers implement to provide a recommendation score for the given set of tools.
 *
 * <p>Providers must register themselves with the {@link ToolRecommendationScoreProviderRegistry} so
 * that their implementing classes can be discovered. The ID they are registered with should be well
 * known as it is used in configuration.
 */
public interface ToolRecommendationScoreProvider {

  /**
   * Providers should implement this and provide a calculation for the given tools
   *
   * @param metadata the data about the site to create. The list of tools for the new site is part
   *     of this metadata.
   * @return
   */
  Map<String, Integer> getRecommendationScores(GuidedSite metadata);
}
