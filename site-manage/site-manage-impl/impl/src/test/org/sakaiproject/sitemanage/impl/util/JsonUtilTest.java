package org.sakaiproject.sitemanage.impl.util;

import java.util.List;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.sakaiproject.sitemanage.api.model.Asset;
import org.sakaiproject.sitemanage.api.model.Gallery;
import org.sakaiproject.sitemanage.api.model.Testimonial;

public class JsonUtilTest {

  @Before
  public void setUp() {}

  @Test
  public void when_testimonialJsonFragment_then_deserialised() {

    String json =
        "[\n"
            + "      {\n"
            + "        \"headshot\": \"//cdn.example.com/worksite/tools/sakai.announcements/testimonial/headshot.png\",\n"
            + "        \"quote\": \"With Announcements, I’m able to make sure all my students are up-to-date on the latest. Any changes to our schedule and assignments will be sure to reach them.\",\n"
            + "        \"name\": \"Charles Doe\",\n"
            + "        \"department\": \"Economics\"\n"
            + "      }\n"
            + "    ]";

    List<Testimonial> testimonials = JsonUtil.deserialiseList(json, Testimonial.class);
    Assert.assertEquals("Was not deserialised properly", 1, testimonials.size());

    Testimonial testimonial = testimonials.get(0);
    Assert.assertEquals("Not mapped correctly", "Charles Doe", testimonial.getName());
  }

  @Test
  public void when_multipleTestimonialJsonFragment_then_deserialised() {

    String json =
        "[\n"
            + "      {\n"
            + "        \"headshot\": \"//cdn.example.com/worksite/tools/sakai.announcements/testimonial/headshot.png\",\n"
            + "        \"quote\": \"With Announcements, I’m able to make sure all my students are up-to-date on the latest. Any changes to our schedule and assignments will be sure to reach them.\",\n"
            + "        \"name\": \"Charles Doe\",\n"
            + "        \"department\": \"Economics\"\n"
            + "      },\n"
            + "      {\n"
            + "        \"headshot\": \"//cdn.example.com/worksite/tools/sakai.announcements/testimonial/headshot.png\",\n"
            + "        \"quote\": \"With Announcements, I’m able to make sure all my students are up-to-date on the latest. Any changes to our schedule and assignments will be sure to reach them.\",\n"
            + "        \"name\": \"Charles Doe\",\n"
            + "        \"department\": \"Economics\"\n"
            + "      }\n"
            + "    ]";

    List<Testimonial> testimonials = JsonUtil.deserialiseList(json, Testimonial.class);
    Assert.assertEquals("Was not deserialised properly", 2, testimonials.size());
  }

  @Test
  public void when_testimonialJsonFragmentWithRootElement_then_returnsNull() {

    String json =
        "\"testimonials\": [\n"
            + "      {\n"
            + "        \"headshot\": \"//cdn.example.com/worksite/tools/sakai.announcements/testimonial/headshot.png\",\n"
            + "        \"quote\": \"With Announcements, I’m able to make sure all my students are up-to-date on the latest. Any changes to our schedule and assignments will be sure to reach them.\",\n"
            + "        \"name\": \"Charles Doe\",\n"
            + "        \"department\": \"Economics\"\n"
            + "      }\n"
            + "    ]";

    List<Testimonial> testimonials = JsonUtil.deserialiseList(json, Testimonial.class);
    Assert.assertNull("Should be null", testimonials);
  }

  @Test
  public void when_null_then_returnsNull() {
    String json = null;
    List<Testimonial> testimonials = JsonUtil.deserialiseList(json, Testimonial.class);
    Assert.assertNull("Should be null", testimonials);
  }

  @Test
  public void when_blank_then_returnsNull() {
    String json = " ";
    List<Testimonial> testimonials = JsonUtil.deserialiseList(json, Testimonial.class);
    Assert.assertNull("Should be null", testimonials);
  }

  @Test
  public void when_galleryJsonFragment_then_deserialised() {

    String json =
        "[\n"
            + "      {\n"
            + "        \"asset\": {\n"
            + "          \"type\": \"image\",\n"
            + "          \"src\": \"//cdn.example.com/worksite/tools/sakai.announcements/gallery/screenshot-001.jpg\",\n"
            + "          \"height\": 360,\n"
            + "          \"width\": 640\n"
            + "        },\n"
            + "        \"caption\": \"Sed do eiusmod tempor incididunt ut labore et. Lorem ipsum dolor sit amet, consectetur adipisicing elit.\"\n"
            + "      },\n"
            + "      {\n"
            + "        \"asset\": {\n"
            + "          \"type\": \"video\",\n"
            + "          \"poster\": \"//cdn.example.com/worksite/tools/sakai.announcements/gallery/video-poster.jpg\",\n"
            + "          \"height\": 360,\n"
            + "          \"width\": 640,\n"
            + "          \"sources\": [\n"
            + "            {\n"
            + "              \"src\": \"//cdn.example.com/worksite/tools/sakai.announcements/gallery/video.mp4\",\n"
            + "              \"type\": \"video/mp4\"\n"
            + "            }\n"
            + "          ],\n"
            + "          \"track\": {\n"
            + "            \"srclang\": \"en\",\n"
            + "            \"src\": \"//cdn.example.com/worksite/tools/sakai.announcements/gallery/captions.vtt\"\n"
            + "          }\n"
            + "        },\n"
            + "        \"caption\": \"Dolor sit amet, consectetur adipisicing elit, sed do eiusmod tempor incididunt ut labore et.\"\n"
            + "      }\n"
            + "    ]";

    json =
        "[{\"asset\":{\"type\":\"image\",\"src\":\"/access/content/public/sitebuilder/sakai.announcements/announcements-individualannouncementview.png\",\"height\":480,\"width\":640},\"caption\":\"\"},{\"asset\":{\"type\":\"image\",\"src\":\"/access/content/public/sitebuilder/sakai.announcements/announcements-instructorview.png\",\"height\":480,\"width\":640},\"caption\":\"\"}]";

    List<Gallery> gallery = JsonUtil.deserialiseList(json, Gallery.class);
    Assert.assertEquals("Was not deserialised properly", 2, gallery.size());

    Gallery galleryItem = gallery.get(0);
    Assert.assertNotNull("Gallery not mapped correctly", galleryItem.getCaption());

    Asset galleryAsset = galleryItem.getAsset();
    Assert.assertNotNull("Asset not mapped correctly", galleryAsset.getType());
  }

  @Test
  public void when_galleryJsonFragment_then_nestedObjectsDeserialised() {

    String json =
        "[\n"
            + "      {\n"
            + "        \"asset\": {\n"
            + "          \"type\": \"video\",\n"
            + "          \"poster\": \"//cdn.example.com/worksite/tools/sakai.announcements/gallery/video-poster.jpg\",\n"
            + "          \"height\": 360,\n"
            + "          \"width\": 640,\n"
            + "          \"sources\": [\n"
            + "            {\n"
            + "              \"src\": \"//cdn.example.com/worksite/tools/sakai.announcements/gallery/video.mp4\",\n"
            + "              \"type\": \"video/mp4\"\n"
            + "            }\n"
            + "          ],\n"
            + "          \"track\": {\n"
            + "            \"srclang\": \"en\",\n"
            + "            \"src\": \"//cdn.example.com/worksite/tools/sakai.announcements/gallery/captions.vtt\"\n"
            + "          }\n"
            + "        }\n"
            + "      }\n"
            + "    ]";

    List<Gallery> gallery = JsonUtil.deserialiseList(json, Gallery.class);

    Gallery galleryItem = gallery.get(0);

    Assert.assertNotNull("Not mapped correctly", galleryItem.getAsset().getSources());
    Assert.assertNotNull("Not mapped correctly", galleryItem.getAsset().getTrack());
  }

  @Test
  public void when_galleryJsonFragmentMissingCaption_then_deserialised() {

    String json =
        "[\n"
            + "      {\n"
            + "        \"asset\": {\n"
            + "          \"type\": \"image\",\n"
            + "          \"src\": \"//cdn.example.com/worksite/tools/sakai.announcements/gallery/screenshot-001.jpg\",\n"
            + "          \"height\": 360,\n"
            + "          \"width\": 640\n"
            + "        }\n"
            + "      }\n"
            + "    ]";

    List<Gallery> gallery = JsonUtil.deserialiseList(json, Gallery.class);
    Assert.assertEquals("Was not deserialised properly", 1, gallery.size());
  }
}
