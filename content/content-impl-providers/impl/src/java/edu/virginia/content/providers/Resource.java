package edu.virginia.content.providers;

import java.net.URLEncoder;
import java.util.Date;
import java.util.List;

public class Resource {
  private String name;
  private String id;
  private String site;
  private String url;
  private String type;
  private String copyright;
  private Date creationDate;
  private Date modifiedDate;
  private String creator;
  private String modifiedBy;
  private String size;
  private List<Resource> children;

  public void setName(String name) {
    this.name = name;
  }

  public String getName() {
    return name;
  }

  public void setId(String id) {
    this.id = id;
  }

  public String getId() {
    try {
      return URLEncoder.encode(id, "UTF-8");
    } catch (Exception e) {
      return null;
    }
  }

  public void setSite(String site) {
    this.site = site;
  }

  public String getSite() {
    return site;
  }

  public void setUrl(String url) {
    this.url = url;
  }

  public String getUrl() {
    return url;
  }

  public void setType(String type) {
    this.type = type;
  }

  public String getType() {
    return type;
  }

  public void setCopyright(String value) {
    this.copyright = value;
  }

  public String getCopyright() {
    return this.copyright;
  }

  public void setCreationDate(Date creationDate) {
    this.creationDate = creationDate;
  }

  public Date getCreationDate() {
    return creationDate;
  }

  public void setModifiedDate(Date modifiedDate) {
    this.modifiedDate = modifiedDate;
  }

  public Date getModifiedDate() {
    return modifiedDate;
  }

  public void setCreator(String creator) {
    this.creator = creator;
  }

  public String getCreator() {
    return creator;
  }

  public void setModifiedBy(String value) {
    this.modifiedBy = value;
  }

  public String getModifiedBy() {
    return this.modifiedBy;
  }

  public void setSize(String size) {
    this.size = size;
  }

  public String getSize() {
    return size;
  }

  public void setChildren(List<Resource> children) {
    this.children = children;
  }

  public List<Resource> getChildren() {
    return children;
  }
}
