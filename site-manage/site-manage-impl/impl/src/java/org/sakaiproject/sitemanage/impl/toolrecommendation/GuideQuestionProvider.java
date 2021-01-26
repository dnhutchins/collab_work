package org.sakaiproject.sitemanage.impl.toolrecommendation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.sitemanage.api.model.GuidedSite;
import org.sakaiproject.sitemanage.toolrecommendation.spi.ToolRecommendationScoreProvider;
import org.sakaiproject.sitemanage.toolrecommendation.spi.ToolRecommendationScoreProviderRegistry;

/**
 * Implementation of {@link ToolRecommendationScoreProvider} that uses the guide questions and
 * responses plus config in sakai.properties to determine the rankings
 */
@Slf4j
public class GuideQuestionProvider implements ToolRecommendationScoreProvider {

  @Setter private ServerConfigurationService serverConfigurationService;

  private static final String PROVIDER_ID = "GuideQuestionProvider";

  public void init() {
    ToolRecommendationScoreProviderRegistry.getInstance().register(PROVIDER_ID, this);
  }

  public void destroy() {
    ToolRecommendationScoreProviderRegistry.getInstance().unregister(PROVIDER_ID);
  }

  @SuppressWarnings("unchecked")
  @Override
  public Map<String, Integer> getRecommendationScores(GuidedSite metadata) {

    // final scores
    final Map<String, Integer> scores = new HashMap<>();

    // total number of tool occurrences
    int total = 0;

    // how often a tool appears in the config
    final Map<String, Integer> toolFrequency = new HashMap<>();

    // get the questions and their responses
    // here the key is the question id and the object could either be a single string, or a list of
    // strings, which are the response ids
    // we then use them to get the tools for the config and adjust the weighting of the tools
    // provided
    Map<String, Object> responseData = metadata.getGuideSelections();

    if (responseData == null) {
      log.error("Missing guide selections: {}", metadata);
      throw new IllegalArgumentException("Missing guide selections");
    }

    for (Map.Entry<String, Object> pair : responseData.entrySet()) {
      String questionId = pair.getKey();
      Object response = pair.getValue();

      // handle single responses
      if (response instanceof String) {
        String responseId = (String) response;
        List<String> tools = this.getGuideQuestionResponseTools(questionId, responseId);

        // add to frequency
        tools.forEach(
            toolId -> {
              toolFrequency.merge(toolId, 1, Integer::sum);
            });

        // increment total
        total += tools.size();
      }

      // handle multiple responses
      if (response instanceof List<?>) {
        List<String> responseIds = (List<String>) response;

        for (String responseId : responseIds) {
          List<String> tools = this.getGuideQuestionResponseTools(questionId, responseId);

          // add to frequency
          tools.forEach(
              toolId -> {
                toolFrequency.merge(toolId, 1, Integer::sum);
              });

          // increment total
          total += tools.size();
        }
      }
    }

    log.info("GuideQuestionProvider.getRecommendationScores toolFrequency: {}", toolFrequency);

    // TODO change this to only consider the passed in tools?

    // calculate overall score for each tool
    // this is a percentage of how many occurrences per tool to total occurrences overall
    for (Map.Entry<String, Integer> pair : toolFrequency.entrySet()) {
      String toolId = pair.getKey();
      Integer frequency = pair.getValue();
      scores.put(toolId, percentOf(frequency, total));
    }

    log.info("GuideQuestionProvider.getRecommendationScores scores: {}", scores);

    return scores;
  }

  /**
   * Calculate percentage of frequency to total
   *
   * @param frequency
   * @param total
   * @return
   */
  private int percentOf(int frequency, int total) {
    return (int) Math.round(frequency * 100.0 / total);
  }

  /**
   * Get the list of tools associated with a particular quide question response
   *
   * @param questionId
   * @param responseId
   * @return
   */
  private List<String> getGuideQuestionResponseTools(String questionId, String responseId) {
    log.info("GuideQuestionProvider.getGuideQuestionResponseTools questionId: {}", questionId);
    log.info("GuideQuestionProvider.getGuideQuestionResponseTools responseId: {}", responseId);

    List<String> tools =
        this.getListProperty("guide.question." + questionId + ".response." + responseId + ".tools");

    log.info("GuideQuestionProvider.getGuideQuestionResponseTools: {}", tools);
    return tools;
  }

  /**
   * Wrapper to get a value from sakai.properties. Returns empty list if not defined. This is used
   * in preference to serverConfigurationService.getStrings however the property must be a comma
   * separated list.
   *
   * @param property
   * @return
   */
  private List<String> getListProperty(String property) {
    List<String> rval = new ArrayList<>();
    String value = this.getStringProperty(property);
    if (StringUtils.isNotBlank(value)) {
      String[] rawParts = StringUtils.split(value, ",");
      if (rawParts != null) {
        List<String> parts = Arrays.asList(rawParts);
        parts.forEach(
            part -> {
              rval.add(StringUtils.strip(part));
            });
      }
    }
    return rval;
  }

  /**
   * Wrapper to get a value from sakai.properties. Returns null if not defined (rather than empty
   * string).
   *
   * @param property
   * @return
   */
  private String getStringProperty(String property) {
    return StringUtils.defaultIfBlank(this.serverConfigurationService.getString(property), null);
  }
}
