package org.sakaiproject.sitemanage.api.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.sakaiproject.sitemanage.api.type.Order;
import org.sakaiproject.sitemanage.api.type.Sort;

@ToString
public class SiteRecommendation {

  @Getter
  @Setter
  @JsonProperty("site-details")
  private GuidedSite site;

  @Getter
  @Setter
  @JsonProperty("recommended-toolset")
  private List<RecommendedTool> recommendedTools;

  @Getter
  @Setter
  @JsonProperty("orderby")
  private Order order;

  @Getter @Setter private Sort sort;

  /**
   * Helper to add a tool to the list
   *
   * @param tool
   */
  public void add(RecommendedTool tool) {
    if (this.recommendedTools == null) {
      this.recommendedTools = new ArrayList<>();
    }
    this.recommendedTools.add(tool);
  }
}
