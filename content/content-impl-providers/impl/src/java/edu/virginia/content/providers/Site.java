package edu.virginia.content.providers;

public class Site {
  private String id;
  private String title;
  private String type;
  private String term;
  private User createdBy;

  public void setSiteId(String value) {
    this.id = value;
  }

  public String getSiteId() {
    return this.id;
  }

  public void setTitle(String value) {
    this.title = value;
  }

  public String getTitle() {
    return this.title;
  }

  public void setType(String value) {
    this.type = value;
  }

  public String getType() {
    return this.type;
  }

  public void setTerm(String value) {
    this.term = value;
  }

  public String getTerm() {
    return this.term;
  }

  public void setCreatedBy(User value) {
    this.createdBy = value;
  }

  public User getCreatedBy() {
    return this.createdBy;
  }
}
