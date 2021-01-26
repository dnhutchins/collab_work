package org.sakaiproject.sitemanage.api.type;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.EnumSet;

/** Enum for the creation types */
public enum CreationType {
  @JsonProperty("guide")
  GUIDE,

  @JsonProperty("scratch")
  SCRATCH,

  @JsonProperty("template")
  TEMPLATE,

  @JsonProperty("copy")
  COPY;

  @Override
  public String toString() {
    return this.name().toLowerCase();
  }

  /** The set of creation types that will have a source site associated with them */
  public static EnumSet<CreationType> CREATION_TYPES_BASED_ON_SITE =
      EnumSet.of(CreationType.COPY, CreationType.TEMPLATE);
}
