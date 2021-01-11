package org.sakaiproject.gradebookng.business.model;

import java.io.Serializable;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/** Encapsulates the details of an imported grade override for a student */
@ToString
public class ProcessedOverrideGrade implements Serializable {

  private static final long serialVersionUID = 1L;

  @Getter @Setter private String studentUid;

  @Getter @Setter private String grade;
}
