package org.sakaiproject.gradebookng.tool.panels.importExport;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.spring.injection.annot.SpringBean;
import org.sakaiproject.gradebookng.business.GradebookNgBusinessService;
import org.sakaiproject.gradebookng.business.model.ProcessedGradeItem;
import org.sakaiproject.gradebookng.business.model.ProcessedOverrideSchema;
import org.sakaiproject.gradebookng.business.util.FormatHelper;
import org.sakaiproject.gradebookng.business.util.MessageHelper;
import org.sakaiproject.gradebookng.tool.model.ImportWizardModel;
import org.sakaiproject.service.gradebook.shared.Assignment;

/** Confirmation sub-panel for the import process dealing with grade items */
@Slf4j
public class GradeItemConfirmationPanel extends Panel {

  private static final long serialVersionUID = 1L;

  @SpringBean(name = "org.sakaiproject.gradebookng.business.GradebookNgBusinessService")
  private GradebookNgBusinessService businessService;

  private final String panelId;
  private final IModel<ImportWizardModel> model;

  private final String yes = MessageHelper.getString("importExport.confirmation.yes");
  private final String no = MessageHelper.getString("importExport.confirmation.no");

  public GradeItemConfirmationPanel(
      final String id, final IModel<ImportWizardModel> importWizardModel) {
    super(id);
    this.panelId = id;
    this.model = importWizardModel;
  }

  @Override
  public void onInitialize() {
    super.onInitialize();

    // unpack model
    final ImportWizardModel importWizardModel = this.model.getObject();

    final List<ProcessedGradeItem> itemsToCreate = importWizardModel.getItemsToCreate();
    final List<ProcessedGradeItem> itemsToUpdate = importWizardModel.getItemsToUpdate();
    final List<ProcessedGradeItem> itemsToModify = importWizardModel.getItemsToModify();

    final Map<ProcessedGradeItem, Assignment> assignmentsToCreate =
        importWizardModel.getAssignmentsToCreate();

    final List<ProcessedOverrideSchema> overridesToUpdate =
        importWizardModel.getSelectedOverrideSchemas();

    // render items to be updated
    final boolean hasItemsToUpdate = !itemsToUpdate.isEmpty();
    final WebMarkupContainer gradesUpdateContainer =
        new WebMarkupContainer("grades_update_container") {
          private static final long serialVersionUID = 1L;

          @Override
          public boolean isVisible() {
            return hasItemsToUpdate;
          }
        };
    add(gradesUpdateContainer);

    if (hasItemsToUpdate) {
      final ListView<ProcessedGradeItem> updateList = makeListView("grades_update", itemsToUpdate);
      updateList.setReuseItems(true);
      gradesUpdateContainer.add(updateList);
    }

    // render items to be created
    final boolean hasItemsToCreate = !assignmentsToCreate.isEmpty();
    final WebMarkupContainer gradesCreateContainer =
        new WebMarkupContainer("grades_create_container") {
          private static final long serialVersionUID = 1L;

          @Override
          public boolean isVisible() {
            return hasItemsToCreate;
          }
        };
    add(gradesCreateContainer);

    if (hasItemsToCreate) {
      final ListView<Assignment> createList =
          makeAssignmentsToCreateListView(
              "grades_create", new ArrayList<>(assignmentsToCreate.values()));
      createList.setReuseItems(true);
      gradesCreateContainer.add(createList);
    }

    // render items to be modified
    final boolean hasItemsToModify = !itemsToModify.isEmpty();
    final WebMarkupContainer gradesModifyContainer =
        new WebMarkupContainer("grades_modify_container") {
          private static final long serialVersionUID = 1L;

          @Override
          public boolean isVisible() {
            return hasItemsToModify;
          }
        };
    add(gradesModifyContainer);

    if (hasItemsToModify) {
      final ListView<ProcessedGradeItem> modifyList = makeListView("grades_modify", itemsToModify);
      modifyList.setReuseItems(true);
      gradesModifyContainer.add(modifyList);
    }

    final boolean hasOverridesToUpdate = !overridesToUpdate.isEmpty();
    final WebMarkupContainer overrideUpdateContainer =
        new WebMarkupContainer("override_update_container") {
          private static final long serialVersionUID = 1L;

          @Override
          public boolean isVisible() {
            return hasOverridesToUpdate;
          }
        };
    add(overrideUpdateContainer);

    if (hasOverridesToUpdate) {
      final ListView<ProcessedOverrideSchema> overrideList =
          makeOverrideListView("override_update", overridesToUpdate);
      overrideList.setReuseItems(true);
      overrideUpdateContainer.add(overrideList);
    }
  }

  /**
   * Helper to create a listview for what needs to be shown
   *
   * @param markupId wicket markup id
   * @param itemList ist of stuff
   * @return
   */
  private ListView<ProcessedGradeItem> makeListView(
      final String markupId, final List<ProcessedGradeItem> itemList) {

    final ListView<ProcessedGradeItem> rval =
        new ListView<ProcessedGradeItem>(markupId, itemList) {
          private static final long serialVersionUID = 1L;

          @Override
          protected void populateItem(final ListItem<ProcessedGradeItem> item) {

            final ProcessedGradeItem gradeItem = item.getModelObject();

            String displayTitle = gradeItem.getItemTitle();
            if (gradeItem.getType() == ProcessedGradeItem.Type.COMMENT) {
              displayTitle =
                  MessageHelper.getString(
                      "importExport.confirmation.commentsdisplay", gradeItem.getItemTitle());
            }

            item.add(new Label("title", displayTitle));
            item.add(new Label("points", gradeItem.getItemPointValue()));
          }
        };

    return rval;
  }

  /**
   * Helper to create a listview for what needs to be shown for new assignments
   *
   * @param markupId wicket markup id
   * @param itemList list of Assignments populated by the item creation steps
   */
  private ListView<Assignment> makeAssignmentsToCreateListView(
      final String markupId, final List<Assignment> itemList) {
    final ListView<Assignment> rval =
        new ListView<Assignment>(markupId, itemList) {
          @Override
          protected void populateItem(final ListItem<Assignment> item) {
            final Assignment assignment = item.getModelObject();

            String extraCredit = assignment.isExtraCredit() ? yes : no;
            String dueDate = FormatHelper.formatDate(assignment.getDueDate(), "");
            String releaseToStudents = assignment.isReleased() ? yes : no;
            String includeInCourseGrades = assignment.isCounted() ? yes : no;

            item.add(new Label("title", assignment.getName()));
            item.add(new Label("points", assignment.getPoints()));
            item.add(new Label("extraCredit", extraCredit));
            item.add(new Label("dueDate", dueDate));
            item.add(new Label("releaseToStudents", releaseToStudents));
            item.add(new Label("includeInCourseGrades", includeInCourseGrades));
          }
        };

    return rval;
  }

  /**
   * Helper to create a listview for what override schemas need to be shown (copied/modified from
   * above)
   *
   * @param markupId wicket markup id
   * @param itemList ist of stuff
   * @return
   */
  private ListView<ProcessedOverrideSchema> makeOverrideListView(
      final String markupId, final List<ProcessedOverrideSchema> overrideList) {

    final ListView<ProcessedOverrideSchema> rval =
        new ListView<ProcessedOverrideSchema>(markupId, overrideList) {
          private static final long serialVersionUID = 1L;

          @Override
          protected void populateItem(final ListItem<ProcessedOverrideSchema> override) {

            final ProcessedOverrideSchema pgo = override.getModelObject();

            final String overrideUid = pgo.getSchemaUid();
            final String overrideName = pgo.getSchemaName();

            override.add(new Label("overrideName", overrideName));
          }
        };

    return rval;
  }
}
