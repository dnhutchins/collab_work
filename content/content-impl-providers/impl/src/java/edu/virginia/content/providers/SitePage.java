package edu.virginia.content.providers;

import java.util.List;

public class SitePage {
  private String id;
  private String title;
  private List<SiteTool> siteTools;

  public void setId(String value) {
    this.id = value;
  }

  public String getId() {
    return this.id;
  }

  public void setTitle(String value) {
    this.title = value;
  }

  public String getTitle() {
    return this.title;
  }

  public void setSiteTools(List<SiteTool> value) {
    this.siteTools = value;
  }

  public List<SiteTool> getSiteTools() {
    return this.siteTools;
  }
}
