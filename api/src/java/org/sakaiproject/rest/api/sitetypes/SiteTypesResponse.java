package org.sakaiproject.rest.api.sitetypes;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.sakaiproject.rest.api.WrappedResponse;

public class SiteTypesResponse implements WrappedResponse {

  @JsonProperty("site-types")
  Object data;

  @Override
  public Object wrap(Object obj) {
    this.data = obj;
    return this.data;
  }
}
