package org.sakaiproject.tool.assessment.ui.listener.author;

import java.text.DateFormat;
import java.text.MessageFormat;
import java.text.SimpleDateFormat;
import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import org.apache.commons.lang3.StringUtils;
import org.sakaiproject.tool.assessment.ui.bean.author.AbstractAssessmentSettingsBean;
import org.sakaiproject.tool.assessment.ui.listener.util.ContextUtil;
import org.sakaiproject.util.ResourceLoader;

public abstract class AbstractSaveAssessmentSettingsListener {

  /**
   * Validate the settings that are saved for the assessment
   *
   * @param context the FacesContext to add errors to if needed
   * @param assessmentSettings the settings bean to validate
   * @return true if the settings are valid, false if not
   */
  public boolean validateSettings(
      FacesContext context, AbstractAssessmentSettingsBean assessmentSettings) {
    boolean success = true;
    // check feedback - if at specific time then time should be defined.
    if ((assessmentSettings.getFeedbackDelivery()).equals("2")) {
      if (StringUtils.isBlank(assessmentSettings.getFeedbackDateString())) {
        success = false;
        String date_err =
            ContextUtil.getLocalizedString(
                "org.sakaiproject.tool.assessment.bundle.AssessmentSettingsMessages", "date_error");
        context.addMessage(null, new FacesMessage(date_err));
      } else if (StringUtils.isNotBlank(assessmentSettings.getFeedbackEndDateString())
          && assessmentSettings.getFeedbackDate().after(assessmentSettings.getFeedbackEndDate())) {
        String feedbackDateErr =
            ContextUtil.getLocalizedString(
                "org.sakaiproject.tool.assessment.bundle.GeneralMessages",
                "invalid_feedback_ranges");
        context.addMessage(null, new FacesMessage(feedbackDateErr));
        success = false;
      } else if (assessmentSettings.getFinalSubmissionDeadline() == null) {
        String feedbackDateErr =
            ContextUtil.getLocalizedString(
                "org.sakaiproject.tool.assessment.bundle.AssessmentSettingsMessages",
                "retract_required_with_feedback");
        context.addMessage(null, new FacesMessage(feedbackDateErr));
        success = false;
      } else if (!assessmentSettings.getIsFeedbackAfterLatest()) {
        String feedbackDateErr =
            ContextUtil.getLocalizedString(
                "org.sakaiproject.tool.assessment.bundle.GeneralMessages",
                "invalid_feedback_too_soon");
        DateFormat displayFormat =
            new SimpleDateFormat(
                ContextUtil.getLocalizedString(
                    "org.sakaiproject.tool.assessment.bundle.GeneralMessages",
                    "output_data_picker"),
                new ResourceLoader().getLocale());
        feedbackDateErr =
            MessageFormat.format(
                feedbackDateErr,
                displayFormat.format(assessmentSettings.getLatestSubmissionDate()));
        context.addMessage(null, new FacesMessage(feedbackDateErr));
        success = false;
      }

      if (!assessmentSettings.isValidFeedbackDate()) {
        String feedbackDateErr =
            ContextUtil.getLocalizedString(
                "org.sakaiproject.tool.assessment.bundle.GeneralMessages", "invalid_feedback_date");
        context.addMessage(null, new FacesMessage(feedbackDateErr));
        success = false;
      }
    }
    return success;
  }
}
