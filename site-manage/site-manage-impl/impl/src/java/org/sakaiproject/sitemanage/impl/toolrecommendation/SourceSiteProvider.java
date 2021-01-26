package org.sakaiproject.sitemanage.impl.toolrecommendation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.lti.api.LTIService;
import org.sakaiproject.site.api.Site;
import org.sakaiproject.site.api.SitePage;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.site.api.ToolConfiguration;
import org.sakaiproject.sitemanage.api.model.GuidedSite;
import org.sakaiproject.sitemanage.api.type.CreationType;
import org.sakaiproject.sitemanage.toolrecommendation.spi.ToolRecommendationScoreProvider;
import org.sakaiproject.sitemanage.toolrecommendation.spi.ToolRecommendationScoreProviderRegistry;

/**
 * Implementation of {@link ToolRecommendationScoreProvider} that gets its data from the source
 * site. The list of tools is extracted from the source site, then merges them with any provided
 * tools. All values are set to 100 so that the source site tools are always recommended.
 */
@Slf4j
public class SourceSiteProvider implements ToolRecommendationScoreProvider {

  @Setter private ServerConfigurationService serverConfigurationService;
  @Setter private SiteService siteService;
  @Setter private LTIService ltiService;

  private static final String OVERVIEW_TOOL_ID = "sakai.overview";

  private static final String PROVIDER_ID = "SourceSiteProvider";
  private static int VALUE = 100;

  private static final String LTI_TOOL_ID = "sakai.web.168";
  // LTI tools have the same 'common' ID but sequential internal IDs. We need to distinguish them so
  // we prefix them.
  private static final String LTI_TOOL_ID_PREFIX = LTI_TOOL_ID + "-";

  public void init() {
    ToolRecommendationScoreProviderRegistry.getInstance().register(PROVIDER_ID, this);
  }

  public void destroy() {
    ToolRecommendationScoreProviderRegistry.getInstance().unregister(PROVIDER_ID);
  }

  @Override
  public Map<String, Integer> getRecommendationScores(GuidedSite metadata) {

    log.info("SourceSiteProvider.getRecommendationScores metadata: {}", metadata);

    Map<String, Integer> map = new HashMap<>();

    // basic validation
    if (metadata == null || metadata.getCreationInfo() == null) {
      log.error(
          "SourceSiteProvider was not given valid metadata so recommendations can not be performed by this provider.");
      return map;
    }

    // ensure we have the correct site creation type for this provider to work
    CreationType creationType = metadata.getCreationInfo().getMethod();
    if (!CreationType.CREATION_TYPES_BASED_ON_SITE.contains(creationType)) {
      log.error(
          "SourceSiteProvider was not given a valid creation type so recommendations can not be performed by this provider.");
      return map;
    }

    // lookup the site and get the tools
    String sourceSiteId = metadata.getCreationInfo().getTemplateId();
    if (StringUtils.isBlank(sourceSiteId)) {
      log.error(
          "SourceSiteProvider was not given a valid source site so recommendations can not be performed by this provider.");
      return map;
    }

    Site sourceSite = null;
    try {
      sourceSite = siteService.getSite(sourceSiteId);
    } catch (IdUnusedException e) {
      log.error(
          "SourceSiteProvider was not given an existing source site so recommendations can not be performed by this provider.");
      return map;
    }

    Set<String> allToolIds = new HashSet<>();
    allToolIds.addAll(metadata.getTools());
    allToolIds.addAll(getToolsInSite(sourceSite));

    allToolIds.forEach(
        toolId -> {
          log.info("SourceSiteProvider processing tool: {}, score: {}", toolId, VALUE);
          map.put(toolId, VALUE);
        });

    return map;
  }

  /**
   * Get a list of tools in the site
   *
   * @param sakaiSite
   * @return
   */
  private Set<String> getToolsInSite(Site sakaiSite) {
    Set<String> tools = new TreeSet<>();

    // get the tool from from the site via the pages
    List<SitePage> pages = sakaiSite.getPages();
    List<ToolConfiguration> toolConfigs = new ArrayList<>();
    pages
        .stream()
        .forEach(
            p -> {
              if (p.getProperties().getProperty(SitePage.IS_HOME_PAGE) != null) {
                if (!tools.contains(OVERVIEW_TOOL_ID)) {
                  tools.add(OVERVIEW_TOOL_ID);
                }
              } else {
                toolConfigs.addAll(p.getTools());
              }
            });
    toolConfigs
        .stream()
        .forEach(
            c -> {
              tools.add(c.getToolId());
            });

    if (tools.contains(LTI_TOOL_ID)) {
      tools.remove(LTI_TOOL_ID);
      Set<String> ltiTools = getPluginToolsForSite(sakaiSite.getId());
      ltiTools.forEach(
          ltiToolId -> {
            // Filter out LTI tools that aren't a page tool, such as LTI tools
            // embedded as part of a lessons page, by only adding LTI tools that
            // have a SitePage/ToolConfiguration with the tool sub-id property
            if (toolConfigs
                .stream()
                .filter(
                    config ->
                        ltiToolId.equals(
                            config.getPlacementConfig().getProperty(Site.LTI_PLUGIN_TOOL_ID, "")))
                .findFirst()
                .isPresent()) {
              tools.add(LTI_TOOL_ID_PREFIX + ltiToolId);
            }
          });
    }

    log.info("Tools in site {}: {}", sakaiSite.getId(), tools);

    return tools;
  }

  /**
   * Get the plugin/LTI tools associated with a site.
   *
   * @param siteId the ID of the site to find plugin tools for.
   * @return the IDs of the plugin tools. Note that these are ONLY the IDs according to LTI, they
   *     are not prefixed.
   */
  public Set<String> getPluginToolsForSite(String siteId) {

    Set<String> tools = new TreeSet<>();

    // we avoid getContext calls by going direct to the dao
    List<Map<String, Object>> ltiTools =
        this.ltiService.getContentsDao(null, null, 0, 0, siteId, true);

    log.debug("getPluginToolsForSite site: {}, all: {}", siteId, ltiTools);

    for (Map<String, Object> ltiTool : ltiTools) {

      // the siteId above does nothing so do the actual filtering here...
      // only want IDs for this site
      if (!StringUtils.equals(Objects.toString(ltiTool.get(LTIService.LTI_SITE_ID)), siteId)) {
        continue;
      }

      // since we are using the lti_content table, make sure we use this field
      tools.add(Objects.toString(ltiTool.get(LTIService.LTI_TOOL_ID)));
    }

    log.debug("getPluginToolsForSite, site: {}, rval: {}", siteId, tools);
    return tools;
  }
}
