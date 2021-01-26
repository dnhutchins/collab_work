package org.sakaiproject.sitemanage.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@NoArgsConstructor
@ToString
public class ToolFamily {

  @Getter @Setter private int id;

  @Getter @Setter private String name;

  @Getter @Setter private String icon;

  @Getter @Setter private String grouping;

  @Getter @Setter private String[] tools;
}
