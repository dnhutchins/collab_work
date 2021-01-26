package org.sakaiproject.sitemanage.api.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;
import java.util.Comparator;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@ToString
public class Tool {

  public static final Comparator<Tool> BY_TOOL_NAME =
      Comparator.comparing(Tool::getName, String::compareToIgnoreCase);
  public static final Comparator<Tool> BY_TOOL_POPULARITY =
      Comparator.comparing(Tool::getPopularity);

  @Getter @Setter private String id;

  /** Name that will appear as identifier for users */
  @Getter @Setter private String name;

  /** Additional information, specifying alternate names or underlying tools */
  @Getter @Setter private String subname;

  /** Description that will be shown to users */
  @Getter @Setter private String description;

  /** Longer description of a tool */
  @Getter
  @Setter
  @JsonProperty("description-long")
  private String longDescription;

  /** Relative popularity of a tool (score out of 100) */
  @Getter @Setter private int popularity;

  /** Font Awesome icon name */
  @Getter @Setter private String icon;

  /** Whether a tool should be included in a site by default */
  @Getter @Setter private boolean core;

  /** Whether a tool must be included in a site */
  @Getter @Setter private boolean required;

  /** Tool families to which a tool belongs (array of family IDs) */
  @Getter @Setter private List<Integer> families;

  /**
   * A list of objects representing personal testimonials, each describing the tool’s benefits and
   * how the tool could be used.
   */
  @JsonView(ItemView.Single.class)
  @Getter
  @Setter
  private List<Testimonial> testimonials;

  /** A list of objects representing assets (image or video) to be displayed in the gallery. */
  @JsonView(ItemView.Single.class)
  @Getter
  @Setter
  private List<Gallery> gallery;
}
