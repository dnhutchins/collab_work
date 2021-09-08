package org.sakaiproject.sitemanage.api;

public class SiteManageConstants {

  public static final String SAK_PROP_IMPORT_NOTIFICATION = "site.setup.import.notification";
  public static final String SITE_INFO_TOOL_ID = "sakai.iframe.site";
  public static final String RESOURCES_TOOL_ID = "sakai.resources";

  // Site Info tool id
  public static final String TOOL_ID_SITEINFO = "sakai.siteinfo";

  // Site Groups tool id
  public static final String TOOL_ID_SITEGROUPS = "sakai.siteinfo.groups";
  public static final String TOOL_NAME_SITEGROUPS = "Groups (members will not be included)";

  private SiteManageConstants() {
    throw new RuntimeException(this.getClass().getCanonicalName() + " is not to be instantiated");
  }
}
