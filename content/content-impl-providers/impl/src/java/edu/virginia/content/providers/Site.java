package edu.virginia.content.providers;

import java.util.Date;

public class Site {
  private String id;
  private String title;
  private String type;
  private String term;
  private User createdBy;
  private Date createdOn;
  private Date modifiedOn;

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

  public void setCreatedOn(Date value) {
    this.createdOn = value;
  }

  public Date getCreatedOn() {
    return this.createdOn;
  }

  public void setModifiedOn(Date value) {
    this.modifiedOn = value;
  }

  public Date getModifiedOn() {
    return this.modifiedOn;
  }
}
