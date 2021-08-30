package org.sakaiproject.sitemanage.impl;

import com.google.common.collect.ImmutableSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.sakaiproject.authz.api.SecurityAdvisor;
import org.sakaiproject.authz.api.SecurityService;
import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.content.api.ContentHostingService;
import org.sakaiproject.entity.api.EntityManager;
import org.sakaiproject.entity.api.EntityProducer;
import org.sakaiproject.entity.api.EntityTransferrer;
import org.sakaiproject.event.api.EventTrackingService;
import org.sakaiproject.event.api.NotificationService;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.site.api.Group;
import org.sakaiproject.site.api.Site;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.site.api.ToolConfiguration;
import org.sakaiproject.site.util.SiteConstants;
import org.sakaiproject.sitemanage.api.ToolCopyService;
import org.sakaiproject.sitemanage.api.UserNotificationProvider;
import org.sakaiproject.thread_local.api.ThreadLocalManager;
import org.sakaiproject.tool.api.Session;
import org.sakaiproject.tool.api.SessionManager;
import org.sakaiproject.tool.api.Tool;
import org.sakaiproject.tool.api.ToolManager;
import org.sakaiproject.tool.api.ToolSession;
import org.sakaiproject.user.api.User;
import org.sakaiproject.user.api.UserDirectoryService;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
public class ToolCopyServiceImpl implements ToolCopyService {

  @Setter private ContentHostingService contentHostingService;
  @Setter private EntityManager entityManager;
  @Setter private EventTrackingService eventTrackingService;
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

  private static final String SAK_PROP_IMPORT_NOTIFICATION = "site.setup.import.notification";
  private static final String SITE_INFO_TOOL_ID = "sakai.siteinfo";
  private static final String WEB_CONTENT_TOOL_ID = "sakai.iframe";
  private static final String RESOURCES_TOOL_ID = "sakai.resources";
  private static final String LESSONS_TOOL_ID = "sakai.lessonbuildertool";
  private static final String OVERVIEW_TOOL_ID = "sakai.overview";

  private static final String TEMPLATE_PROPERTY = "template";

  public void init() {
    // while this Set isn't cluster wide, sessions are node specific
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
  public boolean copyToolsAsync(String sourceSiteId, String targetSiteId, Set<String> toolIds) {

    final User user = userDirectoryService.getCurrentUser();
    final Session session = sessionManager.getCurrentSession();
    final ToolSession toolSession = sessionManager.getCurrentToolSession();

    // early validation
    Site targetSite;
    try {
      targetSite = siteService.getSite(targetSiteId);
    } catch (IdUnusedException e) {
      log.error("Target site {} does not exist", targetSiteId);
      return false;
    }

    // setup the task
    Runnable siteImportTask =
        () -> {
          // capture the previous session info to this thread
          sessionManager.setCurrentSession(session);
          sessionManager.setCurrentToolSession(toolSession);

          eventTrackingService.post(
              eventTrackingService.newEvent(
                  SiteService.EVENT_SITE_IMPORT_START,
                  targetSiteId,
                  sourceSiteId,
                  false,
                  NotificationService.NOTI_OPTIONAL));

          try {
            copyTools(sourceSiteId, targetSiteId, toolIds);
          } catch (Exception e) {
            log.warn(
                "Site Import Task encountered an exception for site {}, {}",
                sourceSiteId,
                e.getMessage());
          } finally {
            currentSiteImports.remove(targetSiteId);
          }

          if (serverConfigurationService.getBoolean(SAK_PROP_IMPORT_NOTIFICATION, true)) {
            userNotificationProvider.notifySiteImportCompleted(
                user.getEmail(), Locale.getDefault(), targetSiteId, targetSite.getTitle());
          }
          eventTrackingService.post(
              eventTrackingService.newEvent(
                  SiteService.EVENT_SITE_IMPORT_END,
                  targetSiteId,
                  sourceSiteId,
                  false,
                  NotificationService.NOTI_OPTIONAL));

          // clear any sakai related state from the thread before returning it
          threadLocalManager.clear();
        };

    // only if the siteId was added to the list do we start the task
    if (currentSiteImports.add(targetSiteId)) {
      try {
        executorService.execute(siteImportTask);
        return true;
      } catch (RejectedExecutionException e) {
        log.warn("Site Import Task was rejected by the executor, {}", e.getMessage());
        currentSiteImports.remove(targetSiteId);
      }
    }
    return false;
  }

  @Override
  public void copyTools(String sourceSiteId, String targetSiteId, Set<String> toolIds) {
    SecurityAdvisor securityAdvisor = null;

    // VERY IMPORTANT NOTE
    // Commit handling in this method is interesting and must be carefully handled.
    // Because none of the copy methods return anything (mainly due to transferCpyEntities not
    // returning anything)
    // then we MUST ensure that when we do commit, we have the latest version of the site to commit
    // or we run the risk of overwriting data
    // Anything that uses transferCopyEntities is responsible for committing its own data.
    // This includes all tool entity handlers that migrate their own data.
    // No methods here that call transferCopyEntities should ever commit (as it would be stale).
    // Other methods that deal with the site must commit.
    // However we must refresh before calling any other method that changes the state of a site.

    try {

      Site sourceSite = siteService.getSite(sourceSiteId);
      Site targetSite = siteService.getSite(targetSiteId);

      log.debug("copyTools, source site: {}", sourceSite);
      log.debug("copyTools, target site: {}", targetSite);
      log.debug("copyTools, toolIds: {}", toolIds);

      securityAdvisor = (userId, function, reference) -> SecurityAdvisor.SecurityAdvice.ALLOWED;
      securityService.pushAdvisor(securityAdvisor);

      // get known linktools
      // these should not be copied as all content is in tool registration and copying means
      // duplicates.
      toolIds.removeAll(getLinkToolIds());

      // nothing to do for overview so remove this as well
      toolIds.remove(OVERVIEW_TOOL_ID);

      Map<String, String> transversalMap = new HashMap<>();

      for (String toolId : toolIds) {

        log.debug("copyTools, processing tool: {}", toolId);

        // site level data
        if (StringUtils.equalsIgnoreCase(toolId, SITE_INFO_TOOL_ID)) {
          copySiteInformation(sourceSite, targetSite);
        }

        // special handling for resources
        else if (StringUtils.equalsIgnoreCase(toolId, RESOURCES_TOOL_ID)) {
          transversalMap.putAll(copyResources(sourceSite, targetSite));
        }

        // special handling for web content tool
        else if (StringUtils.equalsIgnoreCase(toolId, WEB_CONTENT_TOOL_ID)) {
          transversalMap.putAll(copyWebContent(sourceSite, targetSite));
        }

        // special handling for lessons tool
        else if (StringUtils.equalsIgnoreCase(toolId, LESSONS_TOOL_ID)) {
          transversalMap.putAll(copyLessons(sourceSite, targetSite));
        }

        // all other tools
        else {
          transversalMap.putAll(copyTool(toolId, sourceSite, targetSite));
        }

        // fetch a fresh copy
        targetSite = rehydrateSite(targetSiteId);

        // copy tool properties
        copyToolProperties(toolId, sourceSite, targetSite);
        targetSite = rehydrateSite(targetSiteId);

        // set custom titles
        copyCustomTitles(toolId, sourceSite, targetSite);
        targetSite = rehydrateSite(targetSiteId);
      }

      log.debug("copyTools, finished processing tools.");

      log.debug("copyTools, starting entity reference updates.");
      // update entity references
      for (String toolId : toolIds) {
        siteCreationHelper.updateEntityReferences(toolId, targetSiteId, transversalMap, targetSite);
      }
      log.debug("copyTools, finished entity reference updates.");

    } catch (Exception e) {
      log.warn("Error during tool import for site {}, {}", targetSiteId, e);
      throw new RuntimeException("Error during tool import for site: " + targetSiteId, e);
    } finally {
      securityService.popAdvisor(securityAdvisor);
    }
  }

  /**
   * Helper to copy the tool title from one site to another.
   *
   * <p>Does not touch multiple placements of tools as they are to be handled by the entity
   * transferrer.
   *
   * <p>Commits the change.
   *
   * @param toolId the tool to get and set the title for
   * @param sourceSite the source site
   * @param targetSite the target site
   */
  private void copyCustomTitles(String toolId, Site sourceSite, Site targetSite) {
    try {
      log.debug("setToolTitle, site: {} setting title for tool {}", targetSite.getId(), toolId);

      // check if multiple placements in source site
      Collection<ToolConfiguration> sourceSitePlacements = sourceSite.getTools(toolId);

      if (sourceSitePlacements.size() > 1) {
        log.info("setToolTitle, found multiple tool placements. Skipping");
        return;
      }

      if (targetSite.getToolForCommonId(toolId) != null) {
        for (ToolConfiguration sourceTc : sourceSitePlacements) {
          ToolConfiguration targetTc = targetSite.getToolForCommonId(toolId);
          targetTc.getContainingPage().setTitle(sourceTc.getContainingPage().getTitle());
          targetTc
              .getContainingPage()
              .setTitleCustom(sourceTc.getContainingPage().getTitleCustom());
          targetTc.setTitle(sourceTc.getTitle());
        }
        siteCreationHelper.saveSite(targetSite);
      } else {
        log.info("setToolTitle, site: {} does not have the tool: {}", targetSite.getId(), toolId);
      }
    } catch (Exception e) {
      log.warn(
          "Error setting tool title from {} to {} : {}",
          sourceSite.getId(),
          targetSite.getId(),
          e.getMessage());
    }
  }

  /**
   * Copies the site information from one site to another.
   *
   * <p>Commits the change.
   *
   * @param sourceSite the source site
   * @param targetSite the target site
   */
  private void copySiteInformation(Site sourceSite, Site targetSite) {

    log.debug(
        "copySiteInformation, sourceSite: {}, targetSite: {}",
        sourceSite.getId(),
        targetSite.getId());

    // do not copy site information for template sites
    if (Boolean.valueOf(sourceSite.getProperties().getProperty(TEMPLATE_PROPERTY))) {
      log.debug("Skipping copySiteInformation call as sourceSite is template");
      return;
    }

    targetSite.setDescription(sourceSite.getDescription());
    targetSite.setShortDescription(sourceSite.getShortDescription());
    targetSite.setIconUrl(sourceSite.getIconUrl());
    targetSite.setInfoUrl(sourceSite.getInfoUrl());

    sourceSite
        .getGroups()
        .forEach(
            (oldGroup) -> {
              Group newGroup = targetSite.addGroup();
              newGroup.setTitle(oldGroup.getTitle());
              newGroup.setDescription(oldGroup.getDescription());
              newGroup.getProperties().addAll(oldGroup.getProperties());
              // If the group has a role provider we want to ensure that role exists on
              // the site we are copying to, if not then we remove the role (this may
              // happen when we are copying groups between different site types).
              String groupRole =
                  newGroup.getProperties().getProperty(SiteConstants.GROUP_PROP_ROLE_PROVIDERID);
              if (!StringUtils.isEmpty(groupRole) && targetSite.getRole(groupRole) == null) {
                newGroup.getProperties().removeProperty(SiteConstants.GROUP_PROP_ROLE_PROVIDERID);
              }
              log.debug(
                  "copySiteInformation, oldGroupId: {}, newGroupId: {}",
                  oldGroup.getId(),
                  newGroup.getId());
            });

    // commit
    siteCreationHelper.saveSite(targetSite);
  }

  /**
   * Copy the resources from one site to another.
   *
   * <p>Does not commit.
   *
   * @param sourceSite the source site
   * @param targetSite the target site
   */
  private Map<String, String> copyResources(Site sourceSite, Site targetSite) {

    String sourceSiteCollectionId = contentHostingService.getSiteCollection(sourceSite.getId());
    String targetSiteCollectionId = contentHostingService.getSiteCollection(targetSite.getId());

    return transferCopyEntities(
        RESOURCES_TOOL_ID, sourceSiteCollectionId, targetSiteCollectionId, false);
  }

  /**
   * Copy the webcontent tools from one site to another. This sets cleanup to be true since the way
   * the lesson builder entitytransferrer works, it will duplicate the lessons tool if it already
   * exists.
   *
   * <p>Does not commit.
   *
   * @param sourceSite the source site
   * @param targetSite the target site
   */
  private Map<String, String> copyLessons(Site sourceSite, Site targetSite) {
    return transferCopyEntities(LESSONS_TOOL_ID, sourceSite.getId(), targetSite.getId(), true);
  }

  /**
   * Copy the webcontent tools from one site to another. This sets cleanup to be true since the way
   * the webcontent entitytransferrer works, it will not copy the data if the tool exists first.
   *
   * <p>Does not commit.
   *
   * @param sourceSite the source site
   * @param targetSite the target site
   */
  private Map<String, String> copyWebContent(Site sourceSite, Site targetSite) {
    return transferCopyEntities(WEB_CONTENT_TOOL_ID, sourceSite.getId(), targetSite.getId(), true);
  }

  /**
   * Copy a tool from one site to another.
   *
   * <p>Generally it is fine to set cleanup to false for everything. Special cases are handled
   * above.
   *
   * <p>Does not commit.
   *
   * @param tooLId the tool to copy
   * @param sourceSite the source site
   * @param targetSite the target site
   */
  private Map<String, String> copyTool(String toolId, Site sourceSite, Site targetSite) {
    return transferCopyEntities(toolId, sourceSite.getId(), targetSite.getId(), false);
  }

  /**
   * Copy tool properties.
   *
   * <p>Commits the change.
   *
   * @param toolId
   * @param sourceSite
   * @param targetSite
   */
  private void copyToolProperties(String toolId, Site sourceSite, Site targetSite) {

    ToolConfiguration sourceToolConfig = sourceSite.getToolForCommonId(toolId);
    ToolConfiguration targetToolConfig = targetSite.getToolForCommonId(toolId);

    if (sourceToolConfig == null || targetToolConfig == null) {
      // happens when tools havent been fully setup
      log.info(
          "copyToolProperties, toolId: {}, source siteId: {}, target siteId: {} tool not yet setup so properties cannot be copied, skipping",
          toolId,
          sourceSite.getId(),
          targetSite.getId());
      return;
    }

    Properties sourceToolProps = sourceToolConfig.getPlacementConfig();
    Properties targetToolProps = targetToolConfig.getPlacementConfig();

    log.debug("copyToolProperties, toolId: {}, source props: {}", toolId, sourceToolProps);
    log.debug("copyToolProperties, toolId: {}, target props: {}", toolId, targetToolProps);

    targetToolProps.putAll(sourceToolProps);

    log.debug(
        "copyToolProperties, toolId: {}, target props merged: {}",
        toolId,
        targetToolConfig.getPlacementConfig());

    sourceToolConfig.save();
    siteCreationHelper.saveSite(targetSite);
  }

  /**
   * Fetch a site given its id
   *
   * @param siteId
   * @return fresh instance of the persistent {@link Site}
   * @throws IdUnusedException
   */
  private Site rehydrateSite(String siteId) throws IdUnusedException {
    return this.siteService.getSite(siteId);
  }

  /**
   * Transfer a copy of all entities from another context for any entity producer that claims this
   * tool id.
   *
   * <p>Does not commit. This is the responsibility of the EntityTransferrer.
   *
   * @param toolId The tool id
   * @param sourceContext The context to import from
   * @param targetContext The context to import into
   */
  private Map<String, String> transferCopyEntities(
      String toolId, String sourceContext, String targetContext, boolean cleanup) {
    Map<String, String> transversalMap = new HashMap<>();
    log.debug(
        "transferCopyEntities, toolId: {}, sourceContext: {}, targetContext: {}",
        toolId,
        sourceContext,
        targetContext);

    // offer to all EntityProducers
    for (EntityProducer ep : entityManager.getEntityProducers()) {
      if (ep instanceof EntityTransferrer) {
        try {
          EntityTransferrer et = (EntityTransferrer) ep;

          // if this producer claims this tool id
          if (ArrayUtils.contains(et.myToolIds(), toolId)) {

            log.debug(
                "transferCopyEntities, entityTransferrer: {}, handles toolId: {}, sourceContext: {}, targetContext: {}",
                et.getClass().getName(),
                toolId,
                sourceContext,
                targetContext);

            Map<String, String> entityMap =
                transactionTemplate.execute(
                    new TransactionCallback<Map<String, String>>() {
                      @Override
                      public Map<String, String> doInTransaction(TransactionStatus status) {
                        return et.transferCopyEntities(
                            sourceContext,
                            targetContext,
                            new ArrayList<>(),
                            new ArrayList<>(),
                            cleanup);
                      }
                    });
            transversalMap.putAll(entityMap);
            transversalMap.putAll(
                siteCreationHelper.getDirectToolUrlEntityReferences(
                    toolId, sourceContext, targetContext));
          }
        } catch (Exception e) {
          log.info(
              "Error encountered while asking EntityTransfer to transferCopyEntities from: {} to: {}, {}",
              sourceContext,
              targetContext,
              e.getMessage());
        }
      }
    }
    return transversalMap;
  }

  /**
   * Helper to get the toolIds registered with LinkTool. LinkTool uses the keyword "linktool" to
   * identify them.
   *
   * @return Set of toolIds
   */
  private Set<String> getLinkToolIds() {
    Set<Tool> tools = this.toolManager.findTools(null, ImmutableSet.of("linktool"));
    Set<String> toolIds = new HashSet<>();
    toolIds.addAll(tools.stream().map(tool -> tool.getId()).collect(Collectors.toSet()));

    log.debug("getLinkToolIds: {}", toolIds);

    return toolIds;
  }
}
