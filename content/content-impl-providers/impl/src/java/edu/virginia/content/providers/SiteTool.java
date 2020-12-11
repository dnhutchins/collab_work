package edu.virginia.content.providers;

public class SiteTool {
  private String placementContext;
  private String placementId;
  private String toolId;
  private String title;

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

  public void setPlacementContext(String value) {
    this.placementContext = value;
  }

  public String getPlacementContext() {
    return this.placementContext;
  }

  public void setPlacementId(String value) {
    this.placementId = value;
  }

  public String getPlacementId() {
    return this.placementId;
  }
}
