package org.sakaiproject.rest.api.rosters;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.sakaiproject.rest.api.WrappedResponse;

public class RostersResponse implements WrappedResponse {

  @JsonProperty("rosters")
  Object data;

  @Override
  public Object wrap(Object obj) {
    this.data = obj;
    return this.data;
  }
}
