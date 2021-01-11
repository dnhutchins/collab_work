package org.sakaiproject.gradebookng.business.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/** Encapsulates the set of grade overrides for and imported schema (column) */
@ToString
public class ProcessedOverrideSchema implements Serializable {

  private static final long serialVersionUID = 1L;

  @Getter @Setter private String schemaUid;

  @Getter @Setter private String schemaName;

  @Getter @Setter private boolean hasInvalidGrades = false;

  @Getter @Setter private ProcessedGradeItem.Status status;

  /** Flag set in the selection screen for whether or not this item is selected */
  @Getter @Setter private boolean selected;

  @Getter @Setter
  private List<ProcessedOverrideGrade> processedOverrideGrades =
      new ArrayList<ProcessedOverrideGrade>();

  public boolean isEmpty() {
    return (processedOverrideGrades.size() == 0);
  }
}
