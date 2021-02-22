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
package org.sakaiproject.gradebookng.tool.panels.importExport;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.SortedMap;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxEventBehavior;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.StringResourceModel;
import org.sakaiproject.gradebookng.business.importExport.GradeValidationReport;
import org.sakaiproject.gradebookng.business.importExport.OverrideSchemaReport;
import org.sakaiproject.gradebookng.business.importExport.UserIdentificationReport;
import org.sakaiproject.gradebookng.business.model.GbUser;
import org.sakaiproject.gradebookng.business.util.MessageHelper;
import org.sakaiproject.gradebookng.tool.model.ImportWizardModel;

/**
 * This panel provides two tables displaying students in the Gradebook that were not found in the
 * imported file, and students found in the imported file but are not in the Gradebook. The tables
 * are conditionally displayed based on the count of users in each table. If neither table has data
 * to present, the entire panel is hidden.
 *
 * @author bjones86
 */
@Slf4j
public class GradeItemImportOmissionsPanel extends Panel {
  IModel<ImportWizardModel> model;

  public GradeItemImportOmissionsPanel(
      final String id, final IModel<ImportWizardModel> importWizardModel) {
    super(id, importWizardModel);
    model = importWizardModel;
  }

  @Override
  public void onInitialize() {
    super.onInitialize();
    UserIdentificationReport report = model.getObject().getUserReport();
    GradeValidationReport gradeReport = model.getObject().getGradeReport();
    OverrideSchemaReport schemaReport = model.getObject().getSchemaReport();
    final WebMarkupContainer omissionsContainer = new WebMarkupContainer("omissionsContainer");

    // Create the accordion headers and supplemental information message
    final Label missingUsersHeader;
    final Label unknownUsersHeader;
    final Label unknownUsersInfo;
    final Label invalidNumericGradesHeader;
    final Label invalidNumericGradesInfo;
    final Label roundedGradesHeader;
    final Label roundedGradesInfo;
    final Label unknownSchemasHeader;
    final Label unknownSchemasInfo;
    final Label invalidOverridesHeader;
    final Label invalidOverridesInfo;
    String missingUsersHeaderMsgKey =
        "importExport.selection.omissions.missingUsers.header.singular";
    String unknownUsersHeaderMsgKey =
        "importExport.selection.omissions.unknownUsers.header.singular";
    String unknownUsersInfoMsgKey = "importExport.selection.omissions.unknownUsers.info.singular";
    String invalidNumericGradesHeaderMsgKey =
        "importExport.selection.omissions.invalidNumericGrades.header.singular";
    String invalidNumericGradesInfoMsgKey =
        "importExport.selection.omissions.invalidNumericGrades.info.singular";
    String roundedGradesHeaderMsgKey =
        "importExport.selection.omissions.roundedGrades.header.singular";
    String roundedGradesInfoMsgKey = "importExport.selection.omissions.roundedGrades.info.singular";
    String unknownSchemasHeaderMsgKey =
        "importExport.selection.omissions.unknownSchemas.header.singular";
    String unknownSchemasInfoMsgKey =
        "importExport.selection.omissions.unknownSchemas.info.singular";
    String invalidOverridesHeaderMsgKey =
        "importExport.selection.omissions.invalidOverrides.header.singular";
    String invalidOverridesInfoMsgKey =
        "importExport.selection.omissions.invalidOverrides.info.singular";
    final int numMissingUsers = report.getMissingUsers().size();
    final int numUnknownUsers = report.getUnknownUsers().size();
    final int numInvalidNumericGrades = gradeReport.getNumInvalidNumericGrades();
    final int numRoundedGrades = gradeReport.getNumRoundedGrades();
    final int numUnknownSchemas = schemaReport.getUnknownSchemas().size();
    final int numInvalidOverrides = schemaReport.getSchemasWithInvalidGrades().size();

    if (numMissingUsers > 1) {
      missingUsersHeaderMsgKey = "importExport.selection.omissions.missingUsers.header.plural";
    }
    if (numUnknownUsers > 1) {
      unknownUsersHeaderMsgKey = "importExport.selection.omissions.unknownUsers.header.plural";
      unknownUsersInfoMsgKey = "importExport.selection.omissions.unknownUsers.info.plural";
    }
    if (numInvalidNumericGrades > 1) {
      invalidNumericGradesHeaderMsgKey =
          "importExport.selection.omissions.invalidNumericGrades.header.plural";
      invalidNumericGradesInfoMsgKey =
          "importExport.selection.omissions.invalidNumericGrades.info.plural";
    }
    if (numRoundedGrades > 1) {
      roundedGradesHeaderMsgKey = "importExport.selection.omissions.roundedGrades.header.plural";
      roundedGradesInfoMsgKey = "importExport.selection.omissions.roundedGrades.info.plural";
    }
    if (numUnknownSchemas > 1) {
      unknownSchemasHeaderMsgKey = "importExport.selection.omissions.unknownSchemas.header.plural";
      unknownSchemasInfoMsgKey = "importExport.selection.omissions.unknownSchemas.info.plural";
    }
    if (numInvalidOverrides > 1) {
      invalidOverridesHeaderMsgKey =
          "importExport.selection.omissions.invalidOverrides.header.plural";
      invalidOverridesInfoMsgKey = "importExport.selection.omissions.invalidOverrides.info.plural";
    }
    missingUsersHeader =
        new Label(
            "missingUsersHeader",
            new StringResourceModel(missingUsersHeaderMsgKey, null, numMissingUsers));
    unknownUsersHeader =
        new Label(
            "unknownUsersHeader",
            new StringResourceModel(unknownUsersHeaderMsgKey, null, numUnknownUsers));
    unknownUsersInfo =
        new Label(
            "unknownUsersInfo",
            new StringResourceModel(unknownUsersInfoMsgKey, null, new Object[] {}));
    invalidNumericGradesHeader =
        new Label(
            "invalidNumericGradesHeader",
            new StringResourceModel(
                invalidNumericGradesHeaderMsgKey, null, numInvalidNumericGrades));
    invalidNumericGradesInfo =
        new Label(
            "invalidNumericGradesInfo",
            new StringResourceModel(invalidNumericGradesInfoMsgKey, null, new Object[] {}));
    roundedGradesHeader =
        new Label(
            "roundedGradesHeader",
            new StringResourceModel(roundedGradesHeaderMsgKey, null, numRoundedGrades));
    roundedGradesInfo =
        new Label(
            "roundedGradesInfo",
            new StringResourceModel(roundedGradesInfoMsgKey, null, new Object[] {}));
    unknownSchemasHeader =
        new Label(
            "unknownSchemasHeader",
            new StringResourceModel(unknownSchemasHeaderMsgKey, null, numUnknownSchemas));
    unknownSchemasInfo =
        new Label(
            "unknownSchemasInfo",
            new StringResourceModel(unknownSchemasInfoMsgKey, null, new Object[] {}));
    invalidOverridesHeader =
        new Label(
            "invalidOverridesHeader",
            new StringResourceModel(invalidOverridesHeaderMsgKey, null, numInvalidOverrides));
    invalidOverridesInfo =
        new Label(
            "invalidOverridesInfo",
            new StringResourceModel(invalidOverridesInfoMsgKey, null, new Object[] {}));

    // Missing users accordion and collapse/expand behaviour
    final WebMarkupContainer missingUsersContainer =
        new WebMarkupContainer("missingUsersContainer");
    missingUsersContainer.add(
        new AjaxEventBehavior("shown.bs.collapse") {
          @Override
          protected void onEvent(final AjaxRequestTarget ajaxRequestTarget) {
            missingUsersContainer.add(new AttributeModifier("class", "panel-collapse collapse in"));
          }
        });
    missingUsersContainer.add(
        new AjaxEventBehavior("hidden.bs.collapse") {
          @Override
          protected void onEvent(final AjaxRequestTarget ajaxRequestTarget) {
            missingUsersContainer.add(new AttributeModifier("class", "panel-collapse collapse"));
          }
        });

    // Unknown users accordion and collapse/expand behaviour
    final WebMarkupContainer unknownUsersContainer =
        new WebMarkupContainer("unknownUsersContainer");
    unknownUsersContainer.add(
        new AjaxEventBehavior("shown.bs.collapse") {
          @Override
          protected void onEvent(final AjaxRequestTarget ajaxRequestTarget) {
            unknownUsersContainer.add(new AttributeModifier("class", "panel-collapse collapse in"));
          }
        });
    unknownUsersContainer.add(
        new AjaxEventBehavior("hidden.bs.collapse") {
          @Override
          protected void onEvent(final AjaxRequestTarget ajaxRequestTarget) {
            unknownUsersContainer.add(new AttributeModifier("class", "panel-collapse collapse"));
          }
        });

    // invalid grades accordion and collapse/expand behaviour
    final WebMarkupContainer invalidNumericGradesContainer =
        new WebMarkupContainer("invalidNumericGradesContainer");
    invalidNumericGradesContainer.add(
        new AjaxEventBehavior("shown.bs.collapse") {
          @Override
          protected void onEvent(final AjaxRequestTarget ajaxRequestTarget) {
            invalidNumericGradesContainer.add(
                new AttributeModifier("class", "panel-collapse collapse in"));
          }
        });
    invalidNumericGradesContainer.add(
        new AjaxEventBehavior("hidden.bs.collapse") {
          @Override
          protected void onEvent(final AjaxRequestTarget ajaxRequestTarget) {
            invalidNumericGradesContainer.add(
                new AttributeModifier("class", "panel-collapse collapse"));
          }
        });

    // rounded grades accordion and collapse/expand behaviour
    final WebMarkupContainer roundedGradesContainer =
        new WebMarkupContainer("roundedGradesContainer");
    roundedGradesContainer.add(
        new AjaxEventBehavior("shown.bs.collapse") {
          @Override
          protected void onEvent(final AjaxRequestTarget ajaxRequestTarget) {
            roundedGradesContainer.add(
                new AttributeModifier("class", "panel-collapse collapse in"));
          }
        });
    roundedGradesContainer.add(
        new AjaxEventBehavior("hidden.bs.collapse") {
          @Override
          protected void onEvent(final AjaxRequestTarget ajaxRequestTarget) {
            roundedGradesContainer.add(new AttributeModifier("class", "panel-collapse collapse"));
          }
        });

    // unknown schema accordion and collapse/expand behaviour
    final WebMarkupContainer unknownSchemasContainer =
        new WebMarkupContainer("unknownSchemasContainer");
    unknownSchemasContainer.add(
        new AjaxEventBehavior("shown.bs.collapse") {
          @Override
          protected void onEvent(final AjaxRequestTarget ajaxRequestTarget) {
            unknownSchemasContainer.add(
                new AttributeModifier("class", "panel-collapse collapse in"));
          }
        });
    unknownSchemasContainer.add(
        new AjaxEventBehavior("hidden.bs.collapse") {
          @Override
          protected void onEvent(final AjaxRequestTarget ajaxRequestTarget) {
            unknownSchemasContainer.add(new AttributeModifier("class", "panel-collapse collapse"));
          }
        });

    // schemas w/ invalid grades accordion and collapse/expand behaviour
    final WebMarkupContainer invalidOverridesContainer =
        new WebMarkupContainer("invalidOverridesContainer");
    invalidOverridesContainer.add(
        new AjaxEventBehavior("shown.bs.collapse") {
          @Override
          protected void onEvent(final AjaxRequestTarget ajaxRequestTarget) {
            invalidOverridesContainer.add(
                new AttributeModifier("class", "panel-collapse collapse in"));
          }
        });
    invalidOverridesContainer.add(
        new AjaxEventBehavior("hidden.bs.collapse") {
          @Override
          protected void onEvent(final AjaxRequestTarget ajaxRequestTarget) {
            invalidOverridesContainer.add(
                new AttributeModifier("class", "panel-collapse collapse"));
          }
        });

    // Sort the omission lists alphabetically
    List<GbUser> missingUsersSorted = new ArrayList<>(report.getMissingUsers());
    List<GbUser> unknownUsersSorted = new ArrayList<>(report.getUnknownUsers());
    List<String> invalidNumericGradesList =
        flattenGradeReportMap(
            gradeReport.getInvalidNumericGrades(),
            "importExport.selection.omissions.invalidNumericGrades.gradeFormat");
    List<String> roundedGradesList =
        flattenGradeReportMap(
            gradeReport.getRoundedGrades(),
            "importExport.selection.omissions.roundedGrades.gradeFormat");
    List<String> unknownSchemasSorted = new ArrayList<>(schemaReport.getUnknownSchemas());
    List<String> invalidOverridesSorted =
        new ArrayList<>(schemaReport.getSchemasWithInvalidGrades());
    Collections.sort(missingUsersSorted);
    Collections.sort(unknownUsersSorted);
    Collections.sort(invalidNumericGradesList);
    Collections.sort(roundedGradesList);
    Collections.sort(unknownSchemasSorted);
    Collections.sort(invalidOverridesSorted);

    // Create and populate the list of missing users
    final ListView<GbUser> missingUsers =
        new ListView<GbUser>("missingUsers", missingUsersSorted) {
          @Override
          protected void populateItem(final ListItem<GbUser> item) {
            final GbUser user = item.getModelObject();
            item.add(
                new Label("missingUser", user.getDisplayId() + " (" + user.getDisplayName() + ")"));
          }
        };

    // Create and populate the list of unknown users
    final ListView<GbUser> unknownUsers =
        new ListView<GbUser>("unknownUsers", unknownUsersSorted) {
          @Override
          protected void populateItem(final ListItem<GbUser> item) {
            final GbUser user = item.getModelObject();
            String userDisplay = user.getDisplayId();
            String displayName = user.getDisplayName();
            if (StringUtils.isNotBlank(displayName)) {
              userDisplay += " (" + displayName.trim() + ")";
            }
            item.add(new Label("unknownUser", userDisplay));
          }
        };

    // Create and populate the list of invalid grades
    final ListView<String> invalidNumericGrades =
        new ListView<String>("invalidNumericGrades", invalidNumericGradesList) {
          @Override
          protected void populateItem(final ListItem<String> item) {
            final String column = item.getModelObject();
            item.add(new Label("invalidNumericGradeColumn", column));
          }
        };

    // Create and populate the list of rounded grades
    final ListView<String> roundedGrades =
        new ListView<String>("roundedGrades", roundedGradesList) {
          @Override
          protected void populateItem(final ListItem<String> item) {
            final String column = item.getModelObject();
            item.add(new Label("roundedGradeColumn", column));
          }
        };

    // Create and populate the list of unknown schemas
    final ListView<String> unknownSchemas =
        new ListView<String>("unknownSchemas", unknownSchemasSorted) {
          @Override
          protected void populateItem(final ListItem<String> item) {
            final String schema = item.getModelObject();
            item.add(new Label("unknownSchema", schema));
          }
        };

    // Create and populate the list of unknown schemas
    final ListView<String> invalidOverrides =
        new ListView<String>("invalidOverrides", invalidOverridesSorted) {
          @Override
          protected void populateItem(final ListItem<String> item) {
            final String schema = item.getModelObject();
            item.add(new Label("invalidOverride", schema));
          }
        };

    // Conditionally hide sub-sections or entire container based on counts
    missingUsersContainer.setVisible(numMissingUsers > 0);
    unknownUsersContainer.setVisible(numUnknownUsers > 0);
    invalidNumericGradesContainer.setVisible(numInvalidNumericGrades > 0);
    roundedGradesContainer.setVisible(numRoundedGrades > 0);
    unknownSchemasContainer.setVisible(numUnknownSchemas > 0);
    invalidOverridesContainer.setVisible(numInvalidOverrides > 0);
    omissionsContainer.setVisible(
        report.getOmittedUserCount() > 0
            || schemaReport.getOmittedSchemaCount() > 0
            || gradeReport.hasWarnings());

    // Add the components to the page
    missingUsersContainer.add(missingUsersHeader);
    missingUsersContainer.add(missingUsers);
    unknownUsersContainer.add(unknownUsersHeader);
    unknownUsersContainer.add(unknownUsersInfo);
    unknownUsersContainer.add(unknownUsers);
    invalidNumericGradesContainer.add(invalidNumericGradesHeader);
    invalidNumericGradesContainer.add(invalidNumericGradesInfo);
    invalidNumericGradesContainer.add(invalidNumericGrades);
    roundedGradesContainer.add(roundedGradesHeader);
    roundedGradesContainer.add(roundedGradesInfo);
    roundedGradesContainer.add(roundedGrades);
    unknownSchemasContainer.add(unknownSchemasHeader);
    unknownSchemasContainer.add(unknownSchemasInfo);
    unknownSchemasContainer.add(unknownSchemas);
    invalidOverridesContainer.add(invalidOverridesHeader);
    invalidOverridesContainer.add(invalidOverridesInfo);
    invalidOverridesContainer.add(invalidOverrides);
    omissionsContainer.add(missingUsersContainer);
    omissionsContainer.add(unknownUsersContainer);
    omissionsContainer.add(invalidNumericGradesContainer);
    omissionsContainer.add(roundedGradesContainer);
    omissionsContainer.add(unknownSchemasContainer);
    omissionsContainer.add(invalidOverridesContainer);
    add(omissionsContainer);
  }

  private List<String> flattenGradeReportMap(
      SortedMap<String, SortedMap<String, String>> gradeReportMap, final String gradeMessageKey) {
    final List<String> returnList = new ArrayList<String>();
    if (gradeReportMap.size() > 0) {
      for (String columnTitle : gradeReportMap.keySet()) {
        // build string
        String columnGrades = columnTitle + ": ";
        final List<String> studentIds = new ArrayList<>(gradeReportMap.get(columnTitle).keySet());
        Collections.sort(studentIds);
        for (String studentId : studentIds) {
          columnGrades +=
              MessageHelper.getString(
                  gradeMessageKey, studentId, gradeReportMap.get(columnTitle).get(studentId));
          columnGrades += ", ";
        }
        // remove tailing comma, add to list
        columnGrades = StringUtils.removeEnd(columnGrades, ", ");
        returnList.add(columnGrades);
      }
    }
    return returnList;
  }
}
