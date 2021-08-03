/**
 * Copyright (c) 2003-2017 The Apereo Foundation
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
package org.sakaiproject.gradebookng.business.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.apache.wicket.model.StringResourceModel;
import org.sakaiproject.gradebookng.business.GbCategoryType;
import org.sakaiproject.gradebookng.business.GbRole;
import org.sakaiproject.service.gradebook.shared.CourseGrade;
import org.sakaiproject.tool.gradebook.Gradebook;

/**
 * Helper class to handle the formatting of the course grade display string
 *
 * @author Steve Seinsburg (steve.swinsburg@gmail.com)
 */
public class CourseGradeFormatter {

  private final Gradebook gradebook;
  private final GbRole currentUserRole;
  private final boolean isCourseGradeVisible;
  private final boolean showPoints;
  private final boolean showOverride;
  private final boolean showGradeSchema;

  /**
   * Constructor to initialise the data
   *
   * <p>All of this gets passed in ONCE, then reused for every format call
   *
   * @param gradebook the gradebook settings
   * @param currentUserRole role of the current user
   * @param isCourseGradeVisible if the course grade is visible to the user
   * @param showPoints if we are to show points
   * @param showOverride if we are to show the override
   * @return
   */
  public CourseGradeFormatter(
      final Gradebook gradebook,
      final GbRole currentUserRole,
      final boolean isCourseGradeVisible,
      final boolean showPoints,
      final boolean showOverride,
      final boolean showGradeSchema) {

    this.gradebook = gradebook;
    this.currentUserRole = currentUserRole;
    this.isCourseGradeVisible = isCourseGradeVisible;
    this.showPoints = showPoints;
    this.showOverride = showOverride;
    this.showGradeSchema = showGradeSchema;
  }

  // legacy constructor for single non-filtered override
  public CourseGradeFormatter(
      final Gradebook gradebook,
      final GbRole currentUserRole,
      final boolean isCourseGradeVisible,
      final boolean showPoints,
      final boolean showOverride) {
    this(gradebook, currentUserRole, isCourseGradeVisible, showPoints, showOverride, false);
  }

  /**
   * Format the passed in course grade
   *
   * @param courseGrade the raw course grade for the student
   * @return the formatted display string
   */
  public String format(final CourseGrade courseGrade) {
    return format(courseGrade, null, true, true, false, false);
  }

  public String format(final CourseGrade courseGrade, final Map<String, String> filters) {
    return format(courseGrade, filters, true, true, false, false);
  }

  public String format(
      final CourseGrade courseGrade,
      final Map<String, String> filters,
      final boolean showLetter,
      final boolean showPercent) {
    return format(courseGrade, filters, showLetter, showPercent, false, false);
  }

  public String format(
      final CourseGrade courseGrade,
      Map<String, String> filters,
      final boolean showLetter,
      final boolean showPercent,
      final boolean addStyling,
      final boolean multiLine) {
    String rval = null;

    if (filters == null) {
      filters = new HashMap();
    }

    // something has gone wrong and there's no course grade!
    if (courseGrade == null) {
      rval = MessageHelper.getString("coursegrade.display.none");
      // instructor, can view
    } else if (this.currentUserRole == GbRole.INSTRUCTOR) {
      rval = build(courseGrade, filters, showLetter, showPercent, addStyling, multiLine);
      // TA, permission check
    } else if (this.currentUserRole == GbRole.TA) {
      if (!this.isCourseGradeVisible) {
        rval = MessageHelper.getString("label.coursegrade.nopermission");
      } else {
        rval = build(courseGrade, filters, showLetter, showPercent, addStyling, multiLine);
      }
      // student, check if course grade released, and permission check
    } else {
      if (this.gradebook.isCourseGradeDisplayed()) {
        if (!this.isCourseGradeVisible) {
          rval = MessageHelper.getString("label.coursegrade.nopermission");
        } else {
          rval = build(courseGrade, filters, showLetter, showPercent, addStyling, multiLine);
        }
      } else {
        rval = MessageHelper.getString("label.coursegrade.studentnotreleased");
      }
    }

    return rval;
  }

  /**
   * Takes care of checking the values and configured settings to format the course grade into an
   * applicable display format
   *
   * <p>Format:
   *
   * <p>Instructor always gets lettergrade + percentage but may also get points depending on
   * setting. TA, same as instructor unless disabled Student gets whatever is configured
   *
   * @return formatted string ready for display
   */
  private String build(
      final CourseGrade courseGrade,
      final Map<String, String> filters,
      final boolean showLetter,
      final boolean showPercent,
      final boolean addStyling,
      final boolean multiLine) {
    final List<String> parts = new ArrayList<>();

    // letter grade / calculated percent
    String letterGradeDisplay = null;
    if (filters.size() > 0) {
      List<String> multiStringList = new ArrayList();
      boolean allEmpty = true;
      for (String filterId : filters.keySet()) {
        final String mappedGrade =
            buildMappedGrade(
                courseGrade, filterId, filters.get(filterId), showLetter, showPercent, addStyling);
        if (StringUtils.isNotEmpty(mappedGrade)) {
          multiStringList.add(mappedGrade);
          allEmpty = false;
        } else {
          multiStringList.add(MessageHelper.getString("coursegrade.display.none"));
        }
      }
      if (!allEmpty)
        letterGradeDisplay =
            StringUtils.join(multiStringList, this.getGradeSeparator(this.showGradeSchema));
    } else {
      letterGradeDisplay =
          buildMappedGrade(courseGrade, null, null, showLetter, showPercent, addStyling);
    }

    if (StringUtils.isNotEmpty(letterGradeDisplay)) parts.add(letterGradeDisplay);

    // requested points
    final List<String> scoreParts = new ArrayList<>();
    if (this.showPoints) {
      String pointsDisplay = null;
      // don't display points for weighted category type
      final GbCategoryType categoryType = GbCategoryType.valueOf(this.gradebook.getCategory_type());
      if (categoryType != GbCategoryType.WEIGHTED_CATEGORY) {

        Double pointsEarned = courseGrade.getPointsEarned();
        Double totalPointsPossible = courseGrade.getTotalPointsPossible();

        // handle the special case in the gradebook service where totalPointsPossible = -1
        if (totalPointsPossible != null && totalPointsPossible == -1) {
          pointsEarned = null;
          totalPointsPossible = null;
        }

        // if instructor, show the points if requested
        // otherwise check the settings
        if (shouldDisplayFullCourseGrade() || this.gradebook.isCoursePointsDisplayed()) {
          if (pointsEarned != null && totalPointsPossible != null && totalPointsPossible > 0) {
            final String pointsEarnedDisplayString =
                FormatHelper.formatGradeForDisplay(pointsEarned);
            final String totalPointsPossibleDisplayString =
                FormatHelper.formatGradeForDisplay(totalPointsPossible);
            if (parts.isEmpty()) {
              pointsDisplay =
                  MessageHelper.getString(
                      "coursegrade.display.points-first",
                      pointsEarnedDisplayString,
                      totalPointsPossibleDisplayString);
            } else {
              if (addStyling) {
                pointsDisplay =
                    MessageHelper.getString(
                        "coursegrade.display.points-styled",
                        pointsEarnedDisplayString,
                        totalPointsPossibleDisplayString);
              } else {
                pointsDisplay =
                    MessageHelper.getString(
                        "coursegrade.display.points-second",
                        pointsEarnedDisplayString,
                        totalPointsPossibleDisplayString);
              }
            }
          }
        }
      }
      if (StringUtils.isNotEmpty(pointsDisplay)) {
        scoreParts.add(pointsDisplay);
      }
    }

    // percentage
    if (showPercent
        && (this.gradebook.isCourseAverageDisplayed() || shouldDisplayFullCourseGrade())) {
      String calculatedGrade =
          FormatHelper.formatStringAsPercentage(courseGrade.getCalculatedGrade());

      if (StringUtils.isNotBlank(calculatedGrade)) {
        if (parts.isEmpty() && scoreParts.isEmpty()) {
          scoreParts.add(
              new StringResourceModel(
                      "coursegrade.display.percentage-first", null, new Object[] {calculatedGrade})
                  .getString());
        } else {
          if (addStyling) {
            scoreParts.add(
                new StringResourceModel(
                        "coursegrade.display.percentage-styled",
                        null,
                        new Object[] {calculatedGrade})
                    .getString());
          } else {
            scoreParts.add(
                new StringResourceModel(
                        "coursegrade.display.percentage-second",
                        null,
                        new Object[] {calculatedGrade})
                    .getString());
          }
        }
      }
    }

    // combine point/percent (always same line)
    if (!scoreParts.isEmpty()) parts.add(String.join(" ", scoreParts));

    // if parts is empty, there are no grades, display a -
    if (parts.isEmpty()) {
      parts.add(MessageHelper.getString("coursegrade.display.none"));
    }

    return String.join(this.getPartSeparator(multiLine), parts);
  }

  private boolean shouldDisplayFullCourseGrade() {
    return GbRole.INSTRUCTOR.equals(this.currentUserRole) || GbRole.TA.equals(this.currentUserRole);
  }

  private String buildMappedGrade(
      final CourseGrade courseGrade,
      final String filterId,
      final String filterName,
      final boolean showLetter,
      final boolean showPercent,
      final boolean addStyling) {
    boolean hasOverride = false;

    // letter grade
    String letterGrade = null;
    if (showLetter) {
      if (this.showOverride && StringUtils.isNotBlank(courseGrade.getEnteredGrade(filterId))) {
        letterGrade = courseGrade.getEnteredGrade(filterId);
        hasOverride = true;
      } else {
        if (courseGrade.getCalculatedGrade() != null && StringUtils.isNotBlank(filterId)) {
          // lookup mapped grade value based on calculated grade
          letterGrade = courseGrade.getMappedGrade(filterId);
        } else {
          // return default mapped grade
          letterGrade = courseGrade.getMappedGrade();
        }
      }
      // if we're showing the scheme but the grade's empty, display a "-"
      if (showGradeSchema && StringUtils.isBlank(letterGrade)) {
        letterGrade = "-";
      }
    }

    if (StringUtils.isNotBlank(letterGrade)
        && (this.gradebook.isCourseLetterGradeDisplayed() || shouldDisplayFullCourseGrade())) {
      if (this.showGradeSchema) {
        final String filterDisplay =
            MessageHelper.getString("coursegrade.display.overridefilter", filterName);
        if (addStyling) {
          letterGrade +=
              " " + MessageHelper.getString("coursegrade.display.styledfilter", filterDisplay);
        } else {
          letterGrade += " " + filterDisplay;
        }
      }

      if (addStyling) {
        String overrideStyle = "";
        if (hasOverride) overrideStyle = " class=\"gb-cg-override\"";
        return MessageHelper.getString(
            "coursegrade.display.styledletter", overrideStyle, letterGrade);
      }
    }

    return letterGrade;
  }

  // returns either "<br />" or " / "
  private String getGradeSeparator(final boolean multiLine) {
    if (multiLine) return MessageHelper.getString("coursegrade.display.separator.line");
    return " " + MessageHelper.getString("coursegrade.display.separator.grade") + " ";
  }

  // returns either "<br />" or " "
  private String getPartSeparator(final boolean multiLine) {
    if (multiLine) return MessageHelper.getString("coursegrade.display.separator.line");
    return " ";
  }
}
