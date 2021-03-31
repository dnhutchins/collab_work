/**
 * Copyright (c) 2003-2018 The Apereo Foundation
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
package org.sakaiproject.gradebookng.business.importExport;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.validator.routines.DoubleValidator;
import org.sakaiproject.gradebookng.business.GradebookNgBusinessService;
import org.sakaiproject.gradebookng.business.model.ImportedCell;
import org.sakaiproject.gradebookng.business.model.ImportedColumn;
import org.sakaiproject.gradebookng.business.model.ImportedColumn.Type;
import org.sakaiproject.gradebookng.business.model.ImportedRow;
import org.sakaiproject.gradebookng.business.util.FormatHelper;
import org.sakaiproject.util.NumberUtil;
import org.sakaiproject.util.ResourceLoader;

/**
 * Used to validate grades in an imported file.
 *
 * <p>TODO: if letter grades are enabled in the future, more work will be necessary here to perform
 * the validation against the letter grade mapping scale.
 *
 * @author plukasew, bjones86
 */
@Slf4j
public class GradeValidator {
  private GradeValidationReport report;
  private final GradebookNgBusinessService bus;

  private static ResourceLoader r1 = new ResourceLoader();

  public GradeValidator(GradebookNgBusinessService service) {
    bus = service;
  }

  /**
   * Validate the grades contained within the list of imported rows.
   *
   * @param rows the list of data parsed from the input file
   * @param columns the list of parsed columns, so we can access the column type
   * @return the {@link GradeValidationReport}
   */
  public GradeValidationReport validate(List<ImportedRow> rows, List<ImportedColumn> columns) {
    report = new GradeValidationReport();

    for (ImportedColumn column : columns) {
      Type columnType = column.getType();
      String columnTitle = column.getColumnTitle();
      if (columnType == Type.GB_ITEM_WITH_POINTS || columnType == Type.GB_ITEM_WITHOUT_POINTS) {
        for (ImportedRow row : rows) {
          ImportedCell cell = row.getCellMap().get(columnTitle);
          if (cell != null) {
            String studentIdentifier = row.getStudentEid();

            validateGrade(columnTitle, studentIdentifier, cell);
          }
        }
      }
    }

    return report;
  }

  /**
   * Validates the given grade for the user. Grades are expected to be numeric.
   *
   * @param userID
   * @param grade
   */
  private void validateGrade(String columnTitle, String userID, ImportedCell cell) {
    // Validation is locale-aware, so use the raw score that the user input in their own locale

    // Empty grades are valid
    if (StringUtils.isBlank(cell.getRawScore())) {
      return;
    }

    // attempt to auto-round
    boolean gradeChangedByRounding = false;
    final DoubleValidator dv = new DoubleValidator();
    String roundedGradeForUserLocale = cell.getRawScore();
    String roundedGradeForSystemLocale = cell.getScore();
    Double gradeAsDouble = dv.validate(roundedGradeForUserLocale, r1.getLocale());
    if (!NumberUtil.isValidLocaleDouble(roundedGradeForUserLocale) || gradeAsDouble == null) {
      // parse to double failed, invalid number value
      report.addInvalidNumericGrade(columnTitle, userID, cell.getRawScore());
      cell.setScore(null);
      return;
    } else {
      // round to 2 decimals
      final Double roundedGradeAsDouble =
          new BigDecimal(gradeAsDouble)
              .setScale(10, RoundingMode.HALF_UP)
              .setScale(2, RoundingMode.HALF_UP)
              .doubleValue();

      // using the FormatHelper methods strip grouping separators
      // that DoubleValidator.format inserts
      roundedGradeForUserLocale =
          FormatHelper.formatGradeFromUserLocale(dv.format(roundedGradeAsDouble, r1.getLocale()));
      roundedGradeForSystemLocale = FormatHelper.formatGrade(dv.format(roundedGradeAsDouble));

      if (Double.compare(gradeAsDouble, roundedGradeAsDouble) != 0) {
        // if value changed, flag for user warning in report
        gradeChangedByRounding = true;
      }
    }

    // TODO: when/if letter grades are introduce, determine if grade is numeric
    // or alphabetical here and call/write the appropriate business service method.

    if (!bus.isValidNumericGrade(roundedGradeForUserLocale)) {
      // validation failed, flag as invalid for user warning
      // and null out cell score to prevent saving downstream
      report.addInvalidNumericGrade(columnTitle, userID, cell.getRawScore());
      cell.setScore(null);
    } else {
      // validation passed, check if we changed it by rounding
      if (gradeChangedByRounding) {
        // if rounding changed it, use new value for setScore and add to report
        report.addRoundedGrade(columnTitle, userID, roundedGradeForUserLocale);
        cell.setScore(roundedGradeForSystemLocale);
      }
    }
  }
}
