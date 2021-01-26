package org.sakaiproject.rest.api;

import lombok.extern.slf4j.Slf4j;
import org.sakaiproject.exception.PermissionException;
import org.sakaiproject.user.api.UserNotDefinedException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Overall error handler for all REST endpoints. */
@Slf4j
@RestControllerAdvice
public class RestApiExceptionHandler {

  @ExceptionHandler({MissingServletRequestParameterException.class, IllegalArgumentException.class})
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public RestApiException handleException(MissingServletRequestParameterException e) {
    return new RestApiException("Your request did not include all required parameters.", e);
  }

  @ExceptionHandler(UserNotDefinedException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public RestApiException handleException(UserNotDefinedException e) {
    return new RestApiException("The specified user could not be found", e);
  }

  @ExceptionHandler(PermissionException.class)
  @ResponseStatus(HttpStatus.FORBIDDEN)
  public RestApiException handleException(PermissionException e) {
    log.warn(e.getMessage(), e);
    return new RestApiException("A permission violation has occurred.", e);
  }

  @ExceptionHandler(SecurityException.class)
  @ResponseStatus(HttpStatus.FORBIDDEN)
  public RestApiException handleException(SecurityException e) {
    log.warn(e.getMessage(), e);
    return new RestApiException("A permission violation has occurred.", e);
  }

  @ExceptionHandler(Exception.class)
  @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
  public RestApiException handleException(Exception e) {
    log.error(e.getMessage(), e);
    return new RestApiException("An unknown error has occurred.", e);
  }
}
