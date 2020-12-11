package edu.virginia.content.providers;

import java.util.List;

public class SiteAdv extends edu.virginia.content.providers.SiteLite {
  private List<SitePage> pages;

  public void setSitePages(List<SitePage> value) {
    this.pages = value;
  }

  public List<SitePage> getSitePages() {
    return this.pages;
  }
}
