package org.sakaiproject.sitemanage.api.model;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@ToString
public class SiteType {

  @Getter @Setter private String id;

  @Getter @Setter private String name;

  @Getter @Setter private String description;

  /** Whether a site type is a course site type */
  @Getter @Setter private boolean course;
}
