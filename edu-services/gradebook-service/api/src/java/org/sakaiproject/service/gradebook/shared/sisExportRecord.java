package org.sakaiproject.service.gradebook.shared;

public class sisExportRecord {

  private String name = null;
  private String grade = null;
  private String eid = null;

  public sisExportRecord(String n, String g, String e) {
    this.name = n;
    this.grade = g;
    this.eid = e;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getGrade() {
    return grade;
  }

  public void setGrade(String grade) {
    this.grade = grade;
  }

  public String getEid() {
    return eid;
  }

  public void setEid(String eid) {
    this.eid = eid;
  }
}
