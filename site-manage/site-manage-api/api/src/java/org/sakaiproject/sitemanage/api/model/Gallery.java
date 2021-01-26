package org.sakaiproject.sitemanage.api.model;

import lombok.Getter;
import lombok.Setter;

public class Gallery {

  /** Describes a media asset in a gallery */
  @Getter @Setter private Asset asset;

  /** A caption describing the media asset */
  @Getter @Setter private String caption;
}
