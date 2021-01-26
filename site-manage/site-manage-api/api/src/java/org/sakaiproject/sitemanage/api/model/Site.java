package org.sakaiproject.sitemanage.api.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.sakaiproject.sitemanage.api.type.CreationType;

@ToString
public class Site {

  @Getter @Setter private String id;

  /** Site creator computing ID */
  @Getter @Setter private String creator;

  /** Site type (“course” or “collaboration”) */
  @Getter @Setter private String type;

  /** Site name */
  @Getter @Setter private String name;

  /** Term ID */
  @Getter @Setter private String term;

  /** Array of roster IDs */
  @Getter @Setter private Set<String> rosters;

  /** Tools used (array of tool IDs, in tool menu order) */
  @Getter @Setter private Set<String> tools;

  /** Whether a site is published (published if true; unpublished if false) */
  @Getter @Setter private boolean published;

  /** Information about how a site was created */
  @Getter @Setter private CreationInfo creationInfo;

  /** Info about the site creation method */
  @ToString
  public static class CreationInfo {

    public static final String TYPE_PROPERTY = "creationType";
    public static final String TEMPLATE_PROPERTY = "fromTemplate";

    /** How a site was created (“guide”, “scratch”, “template”, “copy”) */
    @Getter @Setter private CreationType method;

    /**
     * Template ID if a site was created by template; duplicated site ID if a site was created from
     * existing site
     */
    @Getter
    @Setter
    @JsonProperty("id")
    private String templateId;
  }
}
