/**
 * Copyright (c) 2005-2020 The Apereo Foundation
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
package org.sakaiproject.tool.assessment.util;

import java.text.MessageFormat;
import java.util.Date;
import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import javax.faces.model.SelectItem;
import org.apache.commons.lang3.StringUtils;
import org.sakaiproject.component.cover.ServerConfigurationService;
import org.sakaiproject.tool.assessment.data.dao.assessment.ExtendedTime;
import org.sakaiproject.tool.assessment.data.ifc.assessment.AssessmentAccessControlIfc;
import org.sakaiproject.tool.assessment.data.ifc.assessment.AssessmentFeedbackIfc;
import org.sakaiproject.tool.assessment.ui.bean.author.AbstractAssessmentSettingsBean;
import org.sakaiproject.tool.assessment.ui.bean.author.AssessmentSettingsBean;
import org.sakaiproject.tool.assessment.ui.bean.author.PublishedAssessmentSettingsBean;
import org.sakaiproject.tool.assessment.ui.listener.util.ContextUtil;

/**
 * Centralized extended time validator: - name or group must be supplied - due date can't be before
 * start date - due date can't be in the past - retract date can't be before now, or before start
 * date - retract date can't be before due date; auto pushed to due date - due date can't be the
 * same as start date - open window can't be less than time limit
 *
 * @author bjones86
 */
public class ExtendedTimeValidator {
  public static final String ERROR_KEY_USER_OR_GROUP_NOT_SET = "extended_time_user_and_group_set";
  public static final String ERROR_KEY_DUE_BEFORE_START =
      "extended_time_due_earlier_than_available";
  public static final String ERROR_KEY_RETRACT_BEFORE_START =
      "extended_time_retract_earlier_than_available";
  public static final String ERROR_KEY_RETRACT_BEFORE_DUE =
      "extended_time_retract_earlier_than_due";
  public static final String ERROR_KEY_RETRACT_BEFORE_NOW =
      "extended_time_retract_earlier_than_now";
  public static final String ERROR_KEY_DUE_SAME_AS_START = "extended_time_due_same_as_available";
  public static final String ERROR_KEY_TIME_LIMIT_NOT_SET = "extended_time_time_limit_not_set";
  public static final String ERROR_KEY_OPEN_WINDOW_LESS_THAN_LIMIT =
      "extended_time_open_window_less_than_time_limit";
  public static final String ERROR_KEY_USER_SUBSTRING = "extended_time_error_user";
  public static final String ERROR_KEY_GROUP_SUBSTRING = "extended_time_error_group";
  public static final String ERROR_KEY_DUE_NULL_WITH_RETRACT =
      "extended_time_due_null_with_retract_date";
  public static final String ERROR_KEY_RETRACT_AUTO_SUBMIT =
      "extended_time_retract_required_with_auto_submit";
  public static final String ERROR_KEY_RETRACT_FEEDBACK =
      "extended_time_retract_required_with_feedback";

  public static final String MSG_KEY_AND = "extended_time_and";
  public static final String MSG_KEY_DUP_USERS = "extended_time_duplicate_users";
  public static final String MSG_KEY_DUP_GROUPS = "extended_time_duplicate_groups";
  public static final String MSG_KEY_NAME_NOT_FOUND = "extended_time_name_not_found";

  public static final String ASSESSMENT_SETTINGS_BUNDLE =
      "org.sakaiproject.tool.assessment.bundle.AssessmentSettingsMessages";

  /**
   * Validate a single {@link ExtendedTime} entry.
   *
   * @param entry the {@link ExtendedTime} entry to validate
   * @param context The {@link FacesContext}, in case validation errors are generated
   * @param settings The SettingsBean, for quiz settings (either {@link AssessmentSettingsBean} or
   *     {@link PublishedAssessmentSettingsBean})
   * @return true if all entities are valid; false otherwise.
   */
  public static boolean validateEntry(
      ExtendedTime entry, FacesContext context, AbstractAssessmentSettingsBean settings) {
    boolean valid = true;
    String user = entry.getUser();
    String group = entry.getGroup();
    Date startDate = entry.getStartDate();
    Date dueDate = entry.getDueDate();
    String lateHandling = entry.getLateHandling();

    if (startDate == null) {
      startDate = settings.getStartDate();
      entry.setStartDate(startDate);
    }

    // Name & group validation
    if (StringUtils.isBlank(user) && StringUtils.isBlank(group)) {
      addError(ERROR_KEY_USER_OR_GROUP_NOT_SET, entry, context, settings);
      valid = false;
    }

    // Due date can't be before start date
    if (dueDate != null && dueDate.before(startDate)) {
      addError(ERROR_KEY_DUE_BEFORE_START, entry, context, settings);
      valid = false;
    }

    // If we aren't accepting late entries and there is no retract date, set it to the due date
    if (StringUtils.equals(
        lateHandling, AssessmentAccessControlIfc.NOT_ACCEPT_LATE_SUBMISSION.toString())) {
      entry.setRetractDate(dueDate);
    }

    // if auto-submit is enabled, make sure late submission date is set
    final boolean autoSubmitEnabled =
        ServerConfigurationService.getBoolean("samigo.autoSubmit.enabled", true);
    if (autoSubmitEnabled && settings.isAutoSubmit()) {
      if (entry.getRetractDate() == null) {
        addError(ERROR_KEY_RETRACT_AUTO_SUBMIT, entry, context, settings);
        valid = false;
      }
    }

    if (AssessmentFeedbackIfc.FEEDBACK_BY_DATE.toString().equals(settings.getFeedbackDelivery())
        && entry.getRetractDate() == null) {
      addError(ERROR_KEY_RETRACT_FEEDBACK, entry, context, settings);
      valid = false;
    }

    if (StringUtils.equals(
        lateHandling, AssessmentAccessControlIfc.ACCEPT_LATE_SUBMISSION.toString())) {
      // Retract date can't be before now, or before start date
      if ((entry.getRetractDate() != null
          && startDate != null
          && entry.getRetractDate().before(startDate))) {
        addError(ERROR_KEY_RETRACT_BEFORE_START, entry, context, settings);
        valid = false;
      }

      if (entry.getRetractDate() != null && entry.getRetractDate().before(new Date())) {
        addError(ERROR_KEY_RETRACT_BEFORE_NOW, entry, context, settings);
        valid = false;
      }

      // if due date is null we cannot have late submissions
      if (entry.getRetractDate() != null && dueDate == null) {
        addError(ERROR_KEY_DUE_NULL_WITH_RETRACT, entry, context, settings);
        valid = false;
      }

      // Retract date can't be before due date; push it to the due date
      if (entry.getRetractDate() != null
          && dueDate != null
          && entry.getRetractDate().before(dueDate)) {
        addError(ERROR_KEY_RETRACT_BEFORE_DUE, entry, context, settings);
        valid = false;
      }
    }

    // Due date can't be the same as start date
    if (dueDate != null && dueDate.equals(startDate)) {
      addError(ERROR_KEY_DUE_SAME_AS_START, entry, context, settings);
      valid = false;
    }

    // If time limit is all zeroes that means the time limit checkbox was checked but time wasn't
    // set
    if (entry.getTimeHours() != null
        && entry.getTimeHours() == 0
        && entry.getTimeMinutes() != null
        && entry.getTimeMinutes() == 0) {
      addError(ERROR_KEY_TIME_LIMIT_NOT_SET, entry, context, settings);
      valid = false;
    }

    // If time limit is set, ensure open window is not less than the time limit
    boolean hasTimer = TimeLimitValidator.hasTimer(entry.getTimeHours(), entry.getTimeMinutes());
    if (hasTimer) {
      Date due = entry.getRetractDate() != null ? entry.getRetractDate() : entry.getDueDate();
      boolean availableLongerThanTimer =
          TimeLimitValidator.availableLongerThanTimer(
              startDate, due, entry.getTimeHours(), entry.getTimeMinutes(), null, null, null);
      if (!availableLongerThanTimer) {
        addError(ERROR_KEY_OPEN_WINDOW_LESS_THAN_LIMIT, entry, context, settings);
        valid = false;
      }
    }

    return valid;
  }

  /**
   * Utility method to add an error message to the {@link FacesContext}
   *
   * @param errorKey the key of the error message to be added
   * @param entry the {@link ExtendedTime} entry
   * @param context the {@link FacesContext}
   */
  public static void addError(
      String errorKey,
      ExtendedTime entry,
      FacesContext context,
      AbstractAssessmentSettingsBean settings) {
    String errorMsg = getError(errorKey, entry, settings);
    context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_WARN, errorMsg, null));
  }

  /**
   * Get an extended time error message for the UI.
   *
   * @param key the key of the extended time error message requested
   * @param entry the {@link ExtendedTime} entry which generated the error
   * @return the error message requested with parameter substitution
   */
  private static String getError(
      String key, ExtendedTime entry, AbstractAssessmentSettingsBean settings) {
    String errorString = ContextUtil.getLocalizedString(ASSESSMENT_SETTINGS_BUNDLE, key);
    String replacement = "";
    String user = getUserName(entry.getUser(), settings.getUsersInSite());
    String group = getGroupName(entry.getGroup(), settings.getGroupsForSite());

    boolean hasUser = false;
    if (StringUtils.isNotBlank(user)) {
      replacement +=
          ContextUtil.getLocalizedString(ASSESSMENT_SETTINGS_BUNDLE, ERROR_KEY_USER_SUBSTRING);
      replacement = MessageFormat.format(replacement, new Object[] {user});
      hasUser = true;
    }
    if (StringUtils.isNotBlank(group)) {
      if (hasUser) {
        replacement +=
            " " + ContextUtil.getLocalizedString(ASSESSMENT_SETTINGS_BUNDLE, MSG_KEY_AND) + " ";
      }

      replacement +=
          ContextUtil.getLocalizedString(ASSESSMENT_SETTINGS_BUNDLE, ERROR_KEY_GROUP_SUBSTRING);
      replacement = MessageFormat.format(replacement, new Object[] {group});
    }

    errorString = MessageFormat.format(errorString, new Object[] {replacement});
    return errorString;
  }

  /**
   * Gets a user name from a user ID and a SettingsBean.
   *
   * @param userId the user ID in question
   * @return the name of the user ID supplied
   * @author Leonardo Canessa<masterbob+github@gmail.com>
   */
  private static String getUserName(String userId, SelectItem[] usersInSite) {
    return getName(userId, usersInSite);
  }

  /**
   * Gets a group name from a group ID and a SettingsBean.
   *
   * @param groupId the group ID in question
   * @return the name of the group ID supplied
   * @author Leonardo Canessa<masterbob+github@gmail.com>
   */
  private static String getGroupName(String groupId, SelectItem[] groupsForSite) {
    return getName(groupId, groupsForSite);
  }

  /**
   * Utility function for {@link #getGroupName(String)} and {@link #getUserName(String)}
   *
   * @param parameter the param to search for in the array of entries
   * @param entries the array of entries to search
   * @return the entry from the array with matches the parameter passed
   * @author Leonardo Canessa<masterbob+github@gmail.com>
   */
  private static String getName(String parameter, SelectItem[] entries) {
    if (parameter == null || parameter.isEmpty()) {
      return "";
    }

    for (SelectItem item : entries) {
      if (item.getValue().equals(parameter)) {
        return item.getLabel();
      }
    }

    return ContextUtil.getLocalizedString(ASSESSMENT_SETTINGS_BUNDLE, MSG_KEY_NAME_NOT_FOUND);
  }
}
