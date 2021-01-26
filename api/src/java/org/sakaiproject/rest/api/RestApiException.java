package org.sakaiproject.rest.api;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@AllArgsConstructor
public class RestApiException {

  public RestApiException(String message, Exception e) {
    type = e.getClass().getSimpleName();
    this.message = message;
    details = e.getMessage();
  }

  private String type;

  private String message;

  private String details;
}
