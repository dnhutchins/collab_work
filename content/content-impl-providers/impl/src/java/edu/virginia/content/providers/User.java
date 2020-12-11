package edu.virginia.content.providers;

public class User {

  private String userId;
  private String userName;
  private String userEmail;

  public void setUserId(String value) {
    this.userId = value;
  }

  public String getUserId() {
    return this.userId;
  }

  public void setUserName(String value) {
    this.userName = value;
  }

  public String getUserName() {
    return this.userName;
  }

  public void setUserEmail(String value) {
    this.userEmail = value;
  }

  public String getUserEmail() {
    return this.userEmail;
  }
}
