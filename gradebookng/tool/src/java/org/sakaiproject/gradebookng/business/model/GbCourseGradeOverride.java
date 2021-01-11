package org.sakaiproject.gradebookng.business.model;

import java.io.Serializable;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** model containing data for a single student's course grade override */
public class GbCourseGradeOverride implements Serializable {

  private static final long serialVersionUID = 1L;

  @Getter @Setter private String scheme;

  @Getter @Setter private String grade;

  @Getter @Setter private List<String> rosters;

  public GbCourseGradeOverride(
      final String scheme, final List<String> rosters, final String grade) {
    this.scheme = scheme;
    this.grade = grade;
    this.rosters = rosters;
  }
}
