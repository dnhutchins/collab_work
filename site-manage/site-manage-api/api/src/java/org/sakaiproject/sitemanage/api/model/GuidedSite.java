package org.sakaiproject.sitemanage.api.model;

import java.util.LinkedHashMap;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * Extension of site that includes the responses from the guide question set to be used for creating
 * recommendations
 */
@ToString(callSuper = true)
public class GuidedSite extends Site {

  /**
   * Stores a map of question id to response id. Response could be a single id in the case of a
   * radio button type question, or a list of ids in the case of a checkbox type question. All ids
   * are (currently) treated as strings.
   *
   * @see {@link GuideQuestion}
   */
  @Getter @Setter private LinkedHashMap<String, Object> guideSelections;
}
