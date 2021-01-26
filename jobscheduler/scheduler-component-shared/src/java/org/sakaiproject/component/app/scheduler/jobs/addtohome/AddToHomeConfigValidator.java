package org.sakaiproject.component.app.scheduler.jobs.addtohome;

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
      if (value != null
          && value.trim().length() > 0
          && !(value.contains("@") && value.contains("."))) {
        throw new ConfigurableJobPropertyValidationException("email.to.formaterror");
      }
    }
  }
}
