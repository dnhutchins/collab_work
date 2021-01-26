package org.sakaiproject.rest.api.tools;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.sakaiproject.rest.api.WrappedResponse;

public class ToolsResponse implements WrappedResponse {

  @JsonProperty("tools")
  Object data;

  @Override
  public Object wrap(Object obj) {
    this.data = obj;
    return this.data;
  }
}
