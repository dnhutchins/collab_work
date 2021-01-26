package org.sakaiproject.rest.api.guidequestions;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.sakaiproject.rest.api.WrappedResponse;

public class GuideQuestionsResponse implements WrappedResponse {

  @JsonProperty("questions")
  Object data;

  @Override
  public Object wrap(Object obj) {
    this.data = obj;
    return this.data;
  }
}
