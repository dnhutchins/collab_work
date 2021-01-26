package org.sakaiproject.sitemanage.api.model;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@ToString
public class Testimonial {

  /** A URL for a headshot image of the person giving the testimonial */
  @Getter @Setter private String headshot;

  /** The testimonial quote, describing benefits and/or potential usage */
  @Getter @Setter private String quote;

  /** The name of the person giving the testimonial */
  @Getter @Setter private String name;

  /** The academic department or similar information about the person giving the testimonial */
  @Getter @Setter private String department;
}
