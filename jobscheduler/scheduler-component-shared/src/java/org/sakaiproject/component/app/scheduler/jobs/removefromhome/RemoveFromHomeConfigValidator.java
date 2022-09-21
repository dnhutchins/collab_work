package org.sakaiproject.component.app.scheduler.jobs.removefromhome;

import java.util.regex.*;
import org.sakaiproject.api.app.scheduler.ConfigurableJobPropertyValidationException;
import org.sakaiproject.api.app.scheduler.ConfigurableJobPropertyValidator;

public class RemoveFromHomeConfigValidator implements ConfigurableJobPropertyValidator {
  public void assertValid(String propertyLabel, String value)
      throws ConfigurableJobPropertyValidationException {

    // check tool id (required)
    if (RemoveToolFromHomeSitesJob.TOOL_ID.equals(propertyLabel)) {
      if (value == null || value.trim().length() < 1) {
        throw new ConfigurableJobPropertyValidationException("tool.id.empty");
      }
    }

    // check email address (optional)
    if (RemoveToolFromHomeSitesJob.EMAIL_TO.equals(propertyLabel)) {
      if (value != null && value.trim().length() > 0) {
        final Pattern emailRegex = Pattern.compile("^[^@,]+@[^@,]+\\.[^@,]+$");
        final Matcher emailRegexMatcher = emailRegex.matcher(value.trim());
        if (!emailRegexMatcher.find()) {
          throw new ConfigurableJobPropertyValidationException("email.to.formaterror");
        }
      }
    }

    // progress interval (optional)
    if (RemoveToolFromHomeSitesJob.LOG_INTERVAL.equals(propertyLabel)) {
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
  }
}
