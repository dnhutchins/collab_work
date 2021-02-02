package org.sakaiproject.gradebookng.tool.panels.importExport;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.extensions.ajax.markup.html.modal.ModalWindow;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.ResourceModel;
import org.apache.wicket.model.StringResourceModel;
import org.apache.wicket.spring.injection.annot.SpringBean;
import org.sakaiproject.gradebookng.business.GradebookNgBusinessService;
import org.sakaiproject.gradebookng.business.model.FinalGradeExportStatus;
import org.sakaiproject.gradebookng.tool.component.GbAjaxLink;
import org.sakaiproject.gradebookng.tool.component.GbFeedbackPanel;
import org.sakaiproject.gradebookng.tool.pages.ImportExportPage;
import org.sakaiproject.service.gradebook.shared.CourseGrade;

/** Panel for the export final grades status output */
@Slf4j
public class ExportFinalGradesPanel extends Panel {
  private static final long serialVersionUID = 1L;

  private final ModalWindow window;

  @SpringBean(name = "org.sakaiproject.gradebookng.business.GradebookNgBusinessService")
  protected GradebookNgBusinessService businessService;

  public ExportFinalGradesPanel(final String id, final ModalWindow window) {
    super(id);
    this.window = window;
  }

  @Override
  public void onInitialize() {
    super.onInitialize();

    this.setOutputMarkupId(true);

    final ImportExportPage importExportPage = (ImportExportPage) getPage();

    /*
     * main logic - process the export
     */
    final List<String> rostersToExport = businessService.getRosterEids();
    final Map<String, CourseGrade> courseGrades =
        businessService.getCourseGrades(this.businessService.getGradeableUsers());

    List<String> rostersExported = new ArrayList();
    List<String> rostersFailed = new ArrayList();
    for (String roster : rostersToExport) {
      FinalGradeExportStatus exportStatus = businessService.exportToSis(roster, courseGrades);
      if (exportStatus.isSuccess()) {
        rostersExported.add(businessService.formatRosterDisplay(roster));
      } else {
        // note - a 'false' success state with a 'false' error state simply indicates
        // a permission check failed; no need for output in these cases
        if (exportStatus.isError()) {
          rostersFailed.add(businessService.formatRosterDisplay(roster));
          log.debug("error exporting " + roster);
        }
      }
    }

    if (rostersExported.size() > 0) {
      if (rostersExported.size() == 1) {
        // one-line message
        String successMessage =
            new StringResourceModel(
                    "message.exportfinalgrades.success",
                    null,
                    new Object[] {rostersExported.get(0) + "."})
                .getString();
        success(successMessage);
      } else {
        // multi-line message(s)
        Collections.sort(rostersExported);
        String successMessage =
            new StringResourceModel(
                    "message.exportfinalgrades.success",
                    null,
                    new Object[] {String.valueOf(rostersExported.size()) + " rosters:"})
                .getString();
        success(successMessage);
        for (String exportedRoster : rostersExported) {
          success(" - " + exportedRoster);
        }
      }
    }

    if (rostersFailed.size() > 0) {
      if (rostersFailed.size() == 1) {
        // one-line message
        String errorMessage =
            new StringResourceModel(
                    "message.exportfinalgrades.error",
                    null,
                    new Object[] {rostersFailed.get(0) + "."})
                .getString();
        error(errorMessage);
      } else {
        Collections.sort(rostersFailed);
        String errorMessage =
            new StringResourceModel(
                    "message.exportfinalgrades.error",
                    null,
                    new Object[] {String.valueOf(rostersFailed.size()) + " rosters:"})
                .getString();
        error(errorMessage);
        for (String rosterFailed : rostersFailed) {
          error(" - " + rosterFailed);
        }
      }
    }

    if (rostersExported.size() == 0 && rostersFailed.size() == 0) {
      // show message for no rosters
      error(new ResourceModel("message.exportfinalgrades.norosters").getObject());
    }

    // render feedback panel
    add(new GbFeedbackPanel("feedback"));

    // go to sis button
    final GbAjaxLink goToSis =
        new GbAjaxLink("gotosis") {

          private static final long serialVersionUID = 1L;

          @Override
          public void onClick(final AjaxRequestTarget target) {
            String sisUrl = getString("importExport.exportFinalGrades.sisurl");
            target.appendJavaScript("window.open('" + sisUrl + "')");
            ExportFinalGradesPanel.this.window.close(target);
          }
        };
    add(goToSis);

    // done button
    final GbAjaxLink doneBtn =
        new GbAjaxLink("done") {
          private static final long serialVersionUID = 1L;

          @Override
          public void onClick(final AjaxRequestTarget target) {
            ExportFinalGradesPanel.this.window.close(target);
          }
        };
    // doneBtn.setDefaultFormProcessing(false);
    add(doneBtn);
  }
}
