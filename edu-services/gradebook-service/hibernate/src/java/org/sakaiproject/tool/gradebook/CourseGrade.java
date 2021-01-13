/**
 * Copyright (c) 2003-2012 The Apereo Foundation
 *
 * <p>Licensed under the Educational Community License, Version 2.0 (the "License"); you may not use
 * this file except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://opensource.org/licenses/ecl2
 *
 * <p>Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.sakaiproject.tool.gradebook;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import org.sakaiproject.service.gradebook.shared.GradebookService;

/**
 * A CourseGrade is a GradableObject that represents the overall course grade in a gradebook.
 *
 * @author <a href="mailto:jholtzman@berkeley.edu">Josh Holtzman </a>
 */
public class CourseGrade extends GradableObject {
  /** */
  private static final long serialVersionUID = -7607255825842609208L;

  // Should only be used to fill in the DB column.
  private static final String COURSE_GRADE_NAME = "Course Grade";

  public static String SORT_BY_OVERRIDE_GRADE = "override";
  public static String SORT_BY_CALCULATED_GRADE = "autoCalc";
  public static String SORT_BY_POINTS_EARNED = "pointsEarned";

  // 'default' enterd grade key to avoid null map keys that hibernate objects to
  private String defaultEnteredGradesKey = "";

  private Double averageScore;

  private boolean gradeExcludedFromAverage = false;

  public CourseGrade() {
    setName(COURSE_GRADE_NAME);
  }

  /** Grades excluded from Course Average due to Course Grade Overide. */
  public boolean isGradeExcluded() {
    return gradeExcludedFromAverage;
  }

  /** @see org.sakaiproject.tool.gradebook.GradableObject#isCourseGrade() */
  @Override
  public boolean isCourseGrade() {
    return true;
  }

  /** @see org.sakaiproject.tool.gradebook.GradableObject#isAssignment() */
  @Override
  public boolean isAssignment() {
    return false;
  }

  /** @see org.sakaiproject.tool.gradebook.GradableObject#isCategory() */
  @Override
  public boolean getIsCategory() {
    return false;
  }

  /**
   * Calculate the mean course grade (whether entered or calulated) as a percentage for all
   * enrollments, leaving students who've explicitly been given non-percentage-valued manual-only
   * course grades (such as "I" for incomplete) or null scores out of the calculation.
   */
  public void calculateStatistics(
      final Collection<CourseGradeRecord> gradeRecords, final int numEnrollments) {
    // Ungraded but enrolled students count as if they have 0% in the course.
    int numScored = numEnrollments - gradeRecords.size();
    BigDecimal total = new BigDecimal("0");
    BigDecimal average = new BigDecimal("0");

    Map thisStrippedGradeMap = getStrippedGradeMap();
    for (final CourseGradeRecord record : gradeRecords) {
      // Double score = record.getGradeAsPercentage();
      Double score = getGradeAsPercentage(thisStrippedGradeMap, record);
      // Skip manual-only course grades or cases where there is no auto-calculated grade
      if ((record.getEnteredGrade() != null) | (score == null)) {
        if (record.getEnteredGrade() != null) {
          gradeExcludedFromAverage = true;
        }
        continue;
      }

      if (score != null && record.getPointsEarned() != null) {
        average = average.add(new BigDecimal(record.getPointsEarned().toString()));
        total = total.add(new BigDecimal(score.toString()));
        numScored++;
      }
    }
    if (numScored == 0) {
      this.mean = null;
      this.averageScore = null;
    } else {
      this.mean =
          Double.valueOf(
              total.divide(new BigDecimal(numScored), GradebookService.MATH_CONTEXT).doubleValue());
      this.averageScore =
          Double.valueOf(
              average
                  .divide(new BigDecimal(numScored), GradebookService.MATH_CONTEXT)
                  .doubleValue());
    }
  }

  public Double getAverageScore() {
    return this.averageScore;
  }

  public void setAverageScore(final Double averageScore) {
    this.averageScore = averageScore;
  }

  private Map getStrippedGradeMap() {
    Map thisGmap = getGradebook().getSelectedGradeMapping().getGradeMap();
    Set gmKeys = thisGmap.keySet();
    Iterator gmKeysIterator = gmKeys.iterator();
    HashMap<String, Double> strippedKeyMap = new HashMap();
    while (gmKeysIterator.hasNext()) {
      String thisKey = (String) gmKeysIterator.next();
      String[] parsedKey = thisKey.split(" ");
      strippedKeyMap.put(parsedKey[0], (Double) thisGmap.get(thisKey));
    }
    return strippedKeyMap;
  }

  private Double getGradeAsPercentage(Map gradeLevels, CourseGradeRecord cgRecord) {
    if (cgRecord.getAutoCalculatedGrade() == null) {
      return null;
    } else {
      return cgRecord.getAutoCalculatedGrade();
    }
  }

  public String getDefaultEnteredGradesFilter() {
    return defaultEnteredGradesKey;
  }
}
