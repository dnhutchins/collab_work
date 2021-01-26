package org.sakaiproject.rest.api.toolfamilies;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.sakaiproject.rest.api.WrappedResponse;

public class ToolFamiliesResponse implements WrappedResponse {

  @JsonProperty("tool-families")
  Object data;

  @Override
  public Object wrap(Object obj) {
    this.data = obj;
    return this.data;
  }
}
