package org.sakaiproject.component.app.scheduler.jobs.addtohome;

import java.util.regex.*;
import org.sakaiproject.api.app.scheduler.ConfigurableJobPropertyValidationException;
import org.sakaiproject.api.app.scheduler.ConfigurableJobPropertyValidator;

public class AddToHomeConfigValidator implements ConfigurableJobPropertyValidator {
  public void assertValid(String propertyLabel, String value)
      throws ConfigurableJobPropertyValidationException {

    // check tool id (required)
    if (AddToolToHomeSitesJob.TOOL_ID.equals(propertyLabel)) {
      if (value == null || value.trim().length() < 1) {
        throw new ConfigurableJobPropertyValidationException("tool.id.empty");
      }
    }

    // check page title (required)
    if (AddToolToHomeSitesJob.PAGE_TITLE.equals(propertyLabel)) {
      if (value == null || value.trim().length() < 1) {
        throw new ConfigurableJobPropertyValidationException("page.title.empty");
      }
    }

    // check email address (optional)
    if (AddToolToHomeSitesJob.EMAIL_TO.equals(propertyLabel)) {
      if (value != null && value.trim().length() > 0) {
        final Pattern emailRegex = Pattern.compile("^[^@,]+@[^@,]+\\.[^@,]+$");
        final Matcher emailRegexMatcher = emailRegex.matcher(value.trim());
        if (!emailRegexMatcher.find()) {
          throw new ConfigurableJobPropertyValidationException("email.to.formaterror");
        }
      }
    }

    // progress interval (optional)
    if (AddToolToHomeSitesJob.LOG_INTERVAL.equals(propertyLabel)) {
      if (value != null && value.trim().length() > 0) {
        try {
          int interval = Integer.parseInt(value);
          if (interval <= 0) {
            throw new ConfigurableJobPropertyValidationException("log.interval.badvalue");
          }
        } catch (Exception e) {
          throw new ConfigurableJobPropertyValidationException("log.interval.badformat");
        }
      }
    }

    // check remove duplicates flag
    if (AddToolToHomeSitesJob.REMOVE_DUPLICATES.equals(propertyLabel)) {
      if (value == null || (!value.trim().equals("true") && !value.trim().equals("false"))) {
        throw new ConfigurableJobPropertyValidationException("remove.duplicates.invalid");
      }
    }
  }
}
