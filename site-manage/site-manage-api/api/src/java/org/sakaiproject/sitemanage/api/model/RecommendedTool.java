package org.sakaiproject.sitemanage.api.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Comparator;
import lombok.Getter;
import lombok.Setter;

public class RecommendedTool {

  public static final Comparator<RecommendedTool> BY_RECOMMENDATION_SCORE =
      Comparator.comparing(RecommendedTool::getRecommendationScore);

  /** ID of the tool, ie sakai.gradebook */
  @JsonProperty("id")
  @Setter
  @Getter
  public String toolId;
  /** Whether a tool is flagged as recommended */
  @Setter @Getter public boolean recommended;
  /** Recommendation score (out of 100) */
  @Setter @Getter public int recommendationScore;
  /** Whether a tool should be added */
  @Setter @Getter public boolean addByDefault;

  public RecommendedTool() {}
}
