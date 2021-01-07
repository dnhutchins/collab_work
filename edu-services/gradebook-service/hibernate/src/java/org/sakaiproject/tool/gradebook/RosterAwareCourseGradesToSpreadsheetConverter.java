package org.sakaiproject.tool.gradebook;

import java.util.List;
import java.util.Map;

public interface RosterAwareCourseGradesToSpreadsheetConverter {

  /**
   * This method is called by the Course Grade UI after gathering filtered enrollment records and
   * course grade records, and before actually formatting and downloading the XLS or CSV file.
   * Customized implementations could, for example, call out to the course management service and
   * change or add columns to the generic data table which is sent on to be formatted. This
   * particular interface uses RosterDecoratedEnrollmentRecord's instead of EnrollmentRecords in
   * order to be able to handle the multi-roster case and to display roster and grading basis
   * information in the reports.
   *
   * @param enrollments - RosterDecoratedEnrollmentRecord
   * @param courseGrade
   * @param gradesMap a map of student UIDs to grade records
   * @return a spreadsheet-like list of rows, each of which is a list of column values; the first
   *     row should contain header strings
   */
  public List<List<Object>> getSpreadsheetData(
      List<RosterDecoratedEnrollmentRecord> enrollments,
      CourseGrade courseGrade,
      Map<String, CourseGradeRecord> gradesMap,
      List<String> fields);
}
