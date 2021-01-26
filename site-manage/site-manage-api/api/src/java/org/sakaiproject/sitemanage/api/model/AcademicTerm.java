package org.sakaiproject.sitemanage.api.model;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@ToString
public class AcademicTerm {

  @Getter @Setter private String id;

  @Getter @Setter private String name;

  @Getter @Setter private boolean active;
}
