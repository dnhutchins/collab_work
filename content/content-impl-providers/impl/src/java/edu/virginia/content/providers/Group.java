package edu.virginia.content.providers;

public class Group {
  private String id;
  private String description;
  private String title;

  public void setId(String value) {
    this.id = value;
  }

  public String getId() {
    return this.id;
  }

  public void setDescription(String value) {
    this.description = value;
  }

  public String getDescription() {
    return this.description;
  }

  public void setTitle(String value) {
    this.title = value;
  }

  public String getTitle() {
    return this.title;
  }
}
