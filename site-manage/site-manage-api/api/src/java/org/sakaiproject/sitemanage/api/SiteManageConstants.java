package org.sakaiproject.sitemanage.api;

public class SiteManageConstants {

  public static final String SAK_PROP_IMPORT_NOTIFICATION = "site.setup.import.notification";
  public static final String SITE_INFO_TOOL_ID = "sakai.iframe.site";
  public static final String RESOURCES_TOOL_ID = "sakai.resources";

  // Site Info tool id
  public static final String TOOL_ID_SITEINFO = "sakai.siteinfo";

  // Site Groups tool id, note this is not a real tool, but rather a placeholder
  // to let us import site groups found in SiteInfo
  public static final String TOOL_ID_SITEGROUPS = "sakai.siteinfo.groups";

  private SiteManageConstants() {
    throw new RuntimeException(this.getClass().getCanonicalName() + " is not to be instantiated");
  }
}
