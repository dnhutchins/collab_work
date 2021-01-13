package org.sakaiproject.gradebookng.tool.panels.importExport;

import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.extensions.ajax.markup.html.modal.ModalWindow;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.ResourceModel;
import org.apache.wicket.model.StringResourceModel;
import org.apache.wicket.spring.injection.annot.SpringBean;
import org.sakaiproject.gradebookng.business.GradebookNgBusinessService;
import org.sakaiproject.gradebookng.tool.component.GbAjaxLink;
import org.sakaiproject.gradebookng.tool.component.GbFeedbackPanel;
import org.sakaiproject.gradebookng.tool.pages.ImportExportPage;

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
    final List<String> rostersToExport = businessService.getEnrollmentSetEids();
    final List<String> studentUids = businessService.getGradeableUsers();

    boolean totalSuccess = true;
    List<String> rostersExported = new ArrayList();
    for (String roster : rostersToExport) {
      // check instructor status in CM
      if (businessService.isWaitlistRoster(roster)
          || (!businessService.currentUserFinalExportPermission(roster))) {
        // no permission? waitlist? skip it
        continue;
      }
      boolean success = businessService.exportToSis(roster, studentUids);
      if (success) {
        rostersExported.add(businessService.formatRosterDisplay(roster));
      } else {
        totalSuccess = false;
        log.debug("error exporting " + roster);
        error(new ResourceModel("message.exportfinalgrades.error").getObject());
      }
    }

    if (totalSuccess) {
      if (rostersExported.size() > 0) {
        // relay success message(s)
        for (String exportedRoster : rostersExported) {
          String successMessage =
              new StringResourceModel(
                      "message.exportfinalgrades.success", null, new Object[] {exportedRoster})
                  .getString();
          success(successMessage);
        }

      } else {
        // show message for no rosters
        error(new ResourceModel("message.exportfinalgrades.norosters").getObject());
      }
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
