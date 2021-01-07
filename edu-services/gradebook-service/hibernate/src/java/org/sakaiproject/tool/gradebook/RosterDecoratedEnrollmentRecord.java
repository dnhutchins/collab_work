package org.sakaiproject.tool.gradebook;

import org.sakaiproject.section.api.coursemanagement.EnrollmentRecord;
import org.sakaiproject.section.api.coursemanagement.LearningContext;
import org.sakaiproject.section.api.coursemanagement.User;
import org.sakaiproject.section.api.facade.Role;

public interface RosterDecoratedEnrollmentRecord {
  public EnrollmentRecord getEnrollment();

  public void setEnrollment(EnrollmentRecord enrollment);

  public GradeMapping getGradeMap();

  public void setGradeMap(GradeMapping gradeMap);

  public String getRosterName();

  public void setRosterName(String rosterName);

  public Role getRole();

  public String getStatus();

  public LearningContext getLearningContext();

  public User getUser();
}
