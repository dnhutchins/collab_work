package org.sakaiproject.sitemanage.api.type;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Options for choosing via a recommendation */
public enum RecommendationType {
  @JsonProperty("history")
  HISTORY;

  @Override
  public String toString() {
    return this.name().toLowerCase();
  }
}
