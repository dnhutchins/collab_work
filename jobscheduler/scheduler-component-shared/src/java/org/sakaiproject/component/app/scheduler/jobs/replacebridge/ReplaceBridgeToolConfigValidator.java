package org.sakaiproject.component.app.scheduler.jobs.replacebridge;

import org.sakaiproject.api.app.scheduler.ConfigurableJobPropertyValidationException;
import org.sakaiproject.api.app.scheduler.ConfigurableJobPropertyValidator;

public class ReplaceBridgeToolConfigValidator implements ConfigurableJobPropertyValidator {
  public void assertValid(String propertyLabel, String value)
      throws ConfigurableJobPropertyValidationException {
    // check tool id (required)
    if (ReplaceBridgeTool.TOOL_ID.equals(propertyLabel)) {
      if (value == null || value.trim().length() < 1) {
        throw new ConfigurableJobPropertyValidationException("tool.id.empty");
      }
    }
    // check LTI tool id (required)
    if (ReplaceBridgeTool.LTI_TOOL_ID.equals(propertyLabel)) {
      if (value == null || value.trim().length() < 1) {
        throw new ConfigurableJobPropertyValidationException("lti.tool.id.empty");
      }
    }
  }
}
