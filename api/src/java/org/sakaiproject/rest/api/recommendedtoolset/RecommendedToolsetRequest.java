package org.sakaiproject.rest.api.recommendedtoolset;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import org.sakaiproject.sitemanage.api.model.GuidedSite;
import org.sakaiproject.sitemanage.api.type.Order;
import org.sakaiproject.sitemanage.api.type.Sort;

/**
 * Wrapper for the RecommendedToolset endpoint to encapsulate the site and the ordering/sorting info
 * in the request
 */
public class RecommendedToolsetRequest {

  @JsonProperty(value = "site-details")
  @Getter
  @Setter
  private GuidedSite guidedSite;

  @JsonProperty(value = "orderby")
  @Getter
  @Setter
  private Order order;

  @JsonProperty(value = "sort")
  @Getter
  @Setter
  private Sort sort;
}
