package org.sakaiproject.sitemanage.api.type;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Sorting options */
public enum Sort {
  @JsonProperty("asc")
  ASC,

  @JsonProperty("desc")
  DESC;

  @Override
  public String toString() {
    return this.name().toLowerCase();
  }
}
