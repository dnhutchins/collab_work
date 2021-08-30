package org.sakaiproject.sitemanage.impl;

import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.entity.api.EntityManager;
import org.sakaiproject.entity.api.EntityProducer;
import org.sakaiproject.entity.api.EntityTransferrer;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.exception.PermissionException;
import org.sakaiproject.shortenedurl.api.ShortenedUrlService;
import org.sakaiproject.site.api.Site;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.site.api.ToolConfiguration;
import org.sakaiproject.sitemanage.api.SiteManageConstants;
import org.sakaiproject.util.ArrayUtil;
import org.sakaiproject.util.Web;
import org.sakaiproject.util.api.LinkMigrationHelper;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallbackWithoutResult;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
public class SiteCreationHelperImpl implements SiteCreationHelper {

  @Setter private EntityManager entityManager;
  @Setter private LinkMigrationHelper linkMigrationHelper;
  @Setter private ServerConfigurationService serverConfigurationService;
  @Setter private ShortenedUrlService shortenedUrlService;
  @Setter private SiteService siteService;
  @Setter private TransactionTemplate transactionTemplate;

  /**
   * Updates links in the site information to point to the new site. It uses the {@link
   * LinkMigrationHelper} service to migrate the links to the new site.
   *
   * @param transversalMap the map of tools
   * @param site the new site where links should be updated
   */
  public void updateSiteInfoToolEntityReferences(Map<String, String> transversalMap, Site site) {
    if (transversalMap != null && !transversalMap.isEmpty() && site != null) {
      Set<Map.Entry<String, String>> entrySet = transversalMap.entrySet();

      String msgBody = site.getDescription();
      if (StringUtils.isNotBlank(msgBody)) {
        String msgBodyPreMigrate = msgBody;
        msgBody = linkMigrationHelper.migrateAllLinks(entrySet, msgBody);

        if (!msgBody.equals(msgBodyPreMigrate)) {
          // update the site b/c some tools (Lessonbuilder) updates the site structure (add/remove
          // pages) and we don't want to
          // over write this
          try {
            site = siteService.getSite(site.getId());
            site.setDescription(msgBody);
            saveSite(site);
          } catch (IdUnusedException iue) {
            log.warn("A site with id {} doesn't exist, {}", site.getId(), iue.getMessage());
          }
        }
      }
    }
  }

  public Map<String, String> getDirectToolUrlEntityReferences(
      String toolId, String fromSiteId, String toSiteId) {

    Map<String, String> transversalMap = new HashMap<>();
    // record direct URL for this tool in old and new sites, so anyone using the URL in HTML text
    // will
    // get a proper update for the HTML in the new site
    // Some tools can have more than one instance. Because getTools should always return tools
    // in order, we can assume that if there's more than one instance of a tool, the instances
    // correspond

    Collection<ToolConfiguration> fromTools = null;
    Collection<ToolConfiguration> toTools = null;
    try {
      Site fromSite = siteService.getSite(fromSiteId);
      Site toSite = siteService.getSite(toSiteId);
      fromTools = fromSite.getTools(toolId);
      toTools = toSite.getTools(toolId);
    } catch (Exception e) {
      log.warn("Can't get site, {}", e.getMessage());
    }

    // getTools appears to return tools in order. So we should be able to match them
    if (fromTools != null && toTools != null) {
      Iterator<ToolConfiguration> toToolIt = toTools.iterator();
      // step through tools in old and new site in parallel
      // I believe the first time this is called for a given
      // tool all instances will be copied, but stop if not
      // all instances have been copied yet
      for (ToolConfiguration fromTool : fromTools) {
        if (toToolIt.hasNext()) {
          ToolConfiguration toTool = toToolIt.next();
          String fromUrl =
              serverConfigurationService.getPortalUrl()
                  + "/directtool/"
                  + Web.escapeUrl(fromTool.getId())
                  + "/";
          String toUrl =
              serverConfigurationService.getPortalUrl()
                  + "/directtool/"
                  + Web.escapeUrl(toTool.getId())
                  + "/";
          transversalMap.putIfAbsent(fromUrl, toUrl);
          if (shortenedUrlService.shouldCopy(fromUrl)) {
            fromUrl = shortenedUrlService.shorten(fromUrl, false);
            toUrl = shortenedUrlService.shorten(toUrl, false);
            if (fromUrl != null && toUrl != null) transversalMap.put(fromUrl, toUrl);
          }
        } else {
          break;
        }
      }
    }
    return transversalMap;
  }

  /**
   * Updates the references to entities that have been copied.
   *
   * @param toolId the tool continaing references to be updated
   * @param toContext the context (site) related to the references that will be updated
   * @param transversalMap Map containing new references -> old references
   * @param site the new site
   */
  public void updateEntityReferences(
      String toolId, String toContext, Map<String, String> transversalMap, Site site) {
    if (toolId.equalsIgnoreCase(SiteManageConstants.SITE_INFO_TOOL_ID)) {
      updateSiteInfoToolEntityReferences(transversalMap, site);
    } else {
      for (EntityProducer ep : entityManager.getEntityProducers()) {
        if (ep instanceof EntityTransferrer) {
          try {
            EntityTransferrer et = (EntityTransferrer) ep;

            // if this producer claims this tool id
            if (ArrayUtil.contains(et.myToolIds(), toolId)) {
              transactionTemplate.execute(
                  new TransactionCallbackWithoutResult() {
                    @Override
                    protected void doInTransactionWithoutResult(
                        TransactionStatus transactionStatus) {
                      et.updateEntityReferences(toContext, transversalMap);
                    }
                  });
            }
          } catch (Exception e) {
            log.error(
                "Error encountered while asking EntityTransfer to updateEntityReferences at site: {}",
                toContext,
                e);
          }
        }
      }
    }
  }

  /**
   * Save a site
   *
   * @param site the site to save
   */
  public void saveSite(Site site) {
    try {
      siteService.save(site);
    } catch (IdUnusedException iue) {
      log.warn("The site {} must exist in order to update it, {}", site.getId(), iue.getMessage());
    } catch (PermissionException pe) {
      log.warn("The user cannot update the site {}, {}", site.getId(), pe.getMessage());
    }
  }
}
