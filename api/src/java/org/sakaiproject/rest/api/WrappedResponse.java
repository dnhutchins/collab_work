package org.sakaiproject.rest.api;

/** Interface for wrapping a response in a top level element */
public interface WrappedResponse {

  /**
   * Wrap the specified object. If you want this to be named, add the annotation: <code>
   * @JsonProperty("some_name")</code> to the implementation of this method.
   *
   * @param obj the object to wrap
   * @return the wrapped object
   */
  Object wrap(Object obj);
}
