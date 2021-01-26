package org.sakaiproject.sitemanage.api.model;

import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.sakaiproject.sitemanage.api.type.GuideQuestionType;

@ToString
public class GuideQuestion {

  @Getter @Setter private String id;

  @Getter @Setter private String prompt;

  @Getter @Setter private GuideQuestionType type;

  @Getter @Setter private boolean required;

  @Getter @Setter private List<Response> responses;

  @ToString
  public static class Response {

    /** answer id */
    @Getter @Setter private String id;

    /** answer value */
    @Getter @Setter private String value;

    /** answer text */
    @Getter @Setter private String text;
  }
}
