/** added by UVa for multi-roster course grade displays */
package org.sakaiproject.gradebookng.tool.actions;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.Serializable;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.sakaiproject.gradebookng.tool.model.GradebookUiSettings;
import org.sakaiproject.gradebookng.tool.pages.GradebookPage;

public class ToggleCourseGradeSchema extends InjectableAction implements Serializable {

  private static final long serialVersionUID = 1L;

  public ToggleCourseGradeSchema() {}

  @Override
  public ActionResponse handleEvent(final JsonNode params, final AjaxRequestTarget target) {
    final GradebookPage gradebookPage = (GradebookPage) target.getPage();

    // get current settings
    final GradebookUiSettings settings = gradebookPage.getUiSettings();
    final Boolean currentSetting = settings.getShowGradingSchema();

    // toggle it
    final Boolean nextSetting = !currentSetting;

    // set it
    settings.setShowGradingSchema(nextSetting);

    // save settings
    gradebookPage.setUiSettings(settings);

    // refresh the page
    target.appendJavaScript("location.reload();");

    return new EmptyOkResponse();
  }
}
