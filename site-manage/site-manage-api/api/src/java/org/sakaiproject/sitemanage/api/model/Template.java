package org.sakaiproject.sitemanage.api.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;
import java.util.Comparator;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@ToString
public class Template {

  public static final String SITE_PROPERTY_GALLERY = "template-gallery";
  public static final String SITE_PROPERTY_TESTIMONIALS = "template-testimonials";
  public static final String SITE_PROPERTY_ICON = "template-icon";

  public static final Comparator<Template> BY_TEMPLATE_NAME =
      Comparator.comparing(Template::getName);
  public static final Comparator<Template> BY_TEMPLATE_POPULARITY =
      Comparator.comparing(Template::getPopularity);

  /** Unique template identifier */
  @Getter @Setter private String id;

  /** Template name */
  @Getter @Setter private String name;

  /** Template description */
  @Getter @Setter private String description;

  /** Longer description of a template (may include HTML) */
  @Getter
  @Setter
  @JsonProperty("description-long")
  private String longDescription;

  /** Popularity score for the template, out of 100 * */
  @Getter @Setter private int popularity;

  /** Font Awesome icon class name * */
  @Getter @Setter private String icon;

  @Getter
  @Setter
  @JsonView(ItemView.Single.class)
  private List<Gallery> gallery;

  @Getter
  @Setter
  @JsonView(ItemView.Single.class)
  private List<Testimonial> testimonials;
}
