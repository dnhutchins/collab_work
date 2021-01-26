package org.sakaiproject.rest.api.academicterms;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.sakaiproject.rest.api.WrappedResponse;

public class AcademicTermsResponse implements WrappedResponse {

  @JsonProperty("terms")
  Object data;

  @Override
  public Object wrap(Object obj) {
    this.data = obj;
    return this.data;
  }
}
