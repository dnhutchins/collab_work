package edu.virginia.content.providers;

import java.util.List;

public class SiteLite extends edu.virginia.content.providers.Site {
  private String currentUserRole;
  private List<SiteProperty> props;
  private String desc;
  private String shortDesc;
  private List<Group> groups;

  public void setSiteProperties(List<SiteProperty> value) {
    this.props = value;
  }

  public List<SiteProperty> getSiteProperties() {
    return this.props;
  }

  public void setCurrentUserRole(String value) {
    this.currentUserRole = value;
  }

  public String getCurrentUserRole() {
    return this.currentUserRole;
  }

  public void setDescription(String value) {
    this.desc = value;
  }

  public String getDescription() {
    return this.desc;
  }

  public void setShortDescription(String value) {
    this.shortDesc = value;
  }

  public String getShortDescription() {
    return this.shortDesc;
  }

  public void setGroups(List<Group> value) {
    this.groups = value;
  }

  public List<Group> getGroups() {
    return this.groups;
  }
}
