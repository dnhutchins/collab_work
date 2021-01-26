package org.sakaiproject.sitemanage.api;

import java.util.Set;

public interface ToolCopyService {

  /**
   * Copy tools and content into the site. <br>
   * The actual copy is handled by a separate thread so that the user's thread is not held up. There
   * can only be one import/copy per site at a given time <br>
   * This essentially calls copyTools in a new thread.
   *
   * @param sourceSiteId source (old) site id
   * @param targetSite destination site
   * @param toolIds the set of toolIds to copy content for
   * @return true if the site was successfully queued by the executor, false if there is already
   *     another import/copy being performed for this site.
   */
  boolean copyToolsAsync(String sourceSiteId, String targetSiteId, Set<String> toolIds);

  /**
   * Copy tool content for the specified tools
   *
   * @param sourceSiteId source (old) site id
   * @param targetSite destination site
   * @param toolIds the set of toolIds to copy content for
   */
  void copyTools(String sourceSiteId, String targetSiteId, Set<String> toolIds);

  /**
   * Contains the actual workflow for tools to be imported and their references to be updated
   *
   * @param site the site
   * @param toolIds the tool ids in the site to be imported into
   * @param importTools the tools selected to be imported
   * @param cleanup true if content should be removed before the tool is copied
   */
  // void importToolsIntoSite(
  // Site site, List<String> toolIds, Map<String, List<String>> importTools, boolean cleanup);

  /**
   * Copy tool content from old site to new site
   *
   * @param sourceSiteId source (old) site id
   * @param targetSite destination site
   */
  // void importToolContent(String sourceSiteId, Site targetSite);

}
