package org.sakaiproject.sitemanage.api.type;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Enum for the question types */
public enum GuideQuestionType {
  @JsonProperty("checkbox")
  CHECKBOX,

  @JsonProperty("radio")
  RADIO;

  @Override
  public String toString() {
    return this.name().toLowerCase();
  }
}
