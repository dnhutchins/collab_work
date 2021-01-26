package org.sakaiproject.sitemanage.api.type;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.google.gson.annotations.SerializedName;

/** The types of assets */
public enum AssetType {
  @JsonProperty("image")
  @SerializedName("image")
  IMAGE,

  @JsonProperty("video")
  @SerializedName("video")
  VIDEO,

  @JsonProperty("embed")
  @SerializedName("embed")
  EMBED;

  @Override
  public String toString() {
    return this.name().toLowerCase();
  }
}
