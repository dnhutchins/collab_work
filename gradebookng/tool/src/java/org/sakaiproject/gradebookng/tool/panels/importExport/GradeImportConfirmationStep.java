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
package org.sakaiproject.gradebookng.tool.panels.importExport;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.apache.wicket.Component;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.form.AjaxButton;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.ResourceModel;
import org.sakaiproject.gradebookng.business.GradeSaveResponse;
import org.sakaiproject.gradebookng.business.model.ProcessedGradeItem;
import org.sakaiproject.gradebookng.business.model.ProcessedGradeItemDetail;
import org.sakaiproject.gradebookng.business.model.ProcessedOverrideGrade;
import org.sakaiproject.gradebookng.business.model.ProcessedOverrideSchema;
import org.sakaiproject.gradebookng.business.util.EventHelper;
import org.sakaiproject.gradebookng.business.util.FormatHelper;
import org.sakaiproject.gradebookng.business.util.MessageHelper;
import org.sakaiproject.gradebookng.tool.model.ImportWizardModel;
import org.sakaiproject.gradebookng.tool.pages.GradebookPage;
import org.sakaiproject.gradebookng.tool.pages.ImportExportPage;
import org.sakaiproject.gradebookng.tool.panels.BasePanel;
import org.sakaiproject.service.gradebook.shared.Assignment;
import org.sakaiproject.service.gradebook.shared.AssignmentHasIllegalPointsException;
import org.sakaiproject.service.gradebook.shared.ConflictingAssignmentNameException;
import org.sakaiproject.service.gradebook.shared.ConflictingExternalIdException;
import org.sakaiproject.service.gradebook.shared.GradeDefinition;
import org.sakaiproject.tool.gradebook.Gradebook;

/** Confirmation page for what is going to be imported */
@Slf4j
public class GradeImportConfirmationStep extends BasePanel {

  private static final long serialVersionUID = 1L;

  private final String panelId;
  private final IModel<ImportWizardModel> model;

  private boolean errors = false;

  public GradeImportConfirmationStep(
      final String id, final IModel<ImportWizardModel> importWizardModel) {
    super(id);
    this.panelId = id;
    this.model = importWizardModel;
  }

  @SuppressWarnings("unchecked")
  @Override
  public void onInitialize() {
    super.onInitialize();

    // unpack model
    final ImportWizardModel importWizardModel = this.model.getObject();

    final List<ProcessedGradeItem> itemsToUpdate = importWizardModel.getItemsToUpdate();
    final List<ProcessedGradeItem> itemsToModify = importWizardModel.getItemsToModify();

    // note these are sorted alphabetically for now.
    // This may be changed to reflect the original order however any sorting needs to take into
    // account that comments have the same
    // title as the item
    Collections.sort(itemsToUpdate);
    Collections.sort(itemsToModify);
    final Map<ProcessedGradeItem, Assignment> assignmentsToCreate =
        importWizardModel.getAssignmentsToCreate();

    final List<ProcessedOverrideSchema> selectedOverrideSchemas =
        importWizardModel.getSelectedOverrideSchemas();

    final Form<?> form = new Form("form");
    add(form);

    // back button
    final AjaxButton backButton =
        new AjaxButton("backbutton") {
          private static final long serialVersionUID = 1L;

          @Override
          public void onSubmit(AjaxRequestTarget target, Form<?> form) {

            // clear any previous errors
            final ImportExportPage page = (ImportExportPage) getPage();
            page.clearFeedback();
            page.updateFeedback(target);

            // Create the previous panel
            Component previousPanel;
            if (assignmentsToCreate.size() > 0) {
              previousPanel =
                  new CreateGradeItemStep(
                      GradeImportConfirmationStep.this.panelId, Model.of(importWizardModel));
            } else {
              previousPanel =
                  new GradeItemImportSelectionStep(
                      GradeImportConfirmationStep.this.panelId, Model.of(importWizardModel));
            }

            // AJAX the previous panel into place
            previousPanel.setOutputMarkupId(true);
            WebMarkupContainer container = page.container;
            container.addOrReplace(previousPanel);
            target.add(container);
          }
        };
    backButton.setDefaultFormProcessing(false);
    form.add(backButton);

    // finish button
    final AjaxButton finishButton =
        new AjaxButton("finishbutton") {
          private static final long serialVersionUID = 1L;

          @Override
          public void onSubmit(AjaxRequestTarget target, Form<?> form) {

            EventHelper.postImportBeginEvent(getGradebook());

            /*
             * gradebook item processing
             */
            final Map<String, Long> assignmentMap = new HashMap<>();
            final List<ProcessedGradeItem> itemsToSave = new ArrayList<>();
            Set<ProcessedGradeItem> errorColumns = new HashSet<>();
            final Gradebook gradebook = businessService.getGradebook();

            // Create new GB items
            Iterator<Map.Entry<ProcessedGradeItem, Assignment>> itAssignments =
                assignmentsToCreate.entrySet().iterator();
            while (itAssignments.hasNext()) {
              Map.Entry<ProcessedGradeItem, Assignment> entry = itAssignments.next();
              Assignment assignment = entry.getValue();

              Long assignmentId = null;
              try {
                assignmentId =
                    GradeImportConfirmationStep.this.businessService.addAssignment(assignment);

                success(
                    MessageHelper.getString(
                        "notification.addgradeitem.success", assignment.getName()));

                // set the processedGradeItem's itemId so we can later save scores from the
                // spreadsheet
                ProcessedGradeItem pgi = entry.getKey();
                pgi.setItemId(assignmentId);

                // since it's new, add this item to the list of items that have grades that need to
                // be written
                itemsToSave.add(pgi);

                // remove the item from the wizard so that we can't edit it again if there are
                // validation errors on other items and we use the back button
                importWizardModel.getItemsToCreate().remove(pgi);
                importWizardModel.setStep(importWizardModel.getStep() - 1);
                importWizardModel.setTotalSteps(importWizardModel.getTotalSteps() - 1);
                itAssignments.remove();
              } catch (final AssignmentHasIllegalPointsException e) {
                getSession().error(new ResourceModel("error.addgradeitem.points").getObject());
                GradeImportConfirmationStep.this.errors = true;
                errorColumns.add(entry.getKey());
              } catch (final ConflictingAssignmentNameException e) {
                String title = assignment.getName();
                if (!StringUtils.isBlank(title)) {
                  error(MessageHelper.getString("error.addgradeitem.title.duplicate", title));
                } else {
                  error(new ResourceModel("error.addgradeitem.title").getObject());
                }
                GradeImportConfirmationStep.this.errors = true;
                errorColumns.add(entry.getKey());
              } catch (final ConflictingExternalIdException e) {
                getSession().error(new ResourceModel("error.addgradeitem.exception").getObject());
                GradeImportConfirmationStep.this.errors = true;
                errorColumns.add(entry.getKey());
              } catch (final Exception e) {
                getSession().error(new ResourceModel("error.addgradeitem.exception").getObject());
                GradeImportConfirmationStep.this.errors = true;
                errorColumns.add(entry.getKey());
              }

              assignmentMap.put(StringUtils.trim(assignment.getName()), assignmentId);
            }

            // Modify any that need modification
            itemsToModify.forEach(
                item -> {
                  final Double points = NumberUtils.toDouble(item.getItemPointValue());
                  final Assignment assignment =
                      GradeImportConfirmationStep.this.businessService.getAssignment(
                          item.getItemTitle());
                  assignment.setPoints(points);

                  try {
                    GradeImportConfirmationStep.this.businessService.updateAssignment(assignment);
                  } catch (final Exception e) {
                    getSession()
                        .error(
                            MessageHelper.getString(
                                "importExport.error.pointsmodification", assignment.getName()));
                    GradeImportConfirmationStep.this.errors = true;
                    errorColumns.add(item);
                    log.warn("An error occurred updating the assignment", e);
                  }

                  assignmentMap.put(StringUtils.trim(assignment.getName()), assignment.getId());
                });

            // add/update the data
            itemsToSave.addAll(itemsToUpdate);
            itemsToSave.addAll(itemsToModify);
            itemsToSave.removeAll(errorColumns);

            itemsToSave.forEach(
                processedGradeItem -> {
                  log.debug("Processing item: {}", processedGradeItem);

                  // get data; if its an update/modify, this will get the id
                  Long assignmentId = processedGradeItem.getItemId();

                  // a newly created assignment will have a null ID here and need a lookup from the
                  // map to get the ID
                  if (assignmentId == null) {

                    // if assignment title was modified, we need to use that instead
                    final String assignmentTitle =
                        StringUtils.trim(
                            (processedGradeItem.getAssignmentTitle() != null)
                                ? processedGradeItem.getAssignmentTitle()
                                : processedGradeItem.getItemTitle());
                    assignmentId = assignmentMap.get(assignmentTitle);
                  }
                  // TODO if assignmentId is still null, there will be a problem

                  // Get the assignment and details
                  final Assignment assignment = businessService.getAssignment(assignmentId);
                  final List<ProcessedGradeItemDetail> processedGradeItemDetails =
                      processedGradeItem.getProcessedGradeItemDetails();
                  List<GradeDefinition> gradeDefList = new ArrayList<>();
                  for (ProcessedGradeItemDetail processedGradeItemDetail :
                      processedGradeItemDetails) {
                    GradeDefinition gradeDef = new GradeDefinition();
                    gradeDef.setStudentUid(processedGradeItemDetail.getUser().getUserUuid());
                    gradeDef.setGrade(
                        FormatHelper.formatGradeForSaving(processedGradeItemDetail.getGrade()));
                    gradeDef.setGradeComment(processedGradeItemDetail.getComment());
                    gradeDef.setExcused(processedGradeItemDetail.isExcused());
                    gradeDefList.add(gradeDef);
                  }

                  final GradeSaveResponse saveResponse =
                      businessService.saveGradesAndCommentsForImport(
                          gradebook, assignment, gradeDefList);
                  switch (saveResponse) {
                    case OK:
                      break;
                    case ERROR:
                      error(new ResourceModel("importExport.error.grade").getObject());
                      errors = true;
                      break;
                    default:
                      break;
                  }
                });

            /*
             * grade override processing
             */
            selectedOverrideSchemas.forEach(
                pos -> {
                  log.debug("Processing override: " + pos);

                  final String gradingSchemeUid = pos.getSchemaName();

                  final List<ProcessedOverrideGrade> pogs = pos.getProcessedOverrideGrades();

                  pogs.forEach(
                      pog -> {
                        log.debug("Processing override detail: " + pog);

                        final String studentUid = pog.getStudentUid();
                        final String newCourseGrade = pog.getGrade();

                        // VALIDATION (?)
                        // grade validation was already performed at import time (and exluded from
                        // import) so shouldn't need to re-check here

                        // save
                        final boolean success =
                            GradeImportConfirmationStep.this.businessService.updateCourseGrade(
                                studentUid, gradingSchemeUid, newCourseGrade);

                        if (!success) {
                          getSession()
                              .error(
                                  new ResourceModel("message.addcoursegradeoverride.error")
                                      .getObject());
                          errors = true;
                        }
                      });
                });

            final ImportExportPage page = (ImportExportPage) getPage();
            if (!errors) {
              // Clear any previous errors
              page.clearFeedback();
              getSession().success(getString("importExport.confirmation.success"));
              setResponsePage(GradebookPage.class);
            } else {
              // Present errors to the user
              page.updateFeedback(target);
            }

            EventHelper.postImportCompletedEvent(
                getGradebook(), !GradeImportConfirmationStep.this.errors);
          }
        };
    form.add(finishButton);

    // cancel button
    final AjaxButton cancelButton =
        new AjaxButton("cancelbutton") {
          private static final long serialVersionUID = 1L;

          @Override
          public void onSubmit(AjaxRequestTarget target, Form<?> form) {
            // clear any previous errors
            final ImportExportPage page = (ImportExportPage) getPage();
            page.clearFeedback();
            page.updateFeedback(target);
            setResponsePage(ImportExportPage.class);
          }
        };
    cancelButton.setDefaultFormProcessing(false);
    form.add(cancelButton);

    // display gradebook items and overrides
    final GradeItemConfirmationPanel gradeItemsPanel =
        new GradeItemConfirmationPanel("items_import_container", this.model) {
          private static final long serialVersionUID = 1L;

          @Override
          public boolean isVisible() {
            return (importWizardModel.getItemsToCreate().isEmpty()
                || itemsToModify.isEmpty()
                || itemsToModify.isEmpty()
                || selectedOverrideSchemas.isEmpty());
          }
        };
    add(gradeItemsPanel);
  }
}
