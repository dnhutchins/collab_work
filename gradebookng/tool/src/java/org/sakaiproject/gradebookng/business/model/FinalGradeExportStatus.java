package org.sakaiproject.gradebookng.business.model;

import lombok.Getter;
import lombok.Setter;
import org.apache.commons.lang3.builder.ToStringBuilder;

/**
 * a simple container class for the return state of a final grade export
 *
 * @author Kevin Carruth
 */
public class FinalGradeExportStatus {

  // whether the overall result was successful
  @Getter @Setter private boolean success;

  // whether an error/exception was encountered
  @Getter @Setter private boolean error;

  /** Constructor. Takes 2 boolean args. */
  public FinalGradeExportStatus(final boolean success, final boolean error) {
    this.success = success;
    this.error = error;
  }

  @Override
  public String toString() {
    return ToStringBuilder.reflectionToString(this);
  }
}
