package org.sakaiproject.rest.api.templates;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.sakaiproject.rest.api.WrappedResponse;

public class TemplatesResponse implements WrappedResponse {

  @JsonProperty("templates")
  Object data;

  @Override
  public Object wrap(Object obj) {
    this.data = obj;
    return this.data;
  }
}
