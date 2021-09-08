package org.sakaiproject.sitemanage.impl;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.sakaiproject.authz.api.SecurityAdvisor;
import org.sakaiproject.authz.api.SecurityService;
import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.content.api.ContentHostingService;
import org.sakaiproject.content.api.ContentResource;
import org.sakaiproject.entity.api.EntityManager;
import org.sakaiproject.entity.api.EntityProducer;
import org.sakaiproject.entity.api.EntityTransferrer;
import org.sakaiproject.entity.api.Reference;
import org.sakaiproject.event.api.EventTrackingService;
import org.sakaiproject.event.api.NotificationService;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.site.api.Group;
import org.sakaiproject.site.api.Site;
import org.sakaiproject.site.api.SitePage;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.site.api.ToolConfiguration;
import org.sakaiproject.site.util.SiteConstants;
import org.sakaiproject.sitemanage.api.SiteManageConstants;
import org.sakaiproject.sitemanage.api.SiteManageService;
import org.sakaiproject.sitemanage.api.UserNotificationProvider;
import org.sakaiproject.thread_local.api.ThreadLocalManager;
import org.sakaiproject.tool.api.Session;
import org.sakaiproject.tool.api.SessionManager;
import org.sakaiproject.tool.api.Tool;
import org.sakaiproject.tool.api.ToolManager;
import org.sakaiproject.tool.api.ToolSession;
import org.sakaiproject.user.api.PreferencesService;
import org.sakaiproject.user.api.User;
import org.sakaiproject.user.api.UserDirectoryService;
import org.sakaiproject.util.ArrayUtil;
import org.sakaiproject.util.ResourceLoader;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallbackWithoutResult;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
public class SiteManageServiceImpl implements SiteManageService {

  @Setter private ContentHostingService contentHostingService;
  @Setter private EntityManager entityManager;
  @Setter private EventTrackingService eventTrackingService;
  @Setter private PreferencesService preferencesService;
  @Setter private SecurityService securityService;
  @Setter private ServerConfigurationService serverConfigurationService;
  @Setter private SessionManager sessionManager;
  @Setter private SiteCreationHelper siteCreationHelper;
  @Setter private SiteService siteService;
  @Setter private ThreadLocalManager threadLocalManager;
  @Setter private ToolManager toolManager;
  @Setter private TransactionTemplate transactionTemplate;
  @Setter private UserDirectoryService userDirectoryService;
  @Setter private UserNotificationProvider userNotificationProvider;

  @Setter private Integer siteImportThreadCount;

  private ExecutorService executorService;
  private Set<String> currentSiteImports;
  private static ResourceLoader rb = new ResourceLoader("UserNotificationProvider");

  private static final int MAX_GROUP_COPY_TRIES = 100;

  public void init() {
    // while this Set isn't cluster wide sessions are node specific
    // so this is only unsafe for more than one session performing an import on the same site
    // which is a really low percentage
    currentSiteImports = new ConcurrentSkipListSet<>();
    executorService = Executors.newFixedThreadPool(siteImportThreadCount);
  }

  public void destroy() {
    try {
      executorService.shutdown();
      executorService.awaitTermination(30, TimeUnit.SECONDS);
    } catch (InterruptedException ie) {
      log.warn("Site Import executor did not shutdown gracefully");
    } finally {
      if (!executorService.isTerminated()) {
        executorService.shutdownNow();
      }
    }
  }

  @Override
  public boolean importToolsIntoSiteThread(
      final Site site,
      final List<String> existingTools,
      final Map<String, List<String>> importTools,
      final Map<String, List<String>> toolOptions,
      final boolean cleanup) {

    final User user = userDirectoryService.getCurrentUser();
    final Locale locale = preferencesService.getLocale(user.getId());
    final Session session = sessionManager.getCurrentSession();
    final ToolSession toolSession = sessionManager.getCurrentToolSession();
    final String id = site.getId();

    Runnable siteImportTask =
        () -> {
          // capture the previous session info to this thread
          sessionManager.setCurrentSession(session);
          sessionManager.setCurrentToolSession(toolSession);

          String importSites = "";
          for (Map.Entry<String, List<String>> entry : importTools.entrySet()) {
            if (importSites.length() >= 255) {
              break;
            }
            for (String data : entry.getValue()) {
              String temp = StringUtils.joinWith(", ", importSites, data);
              if (!importSites.contains(data) && temp.length() < 255) {
                importSites = temp;
              }
            }
          }
          eventTrackingService.post(
              eventTrackingService.newEvent(
                  SiteService.EVENT_SITE_IMPORT_START,
                  importSites,
                  id,
                  false,
                  NotificationService.NOTI_OPTIONAL));

          try {
            importToolsIntoSite(site, existingTools, importTools, toolOptions, cleanup);
          } catch (Exception e) {
            log.warn(
                "Site Import Task encountered an exception for site {}, {}", id, e.getMessage());
          } finally {
            currentSiteImports.remove(id);
          }

          if (serverConfigurationService.getBoolean(
              SiteManageConstants.SAK_PROP_IMPORT_NOTIFICATION, true)) {
            userNotificationProvider.notifySiteImportCompleted(
                user.getEmail(), locale, id, site.getTitle());
          }
          eventTrackingService.post(
              eventTrackingService.newEvent(
                  SiteService.EVENT_SITE_IMPORT_END,
                  importSites,
                  id,
                  false,
                  NotificationService.NOTI_OPTIONAL));

          // clear any sakai related state from the thread before returning it
          threadLocalManager.clear();
        };

    // only if the siteId was added to the list do we start the task
    if (currentSiteImports.add(id)) {
      try {
        executorService.execute(siteImportTask);
        return true;
      } catch (RejectedExecutionException ree) {
        log.warn("Site Import Task was rejected by the executor, {}", ree.getMessage());
        currentSiteImports.remove(id);
      }
    }
    return false;
  }

  @Override
  public void importToolContent(
      String oSiteId, Site site, Map<String, List<String>> toolOptions, boolean bypassSecurity) {
    SecurityAdvisor securityAdvisor = null;
    String nSiteId = site.getId();

    try {
      // import tool content
      if (bypassSecurity) {
        // importing from template, bypass the permission checking:
        // temporarily allow the user to read and write from assignments (asn.revise permission)
        securityAdvisor = (userId, function, reference) -> SecurityAdvisor.SecurityAdvice.ALLOWED;
        securityService.pushAdvisor(securityAdvisor);
      }

      List<SitePage> pageList = site.getPages();
      Set<String> toolsCopied = new HashSet<>();

      Map<String, String> transversalMap = new HashMap<>();

      if (pageList != null) {
        for (SitePage page : pageList) {
          List<ToolConfiguration> pageToolList = page.getTools();
          if ((pageToolList != null) && !pageToolList.isEmpty()) {
            Tool tool = pageToolList.get(0).getTool();
            if (tool != null) { // ignore page if the tool can't be retrieved
              String toolId = tool.getId();
              if (StringUtils.equalsIgnoreCase(toolId, SiteManageConstants.RESOURCES_TOOL_ID)) {
                // special handleling for resources
                transversalMap.putAll(
                    transferCopyEntities(
                        toolId,
                        contentHostingService.getSiteCollection(oSiteId),
                        contentHostingService.getSiteCollection(nSiteId),
                        toolOptions,
                        false));
                transversalMap.putAll(
                    siteCreationHelper.getDirectToolUrlEntityReferences(toolId, oSiteId, nSiteId));

              } else if (StringUtils.equalsIgnoreCase(
                  toolId, SiteManageConstants.SITE_INFO_TOOL_ID)) {
                // handle Home tool specially, need to update the site infomration display url if
                // needed
                String newSiteInfoUrl = transferSiteResource(oSiteId, nSiteId, site.getInfoUrl());
                site.setInfoUrl(newSiteInfoUrl);
                siteCreationHelper.saveSite(site);
              } else if (StringUtils.isNotBlank(toolId)) {
                // all other tools
                if (!toolsCopied.contains(toolId)) {
                  transversalMap.putAll(
                      transferCopyEntities(toolId, oSiteId, nSiteId, toolOptions, false));
                  transversalMap.putAll(
                      siteCreationHelper.getDirectToolUrlEntityReferences(
                          toolId, oSiteId, nSiteId));
                  toolsCopied.add(toolId);
                }
              }
            } else {
              log.warn("Skipping page {}, because the tool could not be retrieved", page.getId());
            }
          }
        }
        // after all site pages have been processed time to update references for each tool copied
        toolsCopied.forEach(
            t -> siteCreationHelper.updateEntityReferences(t, nSiteId, transversalMap, site));
      }
    } catch (Exception e) {
      log.warn("Error during tool import for site {}, {}", nSiteId, e.getMessage());
    } finally {
      if (bypassSecurity) {
        securityService.popAdvisor(securityAdvisor);
      }
    }
  }

  @Override
  public boolean isAddMissingToolsOnImportEnabled() {
    return serverConfigurationService.getBoolean("site.setup.import.addmissingtools", true);
  }

  @Override
  public String transferSiteResource(String oSiteId, String nSiteId, String siteAttribute) {
    String rv = siteAttribute;

    String access = serverConfigurationService.getAccessUrl();
    if (siteAttribute != null && siteAttribute.contains(oSiteId) && access != null) {
      Reference ref = null;
      try {
        URI accessUrl = new URI(access);
        URI url = new URI(siteAttribute);
        String path = url.getPath();
        String accessPath = accessUrl.getPath();

        // stripe out the access url, get the relative form of "url"
        String contentRef = path.replaceAll(accessPath, "");

        ref = entityManager.newReference(contentRef);

        ContentResource resource = contentHostingService.getResource(ref.getId());
        // the new resource
        ContentResource nResource = null;
        String nResourceId = resource.getId().replaceAll(oSiteId, nSiteId);
        try {
          nResource = contentHostingService.getResource(nResourceId);
        } catch (Exception e) {
          log.warn(
              "Cannot find resource with id={} copying it from the original resource, {}",
              nResourceId,
              e.getMessage());
          // copy the resource then
          try {
            nResourceId = contentHostingService.copy(resource.getId(), nResourceId);
            nResource = contentHostingService.getResource(nResourceId);
          } catch (Exception ee) {
            log.warn(
                "Something happened copying the resource with id={}, {}",
                resource.getId(),
                ee.getMessage());
          }
        }

        // get the new resource url
        rv = nResource != null ? nResource.getUrl(false) : "";

      } catch (URISyntaxException use) {
        log.warn("Couldn't update site resource: {}, {}", siteAttribute, use.getMessage());
      } catch (Exception e) {
        log.warn("Cannot find resource with ref={}, {}", ref.getReference(), e.getMessage());
      }
    }

    return rv;
  }

  /**
   * Helper to copy the tool title from one site to another.
   *
   * <p>Note that it does NOT save the site. The caller must handle this.
   *
   * @param toSite the site to update
   * @param fromSiteId the site id to copy from
   * @param importTools the tool id to copy
   * @return site the updated site object
   */
  private Site setToolTitle(Site toSite, String fromSiteId, String toolId) {
    try {
      if (toSite.getToolForCommonId(toolId) != null) {
        Site fromSite = siteService.getSite(fromSiteId);
        for (ToolConfiguration tc : fromSite.getTools(toolId)) {
          try {
            ToolConfiguration toTc = toSite.getToolForCommonId(toolId);
            toTc.getContainingPage().setTitle(tc.getContainingPage().getTitle());
            toTc.getContainingPage().setTitleCustom(tc.getContainingPage().getTitleCustom());
            toTc.setTitle(tc.getTitle());
          } catch (Exception e) {
            log.warn("Can't set tool title, {}", e.getMessage());
          }
        }
      } else {
        log.debug("Site : {} does not have the tool: {}", toSite.getTitle(), toolId);
      }
    } catch (Exception e) {
      log.warn(
          "Error setting tool title from {} to {} : {}",
          fromSiteId,
          toSite.getId(),
          e.getMessage());
    }
    return toSite;
  }

  /**
   * Helper to add a tool to a site if the site does not contain an instance of the tool.
   *
   * <p>Note that it does NOT save the site. The caller must handle this.
   *
   * @param site the site to check
   * @param toolId the tool to add (eg sakai.resources)
   * @return site the updated site object
   */
  private Site addToolToSiteIfMissing(Site site, String toolId) {

    if (site.getToolForCommonId(toolId) != null) {
      return site;
    }

    log.debug("Adding tool to site: {}, tool: {}", site.getId(), toolId);

    SitePage page = site.addPage(); // inherit the tool's title.

    ToolConfiguration tool = page.addTool();
    tool.setTool(toolId, toolManager.getTool(toolId));
    tool.setTitle(toolManager.getTool(toolId).getTitle());

    return site;
  }

  /**
   * Copies the site information from one site ot another.
   *
   * @param fromSiteId the source site
   * @param toSiteId the destinatination site
   * @return the site with the updated site information
   */
  private Site copySiteInformation(String fromSiteId, String toSiteId) {
    Site toSite = null;
    try {
      Site fromSite = siteService.getSite(fromSiteId);
      toSite = siteService.getSite(toSiteId);
      toSite.setDescription(fromSite.getDescription());
      toSite.setInfoUrl(fromSite.getInfoUrl());
      siteCreationHelper.saveSite(toSite);
    } catch (IdUnusedException iue) {
      log.warn("Site not found, {}", iue.getMessage());
    }
    return toSite;
  }

  @Override
  public void importToolsIntoSite(
      Site site,
      List<String> toolIds,
      Map<String, List<String>> importTools,
      Map<String, List<String>> toolOptions,
      boolean cleanup) {

    if (importTools != null && !importTools.isEmpty()) {

      // if add missing tools is enabled, add the tools ito the site before importing content
      if (isAddMissingToolsOnImportEnabled()) {

        // add the toolId lists into a set to remove dupes
        Set<String> toolsToProcess = new HashSet<>(toolIds);
        toolsToProcess.addAll(importTools.keySet());

        // now compare what we have to what we need to add
        final List<String> selectedTools = new ArrayList<String>(toolsToProcess);
        log.debug("selectedTools: " + selectedTools);

        List<String> missingToolIds = new ArrayList<String>(selectedTools);
        missingToolIds.removeAll(toolIds);
        // If we have SiteInfo then we also have SiteGroup since groups are
        // found in SiteInfo.
        if (toolIds.contains(SiteManageConstants.TOOL_ID_SITEINFO)) {
          missingToolIds.remove(SiteManageConstants.TOOL_ID_SITEGROUPS);
        }
        log.debug("missingToolIds: " + missingToolIds);

        // and add
        for (String missingToolId : missingToolIds) {
          site = addToolToSiteIfMissing(site, missingToolId);
          siteCreationHelper.saveSite(site);
        }

        // now update toolIds to match importTools so that the content is imported
        toolIds.clear();
        toolIds.addAll(importTools.keySet());
      }

      // set custom title
      if (cleanup) {
        log.debug("allToolIds: " + toolIds);
        for (String toolId : toolIds) {
          try {
            String siteFromId = importTools.get(toolId).get(0);
            site = setToolTitle(site, siteFromId, toolId);
            siteCreationHelper.saveSite(site);
          } catch (Exception e) {
            log.warn("Problem with {}: {}", toolId, e.getMessage());
          }
        }
      }

      Map<String, String> transversalMap = new HashMap<>();

      // import resources first
      boolean resourcesImported = false;
      for (int i = 0; i < toolIds.size() && !resourcesImported; i++) {
        String toolId = toolIds.get(i);

        if (StringUtils.equalsIgnoreCase(toolId, SiteManageConstants.RESOURCES_TOOL_ID)
            && importTools.containsKey(toolId)) {
          List<String> importSiteIds = importTools.get(toolId);

          for (String fromSiteId : importSiteIds) {
            String toSiteId = site.getId();

            String fromSiteCollectionId = contentHostingService.getSiteCollection(fromSiteId);
            String toSiteCollectionId = contentHostingService.getSiteCollection(toSiteId);

            transversalMap.putAll(
                transferCopyEntities(
                    toolId, fromSiteCollectionId, toSiteCollectionId, toolOptions, cleanup));
            transversalMap.putAll(
                siteCreationHelper.getDirectToolUrlEntityReferences(toolId, fromSiteId, toSiteId));
            resourcesImported = true;
          }
        }
      }

      // import other tools then
      for (String toolId : toolIds) {
        if (!StringUtils.equalsIgnoreCase(toolId, SiteManageConstants.RESOURCES_TOOL_ID)
            && importTools.containsKey(toolId)) {
          List<String> importSiteIds = importTools.get(toolId);

          for (String fromSiteId : importSiteIds) {
            String toSiteId = site.getId();
            if (SiteManageConstants.SITE_INFO_TOOL_ID.equals(toolId)) {
              site = copySiteInformation(fromSiteId, toSiteId);
            } else if (SiteManageConstants.TOOL_ID_SITEGROUPS.equals(toolId)) {
              // We use cleanup here as a cheap way to determine if this is an import or migrate
              if (cleanup) {
                site.getGroups().clear();
              }
              copyGroupInformation(fromSiteId, site);
            } else {
              transversalMap.putAll(
                  transferCopyEntities(toolId, fromSiteId, toSiteId, toolOptions, cleanup));
              transversalMap.putAll(
                  siteCreationHelper.getDirectToolUrlEntityReferences(
                      toolId, fromSiteId, toSiteId));
            }
          }
        }
      }

      // update entity references
      for (String toolId : toolIds) {
        if (importTools.containsKey(toolId)) {
          List<String> importSiteIds = importTools.get(toolId);
          for (int k = 0; k < importSiteIds.size(); k++) {
            String toSiteId = site.getId();
            siteCreationHelper.updateEntityReferences(toolId, toSiteId, transversalMap, site);
          }
        }
      }
    }
  }

  private void copyGroupInformation(final String fromSiteId, final Site toSite) {
    try {
      Site fromSite = siteService.getSite(fromSiteId);
      log.debug("copyGroupInformation, fromSite: {}, toSite: {}", fromSiteId, toSite.getId());
      fromSite
          .getGroups()
          .forEach(
              (oldGroup) -> {
                final Group newGroup = toSite.addGroup();
                newGroup.setTitle(getGroupTitle(oldGroup, toSite));
                newGroup.setDescription(oldGroup.getDescription());
                newGroup.getProperties().addAll(oldGroup.getProperties());
                // If the group has a role provider we want to ensure that role exists on
                // the site we are copying to, if not then we remove the role (this may
                // happen when we are copying groups between different site types).
                String groupRole =
                    newGroup.getProperties().getProperty(SiteConstants.GROUP_PROP_ROLE_PROVIDERID);
                if (!StringUtils.isEmpty(groupRole) && toSite.getRole(groupRole) == null) {
                  newGroup.getProperties().removeProperty(SiteConstants.GROUP_PROP_ROLE_PROVIDERID);
                }
                log.debug(
                    "copyGroupInformation, oldGroupId: {}, newGroupId: {}",
                    oldGroup.getId(),
                    newGroup.getId());
              });
      siteCreationHelper.saveSite(toSite);
    } catch (IdUnusedException e) {
      log.warn("Issue while grabbing import-from site to import groups from", e);
    }
  }

  private String getGroupTitle(final Group fromGroup, final Site toSite) {
    String groupTitle = fromGroup.getTitle();
    String copyAppend = rb.getString("import.append.copy.title");
    String copyTitle = groupTitle + " " + copyAppend;
    // If we are merging and the toSite already has a group with the same name
    // as one we are trying to merge over, then we append 'Copy' to the name
    // of the new group, much the same way as we do with copying assignments.
    // A number also gets put at the end, so if a 'Copy #1' is also found
    // as a group name on the site we are merging to we increment numbers
    // until we find a group name that isn't taken.
    int copyNumber = 1;
    boolean matchFound;
    do {
      final String findGroupTitle = groupTitle;
      // See if findGroupTitle exists as a title in the toSite group collection
      matchFound =
          toSite
              .getGroups()
              .stream()
              .filter((group) -> (findGroupTitle.equals(group.getTitle())))
              .findAny()
              .isPresent();
      if (matchFound) {
        groupTitle = copyTitle + copyNumber;
        copyNumber++;
      }
    } while (matchFound && copyNumber < MAX_GROUP_COPY_TRIES);
    if (matchFound && copyNumber >= MAX_GROUP_COPY_TRIES) {
      log.warn(
          "Could not copy group '{}' to site '{}', could not find a valid group name",
          fromGroup.getId(),
          toSite.getId());
    }
    return groupTitle;
  }

  /**
   * Transfer a copy of all entites from another context for any entity producer that claims this
   * tool id.
   *
   * @param toolId The tool id.
   * @param fromContext The context to import from.
   * @param toContext The context to import into.
   */
  private Map<String, String> transferCopyEntities(
      String toolId,
      String fromContext,
      String toContext,
      Map<String, List<String>> toolOptions,
      boolean cleanup) {

    Map<String, String> transversalMap = new HashMap<>();

    // offer to all EntityProducers
    for (EntityProducer ep : entityManager.getEntityProducers()) {
      if (ep instanceof EntityTransferrer) {
        try {
          EntityTransferrer et = (EntityTransferrer) ep;

          // if this producer claims this tool id
          if (ArrayUtil.contains(et.myToolIds(), toolId)) {
            transactionTemplate.execute(
                new TransactionCallbackWithoutResult() {
                  @Override
                  protected void doInTransactionWithoutResult(TransactionStatus status) {

                    List<String> options = (toolOptions != null) ? toolOptions.get(toolId) : null;

                    Map<String, String> entityMap =
                        et.transferCopyEntities(
                            fromContext, toContext, new ArrayList<>(), options, cleanup);
                    if (entityMap != null) {
                      transversalMap.putAll(entityMap);
                    }
                  }
                });
          }
        } catch (Exception e) {
          log.error(
              "Error encountered while asking EntityTransfer to transferCopyEntities from: {} to: {}, {}",
              fromContext,
              toContext,
              e.getMessage());
        }
      }
    }
    return transversalMap;
  }
}
