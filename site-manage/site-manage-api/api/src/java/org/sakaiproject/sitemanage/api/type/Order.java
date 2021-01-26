package org.sakaiproject.sitemanage.api.type;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Ordering options */
public enum Order {
  @JsonProperty("name")
  NAME,

  @JsonProperty("popularity")
  POPULARITY,

  @JsonProperty("recommendation-score")
  RECOMMENDATION_SCORE;

  @Override
  public String toString() {
    return this.name().toLowerCase();
  }
}
