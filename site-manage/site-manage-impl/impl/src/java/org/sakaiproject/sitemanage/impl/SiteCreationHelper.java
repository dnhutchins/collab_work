package org.sakaiproject.sitemanage.impl;

import java.util.Map;
import org.sakaiproject.site.api.Site;

public interface SiteCreationHelper {

  /**
   * Updates links in the site information to point to the new site. It uses the {@link
   * LinkMigrationHelper} service to migrate the links to the new site.
   *
   * @param transversalMap the map of tools
   * @param site the new site where links should be updated
   */
  public void updateSiteInfoToolEntityReferences(Map<String, String> transversalMap, Site site);

  public Map<String, String> getDirectToolUrlEntityReferences(
      String toolId, String fromSiteId, String toSiteId);

  /**
   * Updates the references to entities that have been copied.
   *
   * @param toolId the tool continaing references to be updated
   * @param toContext the context (site) related to the references that will be updated
   * @param transversalMap Map containing new references -> old references
   * @param site the new site
   */
  public void updateEntityReferences(
      String toolId, String toContext, Map<String, String> transversalMap, Site site);

  /**
   * Save a site
   *
   * @param site the site to save
   */
  public void saveSite(Site site);
}
