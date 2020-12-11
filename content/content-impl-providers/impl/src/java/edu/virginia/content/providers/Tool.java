package edu.virginia.content.providers;

import java.util.HashSet;
import java.util.List;

public class Tool {

  private String toolId;
  private String title;
  private List<Site> sites;

  HashSet<String> siteIds = new HashSet<String>();

  public void setToolId(String value) {
    this.toolId = value;
  }

  public String getToolId() {
    return this.toolId;
  }

  public void setTitle(String value) {
    this.title = value;
  }

  public String getTitle() {
    return this.title;
  }

  public void setSites(List<Site> value) {
    this.sites = value;
  }

  public List<Site> getSites() {
    return this.sites;
  }
}
