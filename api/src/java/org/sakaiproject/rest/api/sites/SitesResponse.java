package org.sakaiproject.rest.api.sites;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.sakaiproject.rest.api.WrappedResponse;

public class SitesResponse implements WrappedResponse {

  @JsonProperty("sites")
  Object data;

  @Override
  public Object wrap(Object obj) {
    this.data = obj;
    return this.data;
  }
}
