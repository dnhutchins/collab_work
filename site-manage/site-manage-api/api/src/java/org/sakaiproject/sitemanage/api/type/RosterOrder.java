package org.sakaiproject.sitemanage.api.type;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Ordering options specifically for rosters */
public enum RosterOrder {
  @JsonProperty("mnemonic,course,section")
  MNEMONIC_COURSE_SECTION,

  @JsonProperty("mnemonic,section,course")
  MNEMONIC_SECTION_COURSE,

  @JsonProperty("course,mnemonic,section")
  COURSE_MNEMONIC_SECTION,

  @JsonProperty("course,section,mnemonic")
  COURSE_SECTION_MNEMONIC,

  @JsonProperty("section,mnemonic,course")
  SECTION_MNEMONIC_COURSE,

  @JsonProperty("section,course,mnemonic")
  SECTION_COURSE_MNEMONIC,

  @JsonProperty("mnemonic")
  MNEMONIC,

  @JsonProperty("course")
  COURSE,

  @JsonProperty("section")
  SECTION;

  @Override
  public String toString() {
    return this.name().toLowerCase();
  }
}
