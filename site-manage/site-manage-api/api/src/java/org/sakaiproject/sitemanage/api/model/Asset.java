package org.sakaiproject.sitemanage.api.model;

import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.sakaiproject.sitemanage.api.type.AssetType;

/** Describes a media asset in a gallery */
public class Asset {

  /** Type of asset */
  @Getter @Setter private AssetType type;

  /** A URL for the image, video or iframe embed */
  @Getter @Setter private String src;

  /** Image only. Alternate text for the image */
  @Getter @Setter private String alt;

  /** The height of the asset */
  @Getter @Setter private int height;

  /** The width of the asset */
  @Getter @Setter private int width;

  /** Video only. A URL for an image to be displayed while the video loads */
  @Getter @Setter private String poster;

  /**
   * If no src property is included, the video will use this array of objects, each object
   * containing two properties (src and type) corresponding to the attributes of an HTML source tag.
   *
   * @see https://developer.mozilla.org/en-US/docs/Web/HTML/Element/source
   */
  @Getter @Setter private List<Source> sources;

  /**
   * Video only. Contains two properties (srclang and src) corresponding to the attributes of an
   * HTML track tag.
   *
   * @see https://developer.mozilla.org/en-US/docs/Web/HTML/Element/track
   */
  @Getter @Setter private Track track;

  /**
   * Embed only. These properties will be converted to iframe attributes. src, height, and width
   * properties will be overridden by the asset parameters.
   */
  @Getter @Setter private Map<String, Object> attributes;

  @ToString
  public static class Source {

    /** URL */
    @Getter @Setter private String src;

    /** MIME type, eg video/mp4 */
    @Getter @Setter private String type;
  }

  @ToString
  public static class Track {

    /** Language of the track text data */
    @Getter @Setter private String srclang;

    /** URL (.vtt) */
    @Getter @Setter private String src;
  }
}
