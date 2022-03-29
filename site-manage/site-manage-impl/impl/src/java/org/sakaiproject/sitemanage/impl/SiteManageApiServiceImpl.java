package org.sakaiproject.sitemanage.impl;

import com.google.common.base.Enums;
import com.google.common.base.Strings;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.apache.commons.lang3.math.NumberUtils;
import org.sakaiproject.alias.api.AliasService;
import org.sakaiproject.authz.api.AuthzGroup;
import org.sakaiproject.authz.api.AuthzGroupService;
import org.sakaiproject.authz.api.AuthzPermissionException;
import org.sakaiproject.authz.api.GroupNotDefinedException;
import org.sakaiproject.authz.api.GroupProvider;
import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.coursemanagement.api.AcademicSession;
import org.sakaiproject.coursemanagement.api.CourseManagementService;
import org.sakaiproject.coursemanagement.api.CourseOffering;
import org.sakaiproject.coursemanagement.api.Enrollment;
import org.sakaiproject.coursemanagement.api.Meeting;
import org.sakaiproject.coursemanagement.api.Section;
import org.sakaiproject.entity.api.Entity;
import org.sakaiproject.entity.api.ResourceProperties;
import org.sakaiproject.exception.IdInvalidException;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.exception.IdUsedException;
import org.sakaiproject.exception.PermissionException;
import org.sakaiproject.id.api.IdManager;
import org.sakaiproject.lti.api.LTIService;
import org.sakaiproject.section.api.SectionManager;
import org.sakaiproject.site.api.SitePage;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.site.api.SiteService.SelectionType;
import org.sakaiproject.site.api.SiteService.SortType;
import org.sakaiproject.site.api.ToolConfiguration;
import org.sakaiproject.sitemanage.api.SiteManageApiService;
import org.sakaiproject.sitemanage.api.ToolCopyService;
import org.sakaiproject.sitemanage.api.UserNotificationProvider;
import org.sakaiproject.sitemanage.api.model.AcademicTerm;
import org.sakaiproject.sitemanage.api.model.Asset;
import org.sakaiproject.sitemanage.api.model.Gallery;
import org.sakaiproject.sitemanage.api.model.GuideQuestion;
import org.sakaiproject.sitemanage.api.model.GuideQuestion.Response;
import org.sakaiproject.sitemanage.api.model.GuidedSite;
import org.sakaiproject.sitemanage.api.model.RecommendedTool;
import org.sakaiproject.sitemanage.api.model.Roster;
import org.sakaiproject.sitemanage.api.model.Site;
import org.sakaiproject.sitemanage.api.model.Site.CreationInfo;
import org.sakaiproject.sitemanage.api.model.SiteRecommendation;
import org.sakaiproject.sitemanage.api.model.SiteType;
import org.sakaiproject.sitemanage.api.model.Template;
import org.sakaiproject.sitemanage.api.model.Testimonial;
import org.sakaiproject.sitemanage.api.model.Tool;
import org.sakaiproject.sitemanage.api.model.ToolFamily;
import org.sakaiproject.sitemanage.api.type.AssetType;
import org.sakaiproject.sitemanage.api.type.CreationType;
import org.sakaiproject.sitemanage.api.type.GuideQuestionType;
import org.sakaiproject.sitemanage.api.type.Order;
import org.sakaiproject.sitemanage.api.type.RosterOrder;
import org.sakaiproject.sitemanage.api.type.Sort;
import org.sakaiproject.sitemanage.impl.util.JsonUtil;
import org.sakaiproject.sitemanage.toolrecommendation.spi.ToolRecommendationScoreProvider;
import org.sakaiproject.sitemanage.toolrecommendation.spi.ToolRecommendationScoreProviderRegistry;
import org.sakaiproject.tool.api.SessionManager;
import org.sakaiproject.tool.api.ToolManager;
import org.sakaiproject.user.api.User;
import org.sakaiproject.user.api.UserDirectoryService;
import org.sakaiproject.user.api.UserNotDefinedException;

@Slf4j
/**
 * Implementation of the {@link SiteManageApiService}
 *
 * @todo there are a bunch of utility methods in here which could be moved out to make this less
 *     monolithic.
 */
public class SiteManageApiServiceImpl implements SiteManageApiService {

  @Setter private ServerConfigurationService serverConfigurationService;

  @Setter private ToolManager toolManager;

  @Setter private SiteService siteService;

  @Setter private SessionManager sessionManager;

  @Setter private SectionManager sectionManager;

  @Setter private CourseManagementService courseManagementService;

  @Setter private IdManager idManager;

  @Setter private GroupProvider groupProvider;

  @Setter private UserDirectoryService userDirectoryService;

  @Setter private UserNotificationProvider userNotificationProvider;

  @Setter private AuthzGroupService authzGroupService;

  @Setter private ToolCopyService toolCopyService;

  @Setter private AliasService aliasService;
  @Setter private LTIService ltiService;

  private static final Map<String, String> TEMPLATE_CRITERIA = ImmutableMap.of("template", "true");

  private static final String SITE_UPD_PERMISSION = "site.upd";

  private static final String SITE_SETUP_TOOL_ID = "sakai.sitesetup";
  private static final String MAILARCHIVE_TOOL_ID = "sakai.mailbox";

  private static final String LTI_TOOL_ID = "sakai.web.168";

  private static final String OVERVIEW_TOOL_ID = "sakai.overview";

  private static final String SYNOPTIC_SITE_INFO = "sakai.iframe.site";

  private static final String WEB_CONTENT_TOOL_ID = "sakai.iframe";

  private static final String RUTGERS_LINKTOOL_TOOL_ID = "sakai.rutgers.linktool";

  private static final String PORTAL_VISIBLE = "sakai-portal:visible";

  private static final Set<String> TOOLS_WITH_NO_TITLES =
      ImmutableSet.of(WEB_CONTENT_TOOL_ID, RUTGERS_LINKTOOL_TOOL_ID);

  // map of a tool to its synoptic tool
  private static final Map<String, String> SYNOPTIC_TOOL_MAP;

  static {
    Map<String, String> map = new HashMap<>();
    map.put("sakai.schedule", "sakai.summary.calendar");
    map.put("sakai.announcements", "sakai.synoptic.announcement");
    map.put("sakai.chat", "sakai.synoptic.chat");
    map.put("sakai.messages", "sakai.synoptic.messagecenter");
    map.put("sakai.forums", "sakai.synoptic.messagecenter");
    map.put("sakai.messagecenter", "sakai.synoptic.messagecenter");
    map.put("sakai.jforum.tool", "sakai.synoptic.jforum.tool");
    map.put("sakai.discussion", "sakai.synoptic.discussion");
    SYNOPTIC_TOOL_MAP = Collections.unmodifiableMap(map);
  }

  // LTI tools have the same 'common' ID but sequential internal IDs. We need to distinguish them so
  // we prefix them.
  private static final String LTI_TOOL_ID_PREFIX = LTI_TOOL_ID + "-";

  @Override
  public List<ToolFamily> getToolFamilies(String groupingFilter) {

    int n = this.getIntProperty("tool.families");
    log.debug("number of tool families: {}", n);

    List<ToolFamily> toolFamilies = new ArrayList<>();
    IntStream.rangeClosed(1, n)
        .forEach(
            i -> {
              ToolFamily tf = getToolFamily(i);
              toolFamilies.add(tf);
            });

    // retain only those that match the filter
    if (StringUtils.isNotBlank(groupingFilter)) {
      toolFamilies.removeIf(tf -> !StringUtils.equals(tf.getGrouping(), groupingFilter));
    }

    return toolFamilies;
  }

  @Override
  public ToolFamily getToolFamily(int id) {

    int n = this.getIntProperty("tool.families");
    if (n == 0 || id > n) {
      return null;
    }

    ToolFamily tf = new ToolFamily();
    tf.setId(id);
    tf.setName(this.getStringProperty("tool.family." + id + ".name"));
    tf.setIcon(this.getStringProperty("tool.family." + id + ".icon"));
    tf.setGrouping(this.getStringProperty("tool.family." + id + ".grouping"));

    // TODO change to List?
    String[] toolIds = this.serverConfigurationService.getStrings("tool.family." + id + ".tools");
    tf.setTools(toolIds);

    log.debug("Tool family: {}", tf);

    return tf;
  }

  @Override
  public List<Tool> getTools(List<String> toolIds, String siteType, Order order, Sort sort) {

    // get all tools known to Sakai
    // optionally filtered by sitetype (ie category)
    Set<String> categories = new HashSet<>();
    if (StringUtils.isNotBlank(siteType)) {
      categories.add(siteType);
    }

    Set<org.sakaiproject.tool.api.Tool> sakaiTools =
        this.toolManager.findTools(categories, Collections.emptySet());

    // remove hidden/stealthed tools (but leave visibleTools)
    Set<String> hiddenTools = getHiddenTools();
    sakaiTools.removeIf(t -> hiddenTools.contains(t.getId()));

    // convert all to Tool
    List<Tool> tools =
        sakaiTools.stream().map(t -> this.toTool(t, false)).collect(Collectors.toList());

    // get plugin tools as well
    List<Tool> pluginTools = this.getAllPluginTools();
    tools.addAll(pluginTools);

    // add the overview tool
    tools.add(this.getOverviewTool(false));

    // filter to just the requested tools
    if (toolIds != null && !toolIds.isEmpty()) {
      tools = tools.stream().filter(t -> toolIds.contains(t.getId())).collect(Collectors.toList());
    }

    // order the tools
    if (order == Order.NAME) {
      tools.sort(Tool.BY_TOOL_NAME);
    }
    if (order == Order.POPULARITY) {
      tools.sort(Tool.BY_TOOL_POPULARITY);
    }

    // sort the tools (ASC is default so only interested in DESC)
    if (sort == Sort.DESC) {
      Collections.reverse(tools);
    }

    return tools;
  }

  /**
   * Get the plugin/LTI tools associated with a site.
   *
   * @return the IDs of the plugin tools. Note that these are ONLY the IDs according to LTI, they
   *     are not prefixed.
   */
  private Set<String> getPluginToolsForSite(String siteId) {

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

  /**
   * Get all plugin/LTI tools available
   *
   * @return
   */
  private List<Tool> getAllPluginTools() {
    List<Tool> tools = new ArrayList<>();

    // have to use this call as the getTools call requires a toolContext...
    List<Map<String, Object>> ltiTools = this.ltiService.getToolsDao(null, null, 0, 0, null, true);

    log.debug("getAllPluginTools, ltiTools: {}", ltiTools);

    for (Map<String, Object> ltiTool : ltiTools) {

      log.debug("getAllPluginTools, ltiTool: {}", ltiTool);

      // if we have a siteId for the LTI tool, exclude it
      if (StringUtils.isNotBlank(Objects.toString(ltiTool.get(LTIService.LTI_SITE_ID), ""))) {
        continue;
      }

      // exclude stealthed LTI tools
      if (StringUtils.equals(Objects.toString(ltiTool.get(LTIService.LTI_VISIBLE)), "1")) {
        continue;
      }

      Tool tool = this.toTool(ltiTool, false);
      tools.add(tool);
    }

    log.debug("getAllPluginTools, rval: {}", tools);
    return tools;
  }

  /**
   * Helper to get the list of tools that are configured as required in sakai.properties
   *
   * @return
   */
  private Set<String> getRequiredTools() {

    Set<org.sakaiproject.tool.api.Tool> sakaiTools =
        this.toolManager.findTools(new HashSet<>(), Collections.emptySet());

    // Note, this does not currently cater for plugin tools being required.

    Set<String> requiredTools = new HashSet<>();
    sakaiTools.forEach(
        sakaiTool -> {
          boolean required = this.getBooleanProperty("tool.required-" + sakaiTool.getId());
          if (required) {
            requiredTools.add(sakaiTool.getId());
          }
        });
    return requiredTools;
  }

  @Override
  public Tool getTool(String toolId) {

    Tool tool = null;

    // LTI tool?
    if (StringUtils.startsWith(toolId, LTI_TOOL_ID)) {
      // our pattern for LTI tools is to append -ID to the tool_id, so extract out just the ID
      String id = StringUtils.removeStart(toolId, LTI_TOOL_ID_PREFIX);

      if (NumberUtils.isParsable(id)) {
        Long ltiToolId = NumberUtils.toLong(id);
        // again we must call this dao method instead of the getTool method to bypass the
        // ToolContext requirement in BaseLTIService
        // also note that the true param says we are admin and gets around some other checks. Seems
        // like a security hole.
        Map<String, Object> ltiToolData = ltiService.getToolDao(ltiToolId, null, true);

        tool = toTool(ltiToolData, true);
      }

      // overview?
    } else if (StringUtils.equals(toolId, OVERVIEW_TOOL_ID)) {
      tool = this.getOverviewTool(true);

    } else {
      // standard Sakai tool
      org.sakaiproject.tool.api.Tool sakaiTool = this.toolManager.getTool(toolId);
      tool = toTool(sakaiTool, true);
    }

    return tool;
  }

  @Override
  public List<Template> getTemplates(String siteType, Order order, Sort sort) {

    List<org.sakaiproject.site.api.Site> sakaiSites =
        this.siteService.getSites(
            SelectionType.ANY, siteType, null, TEMPLATE_CRITERIA, SortType.NONE, null);

    List<Template> templates =
        sakaiSites.stream().map(s -> this.toTemplate(s, false)).collect(Collectors.toList());

    // order the templates
    if (order == Order.NAME) {
      templates.sort(Template.BY_TEMPLATE_NAME);
    }
    if (order == Order.POPULARITY) {
      templates.sort(Template.BY_TEMPLATE_POPULARITY);
    }

    // sort the templates (ASC is default so only interested in desc)
    if (sort == Sort.DESC) {
      Collections.reverse(templates);
    }

    return templates;
  }

  @Override
  public Template getTemplate(String siteId) throws IdUnusedException {
    org.sakaiproject.site.api.Site sakaiSite = rehydrateSite(siteId);

    // check this is a template
    boolean isTemplate = BooleanUtils.toBoolean(this.getSiteProperty(sakaiSite, "template"));
    if (!isTemplate) {
      throw new IdUnusedException("Site: " + siteId + " is not a template");
    }
    return this.toTemplate(sakaiSite, true);
  }

  @Override
  public List<GuideQuestion> getGuideQuestions() {

    int n = this.getIntProperty("guide.questions");
    List<GuideQuestion> questions = new ArrayList<>();

    log.debug("num questions: " + n);

    IntStream.rangeClosed(1, n)
        .forEach(
            i -> {
              GuideQuestion q = getGuideQuestion(i);
              questions.add(q);
            });

    return questions;
  }

  @Override
  public Site getSite(String siteId) throws IdUnusedException {
    org.sakaiproject.site.api.Site sakaiSite = rehydrateSite(siteId);
    return this.toSite(sakaiSite);
  }

  @Override
  public List<Site> getSites(Integer term, String userEid, int perPage, int pageNum)
      throws UserNotDefinedException {

    ensureSession();

    // get all user sites
    List<org.sakaiproject.site.api.Site> sakaiSites = this.siteService.getUserSites();

    log.debug("sakaiSites.size: " + sakaiSites.size());

    // filter to only those the user is a maintainer of
    if (StringUtils.isNotBlank(userEid)) {
      final User filterUser = this.userDirectoryService.getUserByEid(userEid);
      sakaiSites.removeIf(
          sakaiSite ->
              !sakaiSite.getUsersIsAllowed(SITE_UPD_PERMISSION).contains(filterUser.getId()));
    }

    // TODO filter to academic term

    log.debug("sakaiSites.size after filtering: " + sakaiSites.size());

    // convert
    return sakaiSites.stream().map(s -> this.toSite(s)).collect(Collectors.toList());
  }

  /**
   * Determine what families the tool belongs to based on the tool family config
   *
   * @param toolId
   * @return
   */
  private List<Integer> getFamiliesForToolId(String toolId) {
    List<ToolFamily> families = this.getToolFamilies(null);

    List<Integer> rval = new ArrayList<>();

    families.forEach(
        f -> {
          if (ArrayUtils.contains(f.getTools(), toolId)) {
            rval.add(f.getId());
          }
        });

    return rval;
  }

  /**
   * Map a tool
   *
   * @param sakaiTool the {@link org.sakaiproject.tool.api.Tool}
   * @param extendedInfo if extended info is to be included
   * @return
   */
  private Tool toTool(org.sakaiproject.tool.api.Tool sakaiTool, boolean extendedInfo) {

    if (sakaiTool == null) {
      return null;
    }

    Tool tool = new Tool();
    Properties props = sakaiTool.getRegisteredConfig();

    tool.setId(sakaiTool.getId());
    tool.setName(sakaiTool.getTitle());
    tool.setDescription(sakaiTool.getDescription());
    tool.setPopularity(this.getIntProperty("tool.popularity-" + sakaiTool.getId()));

    tool.setIcon((String) props.get("icon"));
    tool.setCore(Boolean.parseBoolean((String) props.get("core")));
    tool.setRequired(Boolean.parseBoolean((String) props.get("required")));

    tool.setFamilies(this.getFamiliesForToolId(sakaiTool.getId()));

    tool.setSubname((String) props.get("subName"));
    tool.setLongDescription((String) props.get("longDescription"));

    if (extendedInfo) {

      tool.setTestimonials(
          JsonUtil.deserialiseList((String) props.get("testimonials"), Testimonial.class));
      tool.setGallery(JsonUtil.deserialiseList((String) props.get("gallery"), Gallery.class));
    }

    return tool;
  }

  /**
   * Map an LTI tool. Note that the ID of the tool is of the form sakai.web.168-ID
   *
   * @param ltiTool the data for the LTI tool.
   * @param extendedInfo if extended info is to be included
   * @return
   */
  private Tool toTool(Map<String, Object> ltiTool, boolean extendedInfo) {

    if (ltiTool == null || ltiTool.isEmpty()) {
      return null;
    }

    Tool tool = new Tool();

    // so that we can address these tools individually, they are of the format sakai.web.168-ID
    String ltiToolId = LTI_TOOL_ID_PREFIX + Objects.toString(ltiTool.get(LTIService.LTI_ID));

    tool.setId(ltiToolId);
    tool.setName(Objects.toString(ltiTool.get(LTIService.LTI_TITLE), null));
    tool.setIcon(Objects.toString(ltiTool.get(LTIService.LTI_FA_ICON), null));
    tool.setDescription(Objects.toString(ltiTool.get(LTIService.LTI_DESCRIPTION), null));

    tool.setPopularity(this.getIntProperty("tool.popularity-" + ltiToolId));
    tool.setCore(this.getBooleanProperty("tool.core-" + ltiToolId));
    tool.setRequired(this.getBooleanProperty("tool.required-" + ltiToolId));
    tool.setFamilies(this.getFamiliesForToolId(ltiToolId));

    // also from sakai.properties for lti tools
    tool.setSubname(this.getStringProperty("tool.subname-" + ltiToolId));
    tool.setLongDescription(this.getStringProperty("tool.longdescription-" + ltiToolId));

    if (extendedInfo) {

      // testimonials
      tool.setTestimonials(getTestimonialsForTool(ltiToolId));

      // gallery
      tool.setGallery(getGalleryForTool(ltiToolId));
    }

    return tool;
  }

  /**
   * Map a template
   *
   * @param sakaiSite the {@link org.sakaiproject.site.api.Site}
   * @param extendedInfo if extended info is to be included
   * @return
   */
  private Template toTemplate(org.sakaiproject.site.api.Site sakaiSite, boolean extendedInfo) {

    if (sakaiSite == null) {
      return null;
    }

    Template template = new Template();
    template.setId(sakaiSite.getId());
    template.setName(sakaiSite.getTitle());
    template.setDescription(sakaiSite.getShortDescription());
    template.setIcon(getSiteProperty(sakaiSite, Template.SITE_PROPERTY_ICON));
    template.setPopularity(this.getTemplatePopularity());
    String longDesc = sakaiSite.getDescription();
    if (longDesc != null) longDesc = longDesc.replaceAll("\r\n", "");
    template.setLongDescription(longDesc);

    if (extendedInfo) {

      template.setTestimonials(
          JsonUtil.deserialiseList(
              JsonUtil.cleanJson(getSiteProperty(sakaiSite, Template.SITE_PROPERTY_TESTIMONIALS)),
              Testimonial.class));
      template.setGallery(
          JsonUtil.deserialiseList(
              JsonUtil.cleanJson(getSiteProperty(sakaiSite, Template.SITE_PROPERTY_GALLERY)),
              Gallery.class));
    }

    return template;
  }

  /**
   * Map a site
   *
   * @param sakaiSite the {@link org.sakaiproject.site.api.Site}
   * @return
   */
  private Site toSite(org.sakaiproject.site.api.Site sakaiSite) {

    if (sakaiSite == null) {
      return null;
    }

    Site site = new Site();
    site.setId(sakaiSite.getId());
    site.setCreator(sakaiSite.getCreatedBy().getDisplayId());
    site.setPublished(sakaiSite.isPublished());
    site.setType(sakaiSite.getType());
    site.setName(sakaiSite.getTitle());
    site.setTerm(getTermForSite(sakaiSite)); // TODO check this
    site.setRosters(getRostersForSite(sakaiSite)); // TODO check this
    site.setCreationInfo(getSiteCreationInfo(sakaiSite)); // TODO check this
    site.setTools(getToolsInSite(sakaiSite));

    log.debug("Site: " + site);

    return site;
  }

  /**
   * Get a list of tools in the site
   *
   * @param sakaiSite
   * @return
   */
  private Set<String> getToolsInSite(org.sakaiproject.site.api.Site sakaiSite) {
    Set<String> tools = new TreeSet<>();

    // get the tool from from the site via the pages
    List<SitePage> pages = sakaiSite.getPages();
    List<ToolConfiguration> toolConfigs = new ArrayList<>();
    pages
        .stream()
        .forEach(
            p -> {
              toolConfigs.addAll(p.getTools());
            });
    toolConfigs
        .stream()
        .forEach(
            c -> {
              tools.add(c.getToolId());
            });

    // add overview tool if it exists
    if (hasOverviewTool(sakaiSite)) {
      tools.add(OVERVIEW_TOOL_ID);
    }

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
                            config
                                .getPlacementConfig()
                                .getProperty(
                                    org.sakaiproject.site.api.Site.LTI_PLUGIN_TOOL_ID, "")))
                .findFirst()
                .isPresent()) {
              tools.add(LTI_TOOL_ID_PREFIX + ltiToolId);
            }
          });
    }

    log.debug("Tools in site {}: {}", sakaiSite.getId(), tools);

    return tools;
  }

  private GuideQuestion getGuideQuestion(int questionId) {
    GuideQuestion question = new GuideQuestion();
    List<Response> responses = new ArrayList<>();

    question.setId(String.valueOf(questionId));
    question.setPrompt(this.getStringProperty("guide.question." + questionId + ".prompt"));
    question.setType(
        Enums.getIfPresent(
                GuideQuestionType.class,
                StringUtils.upperCase(
                    Strings.nullToEmpty(
                        this.getStringProperty("guide.question." + questionId + ".type"))))
            .orNull());
    question.setRequired(this.getBooleanProperty("guide.question." + questionId + ".required"));

    int numResponses = this.getIntProperty("guide.question." + questionId + ".responses");

    log.debug("num responses: {}", numResponses);

    IntStream.rangeClosed(1, numResponses)
        .forEach(
            responseId -> {
              Response r = getGuideQuestionResponse(questionId, responseId);
              responses.add(r);
            });

    question.setResponses(responses);

    log.debug("question: {}", question);

    return question;
  }

  private Response getGuideQuestionResponse(int questionId, int responseId) {
    Response response = new Response();

    log.debug("getGuideQuestionResponse questionId: {}", questionId);
    log.debug("getGuideQuestionResponse responseId: {}", responseId);

    response.setId(
        this.getStringProperty("guide.question." + questionId + ".response." + responseId + ".id"));
    response.setText(
        this.getStringProperty(
            "guide.question." + questionId + ".response." + responseId + ".text"));
    response.setValue(
        this.getStringProperty(
            "guide.question." + questionId + ".response." + responseId + ".value"));

    // note that we don't include tools here as that is used once we have the questions and response
    // ids

    log.debug("getGuideQuestionResponse: {}", response);

    return response;
  }

  public void init() {}

  public void destroy() {
    // empty until we have a reason for it not to be
  }

  /**
   * Helper for checking auth.
   *
   * @throws SecurityException if not logged in
   */
  private void ensureSession() {
    String currentUserId = this.sessionManager.getCurrentSessionUserId();
    if (StringUtils.isBlank(currentUserId)) {
      throw new SecurityException("Must be logged in");
    }
  }

  /**
   * Get current user eid
   *
   * @throws SecurityException if not logged in.
   */
  private String getCurrentUserEid() {

    // because this returns the anon user if not logged in, we first check there is a valid session
    ensureSession();
    User user = this.userDirectoryService.getCurrentUser();
    return user.getEid();
  }

  /**
   * Get the recommendation score for a template. TODO complete this stub
   *
   * @return
   */
  private int getTemplatePopularity() {
    return 100;
  }

  /**
   * Wrapper to get a value from sakai.properties. Returns null if not defined (rather than empty
   * string).
   *
   * @param property
   * @return
   */
  private String getStringProperty(String property) {
    return StringUtils.defaultIfBlank(this.serverConfigurationService.getString(property), null);
  }

  /**
   * Wrapper to get a value from sakai.properties. Returns false if not defined.
   *
   * @param property
   * @return
   */
  private boolean getBooleanProperty(String property) {
    return this.serverConfigurationService.getBoolean(property, false);
  }

  /**
   * Wrapper to get a value from sakai.properties. Returns 0 if not defined.
   *
   * @param property
   * @return
   */
  private int getIntProperty(String property) {
    return this.serverConfigurationService.getInt(property, 0);
  }

  @Override
  public List<Roster> getRosters(String term, String instructorEid, RosterOrder order, Sort sort) {

    String currentUserEid = getCurrentUserEid();

    // get the groups for this user
    // return value is group id mapped to their role in the group (ie Instructor/Student)
    Map<String, String> groupRoleMap = this.groupProvider.getGroupRolesForUser(currentUserEid);
    if (groupRoleMap == null) {
      log.debug("No groups for user {}", currentUserEid);
      return Collections.emptyList();
    }

    log.debug("getRosters, groups and roles: {}", groupRoleMap);

    // remove all the ones that are not to be returned according to permissions
    // this is the same check as per SiteAction
    Set<String> allowedRoles = this.getAllowedRoles();

    log.debug("getRosters, allowedRoles: {}", allowedRoles);

    groupRoleMap
        .entrySet()
        .removeIf(
            entry ->
                !StringUtils.equalsAnyIgnoreCase(
                    entry.getValue(),
                    Arrays.copyOf(allowedRoles.toArray(), allowedRoles.size(), String[].class)));

    log.debug("getRosters, filtered groups and roles: {}", groupRoleMap);

    // now get the sections
    Set<String> groups = groupRoleMap.keySet();

    Set<Section> sections = new HashSet<>();
    groups.forEach(
        groupEid -> {
          Section section = this.courseManagementService.getSection(groupEid);
          sections.add(section);
        });

    // only interested in active sections
    // ie attached to an academic session which is active
    List<AcademicTerm> activeAcademicTerms = this.getAcademicTerms(true);

    if (activeAcademicTerms.isEmpty()) {
      log.info("There are no active academic terms and therefore no active rosters");
      return Collections.emptyList();
    }

    List<String> activeAcademicTermIds =
        activeAcademicTerms.stream().map(AcademicTerm::getId).collect(Collectors.toList());

    // filter for active sections
    Set<Section> activeSections = new HashSet<>();
    sections.forEach(
        section -> {
          CourseOffering courseOffering =
              this.courseManagementService.getCourseOffering(section.getCourseOfferingEid());
          if (courseOffering != null) {
            String academicSessionEid = courseOffering.getAcademicSession().getEid();
            if (activeAcademicTermIds.contains(academicSessionEid)) {
              activeSections.add(section);
            }
          }
        });

    // map
    List<Roster> rosters = sections.stream().map(s -> toRoster(s)).collect(Collectors.toList());

    // filter by specified term
    if (StringUtils.isNotBlank(term)) {
      rosters.removeIf(r -> !StringUtils.equalsIgnoreCase(r.getTerm(), term));
    }

    // filter by instructor
    if (StringUtils.isNotBlank(instructorEid)) {
      rosters.removeIf(r -> !r.getInstructors().contains(instructorEid));
    }

    // order
    if (order != null) {
      switch (order) {
        case COURSE:
          rosters.sort(Roster.BY_COURSE);
          break;
        case COURSE_MNEMONIC_SECTION:
          rosters.sort(Roster.BY_COURSE_THEN_MNEMONIC_THEN_SECTION);
          break;
        case COURSE_SECTION_MNEMONIC:
          rosters.sort(Roster.BY_COURSE_THEN_SECTION_THEN_MNEMONIC);
          break;
        case MNEMONIC:
          rosters.sort(Roster.BY_MNEMONIC);
          break;
        case MNEMONIC_COURSE_SECTION:
          rosters.sort(Roster.BY_MNEMONIC_THEN_COURSE_THEN_SECTION);
          break;
        case MNEMONIC_SECTION_COURSE:
          rosters.sort(Roster.BY_MNEMONIC_THEN_SECTION_THEN_COURSE);
          break;
        case SECTION:
          rosters.sort(Roster.BY_SECTION);
          break;
        case SECTION_COURSE_MNEMONIC:
          rosters.sort(Roster.BY_SECTION_THEN_COURSE_THEN_MNEMONIC);
          break;
        case SECTION_MNEMONIC_COURSE:
          rosters.sort(Roster.BY_SECTION_THEN_MNEMONIC_THEN_COURSE);
          break;
        default:
          // nothing
          break;
      }
    }

    // sort
    if (sort == Sort.DESC) {
      Collections.reverse(rosters);
    }

    return rosters;
  }

  @Override
  public Roster getRoster(String id) {
    Section section = this.courseManagementService.getSection(id);
    return this.toRoster(section);
  }

  @Override
  public List<AcademicTerm> getAcademicTerms(boolean onlyActive) {

    // An AcademicSession does not provide a current flag so we need to make two calls to determine
    // currency of an academic session
    List<AcademicSession> sessions = this.courseManagementService.getAcademicSessions();
    List<String> activeSessionIds =
        this.courseManagementService
            .getCurrentAcademicSessions()
            .stream()
            .map(AcademicSession::getEid)
            .collect(Collectors.toList());

    List<AcademicTerm> terms =
        sessions.stream().map(s -> toAcademicTerm(s)).collect(Collectors.toList());

    // find active
    terms.forEach(
        t -> {
          if (activeSessionIds.contains(t.getId())) {
            t.setActive(true);
          }
        });

    // keep active terms
    if (onlyActive) {
      terms.removeIf(t -> !t.isActive());
    }

    // sort terms ascending
    Collections.reverse(terms);

    return terms;
  }

  /** Get an academic term by its eid */
  private AcademicTerm getAcademicTerm(String termEid) {

    AcademicSession session = this.courseManagementService.getAcademicSession(termEid);

    if (session == null) {
      return null;
    }

    return toAcademicTerm(session);
  }

  @Override
  public Site createSite(Site site)
      throws IdUnusedException, PermissionException, IdInvalidException, IdUsedException,
          GroupNotDefinedException, AuthzPermissionException {

    ensureSession();

    log.debug("Create site: {}", site);

    String id = this.idManager.createUuid();

    org.sakaiproject.site.api.Site newSakaiSite =
        this.siteService.addSite(id, site.getType().toString());
    this.siteService.save(newSakaiSite);

    // TODO wrap all of this in an exception handler and delete the site if anything errors
    // then rethrow the exception up to the caller
    // we have to save many times here since stuff has to exist before we use it

    // fetch a hydrated copy
    newSakaiSite = rehydrateSite(id);

    // set base data including the set of Sakai tools
    setSiteData(newSakaiSite, site);
    this.siteService.save(newSakaiSite);
    newSakaiSite = rehydrateSite(id);

    setSiteCreationInfo(newSakaiSite, site);
    this.siteService.save(newSakaiSite);
    newSakaiSite = rehydrateSite(id);

    // this has to be done after the site is created because the site has to exist
    updateSiteRosters(id, site.getRosters());
    this.siteService.save(newSakaiSite);
    newSakaiSite = rehydrateSite(id);

    // also has to be done after site is created because the LTI service commits the site
    updatePluginTools(id, site.getTools(), site);
    newSakaiSite = rehydrateSite(id);

    // copy the tools as required (also after site is created)
    copyToolsAsRequired(newSakaiSite, site.getCreationInfo());
    newSakaiSite = rehydrateSite(id);

    // re-order the tools to match the source site page order
    reorderTools(newSakaiSite, site);
    newSakaiSite = rehydrateSite(id);

    // add mailarchive alias if tool is selected
    if (site.getTools().contains(MAILARCHIVE_TOOL_ID)) addSiteEmailAlias(newSakaiSite);

    // Note, we don't necessarily need a save here since all the above methods do it.

    log.debug(
        "Hydrated site: {}",
        ToStringBuilder.reflectionToString(newSakaiSite, ToStringStyle.MULTI_LINE_STYLE));

    String termName = "";
    String termEid = site.getTerm();
    if (termEid != null) {
      AcademicTerm term = getAcademicTerm(termEid);
      if (term != null) {
        termName = term.getName();
      }
    }

    boolean courseSite = "course".equals(site.getType());
    List<String> rosters = new ArrayList<>(site.getRosters());
    Collections.sort(rosters);

    // get the request email from configuration
    String requestEmail = getSetupRequestEmailAddress();
    User currentUser = userDirectoryService.getCurrentUser();
    boolean sendToRequestEmail =
        serverConfigurationService.getBoolean("site.setup.creation.notification", true);
    boolean sendToUser =
        serverConfigurationService.getBoolean("site.setup.creation.notification.user", true);
    if (requestEmail != null && currentUser != null && (sendToRequestEmail || sendToUser)) {
      userNotificationProvider.notifySiteCreation(
          newSakaiSite,
          rosters,
          courseSite,
          termName,
          requestEmail,
          sendToRequestEmail,
          sendToUser);
    }

    return toSite(newSakaiSite);
  }

  // Copied from SiteAction
  private String getSetupRequestEmailAddress() {
    String from = serverConfigurationService.getString("setup.request", null);
    if (from == null) {
      from = "postmaster@".concat(serverConfigurationService.getServerName());
      log.warn(this + " - no 'setup.request' in configuration, using: " + from);
    }
    return from;
  }

  private void reorderTools(org.sakaiproject.site.api.Site targetSite, Site site)
      throws IdUnusedException, PermissionException {
    if (CreationType.CREATION_TYPES_BASED_ON_SITE.contains(site.getCreationInfo().getMethod())) {
      org.sakaiproject.site.api.Site sourceSite =
          this.siteService.getSite(site.getCreationInfo().getTemplateId());
      // Check if source site uses custom ordering, if not then we don't care about re-ordering
      if (targetSite != null && sourceSite != null && sourceSite.isCustomPageOrdered()) {
        log.debug(
            "reorderTools, reordering pages on target site since source site had customPageOrdering set to true");
        log.debug(
            "reorderTools, source site page order: {}",
            sourceSite
                .getOrderedPages()
                .stream()
                .map(SitePage::getTitle)
                .collect(Collectors.toList()));
        log.debug(
            "reorderTools, target site page order before reorder: {}",
            targetSite
                .getOrderedPages()
                .stream()
                .map(SitePage::getTitle)
                .collect(Collectors.toList()));
        targetSite.setCustomPageOrdered(true);
        List<String> orderedSourcePageIds =
            sourceSite.getOrderedPages().stream().map(SitePage::getId).collect(Collectors.toList());
        List<String> orderedTargetPageIds = new ArrayList<>();

        // As we go through the source page ids in-order we try to find the page
        // on the target site that contains in properties the id for the source
        // page we are currently iterating on.  This lets us construct an ordered
        // list of pages on the target site that we can base the reordering on.
        orderedSourcePageIds
            .stream()
            .map(
                id ->
                    targetSite
                        .getOrderedPages()
                        .stream()
                        .filter(
                            page ->
                                id.equals(page.getProperties().getProperty(SitePage.CREATED_FROM)))
                        .findFirst())
            .filter(targetPage -> (targetPage.isPresent()))
            .forEachOrdered(
                targetPage -> {
                  orderedTargetPageIds.add(targetPage.get().getId());
                });
        for (int i = 0; i < orderedTargetPageIds.size(); i++) {
          SitePage targetPage = targetSite.getPage(orderedTargetPageIds.get(i));
          targetPage.setPosition(i);
          targetPage.getProperties().removeProperty(SitePage.CREATED_FROM);
        }
        this.siteService.save(targetSite);
        log.debug(
            "reorderTools, target site page order after reorder: {}",
            targetSite
                .getOrderedPages()
                .stream()
                .map(SitePage::getTitle)
                .collect(Collectors.toList()));
      }
    }
  }

  @Override
  public Site updateSite(Site site)
      throws IdUnusedException, PermissionException, IdInvalidException, IdUsedException,
          GroupNotDefinedException, AuthzPermissionException {

    ensureSession();

    log.debug("Update site: {}", site);

    String siteId = site.getId();

    org.sakaiproject.site.api.Site existingSakaiSite = rehydrateSite(siteId);

    // set base data including the set of Sakai tools and rehydrate
    setSiteData(existingSakaiSite, site);
    existingSakaiSite = rehydrateSite(siteId);

    // update rosters and rehydrate
    updateSiteRosters(siteId, site.getRosters());
    existingSakaiSite = rehydrateSite(siteId);

    // update LTI tools and rehydrate
    updatePluginTools(siteId, site.getTools(), site);
    existingSakaiSite = rehydrateSite(siteId);

    this.siteService.save(existingSakaiSite);

    // handle mailarchive alias
    if (site.getTools().contains(MAILARCHIVE_TOOL_ID)) addSiteEmailAlias(existingSakaiSite);
    else removeSiteEmailAlias(existingSakaiSite);

    // fetch a hydrated copy
    org.sakaiproject.site.api.Site updatedSite = rehydrateSite(existingSakaiSite.getId());
    log.debug(
        "Hydrated site: {}",
        ToStringBuilder.reflectionToString(updatedSite, ToStringStyle.MULTI_LINE_STYLE));

    return toSite(updatedSite);
  }

  @Override
  public SiteRecommendation getRecommendations(GuidedSite site, Order order, Sort sort) {

    log.debug("getRecommendations: site: {}", site);

    // get registered and configured providers for the site type we are creating
    Map<ToolRecommendationScoreProvider, Integer> providers =
        this.getToolRecommendationProviders(site.getType());

    Map<String, Integer> overallScores = new HashMap<>();

    // call each provider and determine scores
    providers.forEach(
        (provider, weighting) -> {
          Map<String, Integer> providerScores = provider.getRecommendationScores(site);
          log.debug("getRecommendations provider: {}, scores: {}", provider, providerScores);

          providerScores.forEach(
              (toolId, score) -> {
                log.debug(
                    "getRecommendations provider: {}, toolId: {}, score: {}",
                    provider,
                    toolId,
                    score);

                // if no mapping exists, use 0 as the baseline
                Integer oldValue = overallScores.getOrDefault(toolId, 0);
                Integer newValue = computeScore(oldValue, score, weighting);

                log.debug(
                    "getRecommendations provider: {}, toolId: {}, oldValue: {}, score: {}, weighting: {}, newValue: {}",
                    provider,
                    toolId,
                    oldValue,
                    score,
                    weighting,
                    newValue);

                overallScores.put(toolId, newValue);
              });
        });

    log.debug("getRecommendations: overallScores: {}", overallScores);

    // create recommendations
    List<RecommendedTool> recommendedTools = new ArrayList<>();

    overallScores.forEach(
        (toolId, score) -> {
          recommendedTools.add(
              this.toRecommendedTool(toolId, score, !site.getGuideSelections().isEmpty()));
        });

    // order the tools
    if (order == Order.RECOMMENDATION_SCORE) {
      recommendedTools.sort(RecommendedTool.BY_RECOMMENDATION_SCORE);
    }

    // sort the tools (ASC is default so only interested in desc)
    if (sort == Sort.DESC) {
      Collections.reverse(recommendedTools);
    }

    // return overall
    SiteRecommendation rval = new SiteRecommendation();
    rval.setSite(site);
    rval.setRecommendedTools(recommendedTools);
    rval.setOrder(order);
    rval.setSort(sort);

    return rval;
  }

  @Override
  public List<SiteType> getSiteTypes() {

    // site types come from sakai.sitesetup.xml tool registration.
    org.sakaiproject.tool.api.Tool sakaiTool = this.toolManager.getTool(SITE_SETUP_TOOL_ID);
    Properties props = sakaiTool.getRegisteredConfig();
    List<String> siteTypes = splitCsv((String) props.get("siteTypes"));

    log.debug("getSiteTypes props: {}", props);
    log.debug("getSiteTypes siteTypes: {}", siteTypes);

    // magic sakai property to determine what types are 'course' types
    List<String> courseSiteTypes = splitCsv(this.getStringProperty("courseSiteType"));

    List<SiteType> rval = new ArrayList<>();

    siteTypes.forEach(
        siteType -> {
          SiteType type = new SiteType();
          type.setId(siteType);
          type.setCourse(courseSiteTypes.contains(siteType));
          type.setName(this.getStringProperty(siteType + "SiteTypeName"));
          type.setDescription(this.getStringProperty(siteType + "SiteTypeDescription"));
          rval.add(type);
        });

    return rval;
  }

  @Override
  public void updateSiteRosters(String siteId, Set<String> rosters)
      throws GroupNotDefinedException, AuthzPermissionException {

    log.debug("updateSiteRosters, siteId: {}, rosters: {}", siteId, rosters);

    // Adding rosters goes via the Authzgroupservice.
    // The string of rosters is repacked

    String siteReference = this.siteService.siteReference(siteId);
    AuthzGroup siteRealm = this.authzGroupService.getAuthzGroup(siteReference);

    String newRostersString = groupProvider.packId(rosters.stream().toArray(String[]::new));

    siteRealm.setProviderGroupId(newRostersString);
    authzGroupService.save(siteRealm);
  }

  private void copyToolsAsRequired(
      final org.sakaiproject.site.api.Site sakaiSite, final CreationInfo creationInfo) {

    if (sakaiSite == null || creationInfo == null) {
      log.warn("Cannot copy tools, no data provided");
      return;
    }

    log.debug("copyToolsAsRequired, sakaiSite: {}", sakaiSite.getId());
    log.debug("copyToolsAsRequired, creationInfo: {}", creationInfo);

    // check creation type
    CreationType creationType = creationInfo.getMethod();
    if (!CreationType.CREATION_TYPES_BASED_ON_SITE.contains(creationType)) {
      log.info(
          "New site: {} is not based on another site so no tools to be copied. Creation type: {}",
          sakaiSite.getId(),
          creationType);
      return;
    }

    // get tools in new site that we want to copy content for
    Set<String> toolIds = getToolsInSite(sakaiSite);
    log.debug("copyToolsAsRequired, toolIds: {}", toolIds);

    this.toolCopyService.copyTools(creationInfo.getTemplateId(), sakaiSite.getId(), toolIds);
  }

  /**
   * Handles the updating of plugin tools in a site. Because the LTI service commits, the site has
   * to exist. You must also ensure that the site is hydrated after this call completes.
   *
   * @param siteId
   * @param toolIds
   */
  private void updatePluginTools(String siteId, Set<String> toolIds, Site site)
      throws IdUnusedException, PermissionException {

    // only want the ones that are LTI tools
    // and then pull the prefix off each
    Set<String> wantedTools =
        toolIds
            .stream()
            .filter(toolId -> StringUtils.startsWithIgnoreCase(toolId, LTI_TOOL_ID_PREFIX))
            .map(toolId -> StringUtils.removeStart(toolId, LTI_TOOL_ID_PREFIX))
            .collect(Collectors.toSet());

    log.debug("updatePluginTools: filtered set of LTI tool IDs: {}", wantedTools);

    // determine tools to add and remove
    Set<String> currentTools = getPluginToolsForSite(siteId);

    // wanted minus current
    Set<String> toolsToAdd = new HashSet<>(wantedTools);
    toolsToAdd.removeAll(currentTools);

    // current minus wanted
    Set<String> toolsToRemove = new HashSet<>(currentTools);
    toolsToRemove.removeAll(wantedTools);

    log.debug("updatePluginTools currentTools: {}", currentTools);
    log.debug("updatePluginTools wantedTools: {}", wantedTools);
    log.debug("updatePluginTools toolsToAdd: {}", toolsToAdd);
    log.debug("updatePluginTools toolsToRemove: {}", toolsToRemove);

    // remove

    toolsToRemove.forEach(
        pluginToolId -> {
          if (NumberUtils.isParsable(pluginToolId)) {
            Long ltiToolId = NumberUtils.toLong(pluginToolId);

            log.debug(
                "updatePluginTools: removing LTI tool from site, toolId: {}, siteId: {}",
                ltiToolId,
                siteId);

            // we cannot use the ID of the LTI tool to remove it from the site
            // we have to first lookup the lti_content ID and use that. And it is possible there are
            // multiple placements of each ID per
            // site.
            Set<String> contentIds = getLtiToolContentIds(siteId, pluginToolId);

            log.debug("updatePluginTools: found the following placements: {}", contentIds);

            contentIds.forEach(
                contentId -> {
                  if (NumberUtils.isParsable(contentId)) {
                    Long ltiContentId = NumberUtils.toLong(contentId);

                    // this method removes both the content and the link
                    boolean response =
                        ltiService.deleteContentDao(ltiContentId, siteId, true, true);

                    log.debug(
                        "updatePluginTools: removed LTI tool from site, ltiToolId: {}, ltiContentId: {}, siteId: {}, response: {}",
                        ltiToolId,
                        ltiContentId,
                        siteId,
                        response);
                  }
                });
          }
        });

    // add
    for (String pluginToolId : toolsToAdd) {
      if (NumberUtils.isParsable(pluginToolId)) {
        Long ltiId = NumberUtils.toLong(pluginToolId);

        log.debug(
            "updatePluginTools: adding LTI tool from site, toolId: {}, siteId: {}", ltiId, siteId);

        // get the data about the LTI tool
        Map<String, Object> ltiToolData = ltiService.getToolDao(ltiId, null, true);
        String ltiToolTitle = Objects.toString(ltiToolData.get(LTIService.LTI_TITLE));

        log.debug("updatePluginTools: data: {}", ltiToolData);

        // setup the required props
        Properties properties = new Properties();
        properties.put(LTIService.LTI_TOOL_ID, pluginToolId);
        properties.put(LTIService.LTI_TITLE, ltiToolTitle);
        properties.put(LTIService.LTI_PAGETITLE, ltiToolTitle);

        // 1. add the content to the site
        // if successful, this gives us the ID of the tool we need to link up
        Object response = ltiService.insertToolContentDao(null, pluginToolId, properties, siteId);

        log.debug("updatePluginTools: added LTI tool content, response: {}", response);

        // this error handling is garbage but it's what has to be done for LTI tools
        // unfortunately.
        // basically, if the response is a string it's an error...
        if (response instanceof String) {
          throw new IllegalArgumentException("LTI tool could not be added: " + response);
        }

        // this is the new toolID we need to linkup
        String newPluginToolId = response.toString();

        // 2. add the link
        response = ltiService.insertToolSiteLink(newPluginToolId, ltiToolTitle, siteId);

        if (CreationType.CREATION_TYPES_BASED_ON_SITE.contains(
            site.getCreationInfo().getMethod())) {
          org.sakaiproject.site.api.Site sourceSite =
              this.siteService.getSite(site.getCreationInfo().getTemplateId());
          org.sakaiproject.site.api.Site targetSite = this.siteService.getSite(siteId);

          // The LTIService that creates and updates the LTI tool on the new site
          // doesn't have access to the source site/tool info, so we get that info
          // here in order to make some updates to the new page/tool.
          if (sourceSite != null && targetSite != null) {
            ToolConfiguration sourceTool = getLtiToolConfig(sourceSite, pluginToolId);
            ToolConfiguration targetTool = getLtiToolConfig(targetSite, pluginToolId);
            if (sourceTool != null && targetTool != null) {
              String sourceToolVisible =
                  sourceTool.getPlacementConfig().getProperty(PORTAL_VISIBLE);
              if (sourceToolVisible != null && Boolean.FALSE.toString().equals(sourceToolVisible)) {
                targetTool
                    .getPlacementConfig()
                    .setProperty(PORTAL_VISIBLE, Boolean.FALSE.toString());
              }
              SitePage sourcePage = getLtiToolPage(sourceSite, pluginToolId);
              SitePage targetPage = getLtiToolPage(targetSite, pluginToolId);
              if (sourcePage != null && targetPage != null) {
                targetPage.getProperties().addProperty(SitePage.CREATED_FROM, sourcePage.getId());
              }
              this.siteService.save(targetSite);
            }
          }
        }

        log.debug(
            "updatePluginTools: added LTI tool site link, newPluginToolId: {}, ltiToolTitle: {}, siteId: {}, response: {}",
            newPluginToolId,
            ltiToolTitle,
            siteId,
            response);
      }
    }
  }

  private ToolConfiguration getLtiToolConfig(
      org.sakaiproject.site.api.Site site, String toolPluginId) {
    log.debug(
        "getLtiToolConfig: attempting to find lti tool with ID '{}' in site '{}'",
        toolPluginId,
        site.getId());
    if (toolPluginId != null && toolPluginId.startsWith(LTI_TOOL_ID_PREFIX)) {
      toolPluginId = toolPluginId.replace(LTI_TOOL_ID_PREFIX, "");
    }
    for (ToolConfiguration tool : site.getTools(LTI_TOOL_ID)) {
      if (tool.getPlacementConfig()
          .getProperty(org.sakaiproject.site.api.Site.LTI_PLUGIN_TOOL_ID, "")
          .equals(toolPluginId)) {
        log.debug(
            "getLtiToolConfig: found lti tool with ID '{}' in site '{}' as tool '{}'",
            toolPluginId,
            site.getId(),
            tool.getId());
        return tool;
      }
    }
    log.debug(
        "getLtiToolConfig: could not find lti tool with ID '{}' in site '{}'",
        toolPluginId,
        site.getId());
    return null;
  }

  private SitePage getLtiToolPage(org.sakaiproject.site.api.Site site, String toolPluginId) {
    ToolConfiguration ltiToolConfig = getLtiToolConfig(site, toolPluginId);
    return (ltiToolConfig != null) ? ltiToolConfig.getContainingPage() : null;
  }

  /**
   * Get the providers to be used, by consulting the registered providers and the configuration.
   *
   * @param siteType the type of site being created, used for determining what weighting to apply.
   * @return
   */
  private Map<ToolRecommendationScoreProvider, Integer> getToolRecommendationProviders(
      String siteType) {

    // Configuration ultimately decides what providers will be called
    // Providers are registered with the registry on startup
    int n = this.getIntProperty("tool.recommendation.score.providers");
    Map<ToolRecommendationScoreProvider, Integer> providers = new HashMap<>();

    log.debug("ToolRecommendationScoreProvider providers configured: {}", n);
    log.debug("ToolRecommendationScoreProvider looking for those with siteType: {}", siteType);

    Map<String, ToolRecommendationScoreProvider> registeredProviders =
        ToolRecommendationScoreProviderRegistry.getInstance().getRegistry();

    log.debug(
        "ToolRecommendationScoreProvider providers registered: {}", registeredProviders.size());

    IntStream.rangeClosed(1, n)
        .forEach(
            i -> {
              String id =
                  this.getStringProperty("tool.recommendation.score.providers." + i + ".id");

              List<String> siteTypes =
                  splitCsv(
                      this.getStringProperty(
                          "tool.recommendation.score.providers." + i + ".sitetypes"));

              if (siteTypes.contains(siteType)) {

                // the position of the sitetype in the list determines the position of the weighting
                // value in the list too
                int pos = siteTypes.indexOf(siteType);

                List<String> weightings =
                    splitCsv(
                        this.getStringProperty(
                            "tool.recommendation.score.providers." + i + ".weightings"));

                int weighting = 0;
                try {
                  weighting = Integer.valueOf(weightings.get(pos));
                } catch (IndexOutOfBoundsException e) {
                  log.error(
                      "ToolRecommendationScoreProvider invalid config for provider: {}, siteTypes: {}, weightings: {}",
                      id,
                      siteTypes,
                      weightings);
                }

                log.debug(
                    "ToolRecommendationScoreProvider id: {}, siteType: {}, weighting: {}",
                    id,
                    siteType,
                    weighting);

                if (StringUtils.isNotBlank(id) && weighting != 0) {
                  ToolRecommendationScoreProvider configuredProvider = registeredProviders.get(id);
                  providers.put(configuredProvider, weighting);
                }

              } else {
                log.debug(
                    "ToolRecommendationScoreProvider id: {}, not registered for siteType: {}",
                    id,
                    siteType);
              }
            });

    return providers;
  }

  /**
   * Determine a score for the given supplied value and weighting, taking into account the current
   * value
   *
   * @param oldValue current value
   * @param newValue supplied value
   * @param weighting weighting to be applied to newValue. Will be treated as a percentage.
   * @return
   */
  private int computeScore(int oldValue, int newValue, int weighting) {

    int score = oldValue + Math.round(newValue * weighting / 100);

    log.debug(
        "computeScore: oldValue: {}, newValue: {}, weighting: {}, computed: {}",
        oldValue,
        newValue,
        weighting,
        score);
    return score;
  }

  /**
   * Map a toolId and score into a @{link RecommendedTool}
   *
   * @param toolId
   * @param score
   * @return
   */
  private RecommendedTool toRecommendedTool(String toolId, int score, boolean isFromGuide) {
    RecommendedTool tool = new RecommendedTool();
    tool.setToolId(toolId);
    tool.setRecommendationScore(score);
    tool.setRecommended(
        score >= this.getIntProperty("tool.recommendation.score.threshold-recommended"));
    tool.setAddByDefault(
        isFromGuide
            ? tool.isRecommended()
            : score >= this.getIntProperty("tool.recommendation.score.threshold-addByDefault"));

    log.debug("RecommendedTool: {}", tool);
    return tool;
  }

  /**
   * Convert a {@link AcademicSession} to an {@link AcademicTerm}
   *
   * @param session the academicsession
   * @return
   */
  private AcademicTerm toAcademicTerm(AcademicSession session) {
    if (session == null) {
      return null;
    }

    AcademicTerm term = new AcademicTerm();
    term.setId(session.getEid());
    term.setName(session.getTitle());

    return term;
  }

  /**
   * Convert a {@link Section} to a {@link Roster}
   *
   * @param section
   * @return
   */
  private Roster toRoster(Section section) {

    if (section == null) {
      return null;
    }

    Roster roster = new Roster();
    roster.setId(section.getEid());
    roster.setName(StringUtils.trimToNull(section.getEnrollmentSet().getDescription()));
    roster.setTopic(StringUtils.trimToNull(section.getDescription()));
    roster.setCategory(
        courseManagementService.getSectionCategoryDescription(section.getCategory()));
    roster.setDependent(
        !Arrays.asList(getStringProperty("course.independent.categories").split(","))
            .contains(section.getCategory()));

    CourseOffering courseOffering =
        this.courseManagementService.getCourseOffering(section.getCourseOfferingEid());

    // note this can be done by either the db (as below) or the split of the eid via the regex
    roster.setTerm(courseOffering.getAcademicSession().getEid());
    // TODO this should be calculated from the term EID instead of string parsed
    roster.setTermAbbreviation(section.getTitle().split(" ")[0]);

    // Determine parts of the section EID
    // Note that we could move this up a bit for performance, so the pattern is not created each
    // time.
    String eidRegex = this.getStringProperty("course.eid.format.regex");

    if (StringUtils.isNotBlank(eidRegex)) {
      Pattern pattern = Pattern.compile(eidRegex);
      Matcher matcher = pattern.matcher(section.getEid());

      if (matcher.find()) {
        roster.setMnemonic(matcher.group("mnemonic"));
        roster.setCourse(matcher.group("course"));
        roster.setSection(matcher.group("section"));
      }
    }

    roster.setSchedule(getSchedule(new ArrayList<Meeting>(section.getMeetings())));
    roster.setWaitlist(isWaitlist(section));
    roster.setInstructors(getInstructors(section));
    roster.setEnrollment(getStudents(section));

    log.debug("Roster: " + roster);

    return roster;
  }

  /**
   * Generate string representation of section schedule
   *
   * <p>Operates on an academic calendar week of Mon through Sun
   */
  private String getSchedule(List<Meeting> meetings) {
    Collections.sort(
        meetings,
        new Comparator<Meeting>() {
          public int compare(Meeting m1, Meeting m2) {
            int v = new Boolean(m2.isMonday()).compareTo(new Boolean(m1.isMonday()));
            if (v == 0) v = new Boolean(m2.isTuesday()).compareTo(new Boolean(m1.isTuesday()));
            if (v == 0) v = new Boolean(m2.isWednesday()).compareTo(new Boolean(m1.isWednesday()));
            if (v == 0) v = new Boolean(m2.isThursday()).compareTo(new Boolean(m1.isThursday()));
            if (v == 0) v = new Boolean(m2.isFriday()).compareTo(new Boolean(m1.isFriday()));
            if (v == 0) v = new Boolean(m2.isSaturday()).compareTo(new Boolean(m1.isSaturday()));
            if (v == 0) v = new Boolean(m2.isSunday()).compareTo(new Boolean(m1.isSunday()));
            if (v == 0) v = m1.getStartTime().compareTo(m2.getStartTime());
            return v;
          }
        });

    String schedule = "";
    for (Meeting m : meetings) {
      if (!schedule.equals("")) schedule += "/";

      if (m.isMonday()) schedule += "Mon";
      if (m.isTuesday()) schedule += "Tue";
      if (m.isWednesday()) schedule += "Wed";
      if (m.isThursday()) schedule += "Thu";
      if (m.isFriday()) schedule += "Fri";
      if (m.isSaturday()) schedule += "Sat";
      if (m.isSunday()) schedule += "Sun";

      schedule += " ";
      schedule +=
          new SimpleDateFormat(m.getStartTime().getMinutes() == 0 ? "ha" : "h:mma")
              .format(m.getStartTime())
              .toLowerCase();
    }
    return StringUtils.trimToNull(schedule);
  }

  /**
   * Check if this section is a waitlist type
   *
   * @param section
   * @return
   */
  private boolean isWaitlist(Section section) {
    return StringUtils.endsWithIgnoreCase(section.getEid(), "WL");
  }

  /**
   * Get the list of instructor eids for this section. Not null.
   *
   * @param section
   * @return
   */
  private Set<String> getInstructors(Section section) {
    return section.getEnrollmentSet().getOfficialInstructors();
  }

  /**
   * Get the number of students enrolled in a section
   *
   * @param section
   * @return
   */
  private int getStudents(Section section) {

    Set<Enrollment> enrollments =
        this.courseManagementService.getEnrollments(section.getEnrollmentSet().getEid());
    return enrollments.size();
  }

  /**
   * Get the rosters attached to a site
   *
   * @param sakaiSite the site
   * @return sorted set of rosters or empty set if none exist or there are issues.
   */
  private Set<String> getRostersForSite(org.sakaiproject.site.api.Site sakaiSite) {

    String siteId = sakaiSite.getId();
    log.debug("getRostersForSite, siteId: {}", siteId);

    String siteReference = this.siteService.siteReference(siteId);
    AuthzGroup siteRealm;
    try {
      siteRealm = this.authzGroupService.getAuthzGroup(siteReference);
    } catch (GroupNotDefinedException e) {
      log.error("Exception getting rosters for site", e);
      return Collections.emptySet();
    }

    String[] existingRosters = groupProvider.unpackId(siteRealm.getProviderGroupId());

    Set<String> rosters =
        Arrays.stream(existingRosters).collect(Collectors.toCollection(TreeSet::new));

    log.debug("getRostersForSite, rosters: {}", rosters);

    return rosters;
  }

  /**
   * Get the term attached to a site
   *
   * @param sakaiSite the site
   * @return
   */
  private String getTermForSite(org.sakaiproject.site.api.Site sakaiSite) {
    // this currently returns the EID but we could find the ID of the AcademicSession if we want,
    // (but involves getting all and then
    // iterating the list to find the one we want)
    return this.getSiteProperty(sakaiSite, org.sakaiproject.site.api.Site.PROP_SITE_TERM_EID);
  }

  /**
   * Get info about the site creation method and template used, if any.
   *
   * @param sakaiSite the site
   * @return
   */
  private CreationInfo getSiteCreationInfo(org.sakaiproject.site.api.Site sakaiSite) {

    CreationInfo creation = new CreationInfo();

    // defaults to scratch for sites without this property
    CreationType creationType =
        Enums.getIfPresent(
                CreationType.class,
                StringUtils.upperCase(
                    Strings.nullToEmpty(getSiteProperty(sakaiSite, CreationInfo.TYPE_PROPERTY))))
            .orNull();
    if (creationType == null) {
      creationType = CreationType.SCRATCH;
    }
    creation.setMethod(creationType);

    if (creationType == CreationType.TEMPLATE) {
      String fromTemplate = this.getSiteProperty(sakaiSite, CreationInfo.TEMPLATE_PROPERTY);
      creation.setTemplateId(fromTemplate);
    }

    return creation;
  }

  /**
   * Set the creation info data as site properties for a site
   *
   * @param sakaiSite the site to set the data onto
   * @param site the passed in data
   * @return
   */
  private void setSiteCreationInfo(org.sakaiproject.site.api.Site sakaiSite, Site site) {

    CreationInfo creationInfo = site.getCreationInfo();

    log.debug("creationInfo: " + creationInfo);

    if (creationInfo != null) {
      CreationType creationType = creationInfo.getMethod();
      if (creationType == null) {
        creationType = CreationType.SCRATCH;
      }

      setSiteProperty(sakaiSite, CreationInfo.TYPE_PROPERTY, creationType.toString());

      if (CreationType.CREATION_TYPES_BASED_ON_SITE.contains(creationType)
          && StringUtils.isNotBlank(creationInfo.getTemplateId())) {
        setSiteProperty(sakaiSite, CreationInfo.TEMPLATE_PROPERTY, creationInfo.getTemplateId());
      }
    }
  }

  /** Add site alias for mailarchive tool */
  private void addSiteEmailAlias(org.sakaiproject.site.api.Site sakaiSite) {
    String channelRef =
        "/mailarchive"
            + Entity.SEPARATOR
            + "channel"
            + Entity.SEPARATOR
            + sakaiSite.getId()
            + Entity.SEPARATOR
            + SiteService.MAIN_CONTAINER;
    String title =
        sakaiSite
            .getTitle()
            .trim()
            .replaceAll(" ", "-")
            .replaceAll("[^A-Za-z0-9-._]", "")
            .toLowerCase();
    for (int i = 1; i > 0; i++) {
      String alias = title;
      if (i > 1) {
        alias = alias + "-" + i;
      }
      try {
        String target = aliasService.getTarget(alias);
        if (sakaiSite.getReference().equals(target)) {
          i = -1;
        }
      } catch (IdUnusedException e) {
        try {
          aliasService.setAlias(alias, channelRef);
        } catch (IdUsedException ee) {
        } catch (IdInvalidException ee) {
          log.warn("Failed to add mailarchive alias for site " + sakaiSite.getId(), e);
        } catch (PermissionException ee) {
          log.warn("Failed to add mailarchive alias for site " + sakaiSite.getId(), e);
        } finally {
          i = -1;
        }
      }
    }
  }

  /** Remove site alias for mailarchive tool */
  private void removeSiteEmailAlias(org.sakaiproject.site.api.Site sakaiSite) {
    String channelRef =
        "/mailarchive"
            + Entity.SEPARATOR
            + "channel"
            + Entity.SEPARATOR
            + sakaiSite.getId()
            + Entity.SEPARATOR
            + SiteService.MAIN_CONTAINER;
    try {
      aliasService.removeTargetAliases(channelRef);
    } catch (PermissionException e) {
      log.warn("Failed to remove mailarchive alias for site " + sakaiSite.getId(), e);
    }
  }

  /**
   * Helper to get a site property
   *
   * @param sakaiSite the site
   * @param propertyName the property name
   * @return
   */
  private String getSiteProperty(org.sakaiproject.site.api.Site sakaiSite, String propertyName) {
    return sakaiSite.getProperties().getProperty(propertyName);
  }

  /**
   * Helper to set a site property. Does not commit.
   *
   * @param sakaiSite the site
   * @param propertyName the property name
   * @param propertyValue the property value
   * @return
   */
  private void setSiteProperty(
      org.sakaiproject.site.api.Site sakaiSite, String propertyName, String propertyValue) {
    sakaiSite.getPropertiesEdit().addProperty(propertyName, propertyValue);
  }

  /**
   * Add a list of tools to the Sakai site
   *
   * @param sakaiSite
   * @param toolIds
   */
  private void addToolsToSite(
      org.sakaiproject.site.api.Site sakaiSite, Set<String> toolIds, CreationInfo creationInfo)
      throws IdUnusedException {

    // ensure we always have the required tools
    toolIds.addAll(this.getRequiredTools());

    log.info("Adding tools to site {}: {}", sakaiSite.getId(), toolIds);

    // before we add any tools, if we have an overview tool in the list, add that first
    // this is so that any synoptic tools already have a place to add themselves to
    if (toolIds.contains(OVERVIEW_TOOL_ID)) {
      addOverviewTool(sakaiSite, creationInfo);
      toolIds.remove(OVERVIEW_TOOL_ID);
    }

    // add the rest of the tools
    for (String toolId : toolIds) {
      addToolToSite(sakaiSite, toolId, creationInfo);
    }
  }

  /**
   * Helper to add a tool to a site. Will not add the tool if it already exists in the site
   *
   * @param sakaiSite the site
   * @param toolId the tool to add
   * @return
   */
  private void addToolToSite(
      org.sakaiproject.site.api.Site sakaiSite, String toolId, CreationInfo creationInfo)
      throws IdUnusedException {

    if (sakaiSite.getToolForCommonId(toolId) != null) {
      log.info("Skipped adding tool {} as it already exists in site {}", toolId, sakaiSite.getId());
      return;
    }

    log.debug("Adding tool to site: {}, tool: {} ", sakaiSite.getId(), toolId);

    // check if its an LTI tool and skip, we have to deal with them separately
    if (StringUtils.startsWithIgnoreCase(toolId, LTI_TOOL_ID)) {
      log.debug("Skipping plugin tool {}", toolId);
      return;
    }

    // check if its the overview tool and add it specially
    if (StringUtils.startsWithIgnoreCase(toolId, OVERVIEW_TOOL_ID)) {
      log.error("Skipping overview tool. This should already have been added.");
      return;
    }

    // check if its a synoptic tool and skip, these are added to the overview page later
    if (SYNOPTIC_TOOL_MAP.containsValue(toolId)) {
      log.debug("Skipping synoptic tool {}", toolId);
      return;
    }

    // standard Sakai tool
    org.sakaiproject.tool.api.Tool sakaiTool = this.toolManager.getTool(toolId);
    if (sakaiTool == null) {
      log.error("Couldn't find tool {}", toolId);
      return;
    }

    SitePage page = sakaiSite.addPage();
    ToolConfiguration tool = page.addTool();
    tool.setTool(toolId, sakaiTool);
    tool.setTitle(sakaiTool.getTitle());

    if (sakaiTool.getRegisteredConfig().containsKey("allowMultipleInstances")
        && sakaiTool
            .getRegisteredConfig()
            .getProperty("allowMultipleInstances")
            .equalsIgnoreCase(Boolean.TRUE.toString())) {
      page.setTitle(sakaiTool.getTitle());
      page.setTitleCustom(true);
    }

    if (CreationType.CREATION_TYPES_BASED_ON_SITE.contains(creationInfo.getMethod())) {
      org.sakaiproject.site.api.Site sourceSite =
          this.siteService.getSite(creationInfo.getTemplateId());
      if (sourceSite != null) {
        ToolConfiguration sourceToolConfig = sourceSite.getToolForCommonId(toolId);
        // Source tool config will be null if this is a tool that was added manually
        // and is not a tool being copied from the source site.
        if (sourceToolConfig != null) {
          page.getProperties()
              .addProperty(SitePage.CREATED_FROM, sourceToolConfig.getContainingPage().getId());
          // Add the portal visible property only if it is false on the source tool config (not
          // having this property on a tool config is the same as it being 'true').  This is
          // needed only for linktools as the core tools already copy over visiblity settings,
          // but it won't hurt the core tools having it here so we just do this for all tools just
          // in case.
          String sourceToolVisible =
              sourceToolConfig.getPlacementConfig().getProperty(PORTAL_VISIBLE);
          if (sourceToolVisible != null && Boolean.FALSE.toString().equals(sourceToolVisible)) {
            tool.getPlacementConfig().setProperty(PORTAL_VISIBLE, Boolean.FALSE.toString());
          }
        }
      }
    }

    // special handling for the weird tools with no titles by default
    if (TOOLS_WITH_NO_TITLES.contains(toolId)) {
      page.setTitle(sakaiTool.getTitle());
    }

    log.debug("Page: {}", page);

    // add synoptic tools if applicable
    addSynopticTool(toolId, sakaiSite);

    return;
  }

  /**
   * Remove all tools from a site that are not protected
   *
   * <p>Does not commit the change. The caller must do that.
   *
   * @param sakaiSite
   */
  private void removeToolsFromSite(org.sakaiproject.site.api.Site sakaiSite, Set<String> toolIds) {

    if (toolIds.isEmpty()) {
      return;
    }

    Set<String> toolIdsToRemove = toolIds;

    // remove the protected tools from the list of tools to remove (ie retain them!)
    toolIdsToRemove.removeAll(getRequiredTools());

    String[] toolsToRemove = toolIdsToRemove.toArray(new String[0]);

    log.debug("Removing tools from site {}: {}", sakaiSite.getId(), toolsToRemove);

    // get matching tool configs and remove from the pages
    List<SitePage> pages = sakaiSite.getPages();
    pages.forEach(
        page -> {
          Collection<ToolConfiguration> toolConfigs = page.getTools(toolsToRemove);

          toolConfigs.forEach(
              tc -> {
                page.removeTool(tc);
              });
        });

    // if pages contain no tools, remove them also
    pages.removeIf(
        page -> {
          log.debug("Checking page for removal: {}", page.getTitle());

          if (page.getTools().isEmpty()) {
            log.debug("Removing page {}", page.getTitle());
            return true;
          }
          return false;
        });

    return;
  }

  /**
   * Copies a bunch of site data from the {@link Site} object to Sakai's internal {@link
   * org.sakaiproject.site.api.Site} object
   *
   * @param sakaiSite The {@link org.sakaiproject.site.api.Site} site to add data to
   * @param site the {@link Site} data comes from
   */
  private void setSiteData(org.sakaiproject.site.api.Site sakaiSite, Site site)
      throws IdUnusedException {

    sakaiSite.setTitle(site.getName());
    sakaiSite.setPublished(site.isPublished());

    // academic term details
    String termEid = site.getTerm();
    if (termEid != null) {

      sakaiSite
          .getPropertiesEdit()
          .addProperty(org.sakaiproject.site.api.Site.PROP_SITE_TERM_EID, termEid);

      // lookup term title and populate that property as well
      AcademicTerm term = getAcademicTerm(termEid);
      sakaiSite
          .getPropertiesEdit()
          .addProperty(org.sakaiproject.site.api.Site.PROP_SITE_TERM, term.getName());
    }

    // determine tools to add and remove
    Set<String> currentTools = getToolsInSite(sakaiSite);
    Set<String> wantedTools = site.getTools();

    // wanted minus current
    Set<String> toolsToAdd = new HashSet<>(wantedTools);
    toolsToAdd.removeAll(currentTools);

    // current minus wanted
    Set<String> toolsToRemove = new HashSet<>(currentTools);
    toolsToRemove.removeAll(wantedTools);

    log.debug("setSiteData currentTools: {}", currentTools);
    log.debug("setSiteData wantedTools: {}", wantedTools);
    log.debug("setSiteData toolsToAdd: {}", toolsToAdd);
    log.debug("setSiteData toolsToRemove: {}", toolsToRemove);

    this.addToolsToSite(sakaiSite, toolsToAdd, site.getCreationInfo());
    this.removeToolsFromSite(sakaiSite, toolsToRemove);
  }

  /**
   * Gets the tools that are considered hidden/stealthed/internal in sakai.properties
   *
   * @return
   */
  private Set<String> getHiddenTools() {
    List<String> stealth =
        splitCsv(
            this.getStringProperty("stealthTools@org.sakaiproject.tool.api.ActiveToolManager"));
    List<String> hidden =
        splitCsv(this.getStringProperty("hiddenTools@org.sakaiproject.tool.api.ActiveToolManager"));
    List<String> visible =
        splitCsv(
            this.getStringProperty("visibleTools@org.sakaiproject.tool.api.ActiveToolManager"));

    // TODO change to use what Tool does itself
    List<String> internal = splitCsv(this.getStringProperty("internalTools"));

    Set<String> toolIds = new HashSet<>();
    toolIds.addAll(stealth);
    toolIds.addAll(hidden);
    toolIds.addAll(internal);
    toolIds.removeAll(visible);
    return toolIds;
  }

  /**
   * Splits a comma separated string to a List. Removes any whitespace around the tokens.
   *
   * @param string
   * @return
   */
  private List<String> splitCsv(String string) {
    if (StringUtils.isBlank(string)) {
      return Collections.emptyList();
    }
    List<String> list = Arrays.asList(StringUtils.split(string, ','));
    list.replaceAll(StringUtils::strip);
    return list;
  }

  /**
   * Fetch a site given its id
   *
   * @param siteId
   * @return
   * @throws IdUnusedException
   */
  private org.sakaiproject.site.api.Site rehydrateSite(String siteId) throws IdUnusedException {
    return this.siteService.getSite(siteId);
  }

  /**
   * Get the list of content ID placements that may exist in a site for a given LTI tool ID
   *
   * @param siteId the siteId we are interested in
   * @param key the ID of the LTI tool (not the content ID)
   * @return
   */
  private Set<String> getLtiToolContentIds(String siteId, String key) {

    Set<String> contentIds = new HashSet<>();

    List<Map<String, Object>> ltiTools =
        this.ltiService.getContentsDao(null, null, 0, 0, siteId, true);

    for (Map<String, Object> ltiTool : ltiTools) {

      // the siteId above does nothing so do the actual filtering here...
      if (!StringUtils.equals(Objects.toString(ltiTool.get(LTIService.LTI_SITE_ID)), siteId)) {
        continue;
      }

      // only interested in lti_content placements for the provided LTI key
      if (!StringUtils.equals(Objects.toString(ltiTool.get(LTIService.LTI_TOOL_ID)), key)) {
        continue;
      }

      // in this case we want the lti_content ID
      contentIds.add(Objects.toString(ltiTool.get(LTIService.LTI_ID)));
    }

    return contentIds;
  }

  /**
   * Get the testimonials for a tool. This comes from sakai.properties.
   *
   * <p>This is generic enough to support any tool configured that way. ie LTI tools, overview tools
   * even built in Sakai tools
   *
   * @param toolId the well known ID of the tool, ie for LTI tools this may be sakai.web.168-3.
   * @return
   */
  private List<Testimonial> getTestimonialsForTool(String toolId) {
    List<Testimonial> testimonials = new ArrayList<>();

    // get count
    int n = this.getIntProperty("tool.testimonials-" + toolId);

    log.debug("getTestimonialsForTool, toolId:{}, num: {}", toolId, n);

    IntStream.rangeClosed(1, n)
        .forEach(
            i -> {
              Testimonial testimonial = new Testimonial();

              testimonial.setHeadshot(
                  this.getStringProperty("tool.testimonials-" + toolId + "." + i + ".headshot"));
              testimonial.setQuote(
                  this.getStringProperty("tool.testimonials-" + toolId + "." + i + ".quote"));
              testimonial.setName(
                  this.getStringProperty("tool.testimonials-" + toolId + "." + i + ".name"));
              testimonial.setDepartment(
                  this.getStringProperty("tool.testimonials-" + toolId + "." + i + ".department"));

              testimonials.add(testimonial);
            });

    log.debug("getTestimonialsForTool, toolId:{}, testimonials: {}", toolId, testimonials);

    return testimonials;
  }

  /**
   * Get the gallery for a tool. This comes from sakai.properties.
   *
   * <p>This is generic enough to support any tool configured that way. ie LTI tools, overview tools
   * even built in Sakai tools
   *
   * @param toolId the well known ID of the tool, ie for LTI tools this may be sakai.web.168-3.
   * @return
   */
  private List<Gallery> getGalleryForTool(String toolId) {

    List<Gallery> galleries = new ArrayList<>();

    // get count
    int n = this.getIntProperty("tool.gallery-" + toolId);

    log.debug("getGalleryForTool, toolId:{}, num: {}", toolId, n);

    IntStream.rangeClosed(1, n)
        .forEach(
            i -> {
              Gallery gallery = new Gallery();

              // figure out the asset type as we process differently depending on the type
              AssetType assetType =
                  Enums.getIfPresent(
                          AssetType.class,
                          StringUtils.upperCase(
                              Strings.nullToEmpty(
                                  this.getStringProperty(
                                      "tool.gallery-" + toolId + "." + i + ".asset.type"))))
                      .orNull();

              if (assetType == null) {
                throw new IllegalArgumentException("Invalid gallery config for " + toolId);
              }

              Asset asset = new Asset();
              asset.setType(assetType);

              switch (assetType) {
                case EMBED:
                  asset.setSrc(
                      this.getStringProperty("tool.gallery-" + toolId + "." + i + ".asset.src"));
                  asset.setAlt(
                      this.getStringProperty("tool.gallery-" + toolId + "." + i + ".asset.alt"));
                  asset.setWidth(
                      this.getIntProperty("tool.gallery-" + toolId + "." + i + ".asset.width"));
                  asset.setHeight(
                      this.getIntProperty("tool.gallery-" + toolId + "." + i + ".asset.height"));

                  // process the map of attributes
                  Map<String, Object> attributes = new HashMap<>();

                  int m =
                      this.getIntProperty("tool.gallery-" + toolId + "." + i + ".asset.attributes");
                  IntStream.rangeClosed(1, m)
                      .forEach(
                          j -> {
                            String key =
                                this.getStringProperty(
                                    "tool.gallery-"
                                        + toolId
                                        + "."
                                        + i
                                        + ".asset.attributes."
                                        + j
                                        + ".key");
                            String value =
                                this.getStringProperty(
                                    "tool.gallery-"
                                        + toolId
                                        + "."
                                        + i
                                        + ".asset.attributes."
                                        + j
                                        + ".value");
                            attributes.put(key, value);
                          });

                  asset.setAttributes(attributes);

                  break;
                case IMAGE:
                  asset.setSrc(
                      this.getStringProperty("tool.gallery-" + toolId + "." + i + ".asset.src"));
                  asset.setAlt(
                      this.getStringProperty("tool.gallery-" + toolId + "." + i + ".asset.alt"));
                  asset.setWidth(
                      this.getIntProperty("tool.gallery-" + toolId + "." + i + ".asset.width"));
                  asset.setHeight(
                      this.getIntProperty("tool.gallery-" + toolId + "." + i + ".asset.height"));

                  break;
                case VIDEO:
                  asset.setPoster(
                      this.getStringProperty("tool.gallery-" + toolId + "." + i + ".asset.poster"));
                  asset.setWidth(
                      this.getIntProperty("tool.gallery-" + toolId + "." + i + ".asset.width"));
                  asset.setHeight(
                      this.getIntProperty("tool.gallery-" + toolId + "." + i + ".asset.height"));

                  // process the sources, could be multiple
                  int s =
                      this.getIntProperty("tool.gallery-" + toolId + "." + i + ".asset.sources");
                  List<Asset.Source> sources = new ArrayList<>();

                  IntStream.rangeClosed(1, s)
                      .forEach(
                          k -> {
                            Asset.Source source = new Asset.Source();
                            source.setSrc(
                                this.getStringProperty(
                                    "tool.gallery-"
                                        + toolId
                                        + "."
                                        + i
                                        + ".asset.sources."
                                        + k
                                        + ".src"));
                            source.setType(
                                this.getStringProperty(
                                    "tool.gallery-"
                                        + toolId
                                        + "."
                                        + i
                                        + ".asset.sources."
                                        + k
                                        + ".type"));
                            sources.add(source);
                          });

                  asset.setSources(sources);

                  Asset.Track track = new Asset.Track();
                  track.setSrc(
                      this.getStringProperty(
                          "tool.gallery-" + toolId + "." + i + ".asset.track.src"));
                  track.setSrclang(
                      this.getStringProperty(
                          "tool.gallery-" + toolId + "." + i + ".asset.track.srclang"));
                  asset.setTrack(track);

                  break;
                default:
                  // never called
                  break;
              }

              gallery.setAsset(asset);
              gallery.setCaption(
                  this.getStringProperty("tool.gallery-" + toolId + "." + i + ".caption"));

              galleries.add(gallery);
            });

    log.debug("getGalleryForTool, toolId:{}, testimonials: {}", toolId, galleries);

    return galleries;
  }

  /**
   * These are the allowed roles for roster viewing purposes
   *
   * @return
   */
  protected Set<String> getAllowedRoles() {
    // Use !site.template.[site_type]
    String azgId = "!site.template.course";
    AuthzGroup azgTemplate;
    try {
      azgTemplate = authzGroupService.getAuthzGroup(azgId);
    } catch (GroupNotDefinedException e) {
      log.error("getAllowedRoles: Could not find authz group " + azgId, e);
      return new HashSet<>();
    }
    Set<String> roles = azgTemplate.getRolesIsAllowed("site.upd");
    roles.addAll(azgTemplate.getRolesIsAllowed("realm.upd"));
    return roles;
  }

  /** OVERVIEW TOOL MANAGEMENT - to be refactored into its own class */

  /**
   * Build the overview tool
   *
   * @param extendedInfo if we want gallery or testimonial data
   * @return
   */
  private Tool getOverviewTool(boolean extendedInfo) {

    Tool tool = new Tool();

    tool.setId(OVERVIEW_TOOL_ID);

    // this could come from the property file that SiteAction uses
    tool.setName(this.getStringProperty("tool.name-" + OVERVIEW_TOOL_ID));
    tool.setDescription(this.getStringProperty("tool.description-" + OVERVIEW_TOOL_ID));
    tool.setPopularity(this.getIntProperty("tool.popularity-" + OVERVIEW_TOOL_ID));
    tool.setIcon(this.getStringProperty("tool.icon-" + OVERVIEW_TOOL_ID));
    tool.setCore(this.getBooleanProperty("tool.core-" + OVERVIEW_TOOL_ID));
    tool.setRequired(this.getBooleanProperty("tool.required-" + OVERVIEW_TOOL_ID));
    tool.setFamilies(this.getFamiliesForToolId(OVERVIEW_TOOL_ID));

    tool.setSubname(this.getStringProperty("tool.subname-" + OVERVIEW_TOOL_ID));
    tool.setLongDescription(this.getStringProperty("tool.longdescription-" + OVERVIEW_TOOL_ID));

    if (extendedInfo) {

      // testimonials
      tool.setTestimonials(getTestimonialsForTool(OVERVIEW_TOOL_ID));

      // gallery
      tool.setGallery(getGalleryForTool(OVERVIEW_TOOL_ID));
    }

    return tool;
  }

  /**
   * Does this site have the overview tool?
   *
   * @param sakaiSite
   * @return
   */
  private boolean hasOverviewTool(org.sakaiproject.site.api.Site sakaiSite) {
    SitePage page = getOverviewToolPage(sakaiSite);
    return (page != null);
  }

  /**
   * Get the page that is the overview tool page
   *
   * @param sakaiSite
   * @return
   */
  private SitePage getOverviewToolPage(org.sakaiproject.site.api.Site sakaiSite) {

    List<SitePage> pages = sakaiSite.getPages();

    Tool overviewTool = getOverviewTool(false);

    for (SitePage page : pages) {

      // check props first
      ResourceProperties pageProperties = page.getProperties();

      if (pageProperties.getProperty(SitePage.IS_HOME_PAGE) != null) {
        log.debug("getOverviewToolPage for site: {}, found by property", sakaiSite.getId());
        return page;
      }

      // then check title (a bit of a dodgy check though since internationalisation could easily
      // bypass this, so we really rely on the
      // property check)
      if (StringUtils.equalsIgnoreCase(page.getTitle(), overviewTool.getName())) {
        log.debug("getOverviewToolPage for site: {}, found by title", sakaiSite.getId());
        return page;
      }
    }

    log.debug("getOverviewToolPage for site: {}, none found.", sakaiSite.getId());

    return null;
  }

  private void addOverviewTool(org.sakaiproject.site.api.Site sakaiSite, CreationInfo creationInfo)
      throws IdUnusedException {

    // skip if it already exists
    SitePage existingPage = this.getOverviewToolPage(sakaiSite);
    if (existingPage != null) {
      log.debug("addOverviewTool for site: {}, already exists", sakaiSite.getId());
      return;
    }

    Tool overviewTool = getOverviewTool(false);

    // create page
    // initial layout is single column, consistent with SiteAction
    // as more tools are added, this goes to two cols
    SitePage page = sakaiSite.addPage();
    page.setTitle(overviewTool.getName());
    page.getPropertiesEdit().addProperty(SitePage.IS_HOME_PAGE, Boolean.TRUE.toString());
    page.setLayout(SitePage.LAYOUT_SINGLE_COL);

    if (CreationType.CREATION_TYPES_BASED_ON_SITE.contains(creationInfo.getMethod())) {
      org.sakaiproject.site.api.Site site = this.siteService.getSite(creationInfo.getTemplateId());
      if (site != null) {
        SitePage overviewPage = getOverviewToolPage(site);
        if (overviewPage != null) {
          page.getProperties().addProperty(SitePage.CREATED_FROM, overviewPage.getId());
        }
      }
    }

    // setup the tools
    // on first setup we just add the site info display tool (if allowed)
    Set<String> overviewAllowedToolIds = this.getOverviewAllowedTools(sakaiSite.getType());

    if (overviewAllowedToolIds.isEmpty()) {
      log.debug("addOverviewTool, no tools can be added");
      return;
    }

    if (overviewAllowedToolIds.contains(SYNOPTIC_SITE_INFO)) {
      ToolConfiguration toolConfig = page.addTool();
      org.sakaiproject.tool.api.Tool tool = this.toolManager.getTool(SYNOPTIC_SITE_INFO);
      toolConfig.setTool(SYNOPTIC_SITE_INFO, tool);
      toolConfig.setTitle(tool.getTitle());
      toolConfig.setLayoutHints("0,0");
    }

    log.debug(
        "addOverviewTool, page added: {}",
        ToStringBuilder.reflectionToString(page, ToStringStyle.MULTI_LINE_STYLE));
  }

  /**
   * Remove the overview tool
   *
   * @param sakaiSite
   */
  private void removeOverviewTool(org.sakaiproject.site.api.Site sakaiSite) {
    SitePage page = getOverviewToolPage(sakaiSite);
    List<ToolConfiguration> tools = page.getTools();
    tools.forEach(
        tool -> {
          page.removeTool(tool);
        });
    sakaiSite.removePage(page);
  }

  /**
   * Get the set of toolds that are allowed on the overview tool page
   *
   * @return
   */
  private LinkedHashSet<String> getOverviewAllowedTools(String siteType) {

    // initially by "wsetup.home.toolids" + site type, and if missing, use "wsetup.home.toolids"
    // we want this ordered based on insertion order
    LinkedHashSet<String> toolids = new LinkedHashSet<>();

    if (this.serverConfigurationService.getStrings("wsetup.home.toolids." + siteType) != null) {
      toolids.addAll(
          Arrays.asList(
              this.serverConfigurationService.getStrings("wsetup.home.toolids." + siteType)));
    } else if (this.serverConfigurationService.getStrings("wsetup.home.toolids") != null) {
      toolids.addAll(
          Arrays.asList(this.serverConfigurationService.getStrings("wsetup.home.toolids")));
    }

    log.debug("getOverviewAllowedTools: {}", toolids);

    return toolids;
  }

  /**
   * Add a synoptic tool to the site
   *
   * @param toolId the main toolid as we then lookup which synoptic tool is associated, and if they
   *     are allowed.
   * @param sakaiSite the site to add the synoptic tool to
   */
  private void addSynopticTool(String toolId, org.sakaiproject.site.api.Site sakaiSite) {

    // check if this tool has a synoptic tool associated with it
    String synopticToolId = SYNOPTIC_TOOL_MAP.get(toolId);

    if (synopticToolId == null) {
      log.debug("addSynopticTools for toolId: {}, no associated synoptic tool", toolId);
      return;
    }

    // get the list of allowed tools on the overview page
    // this is ordered
    LinkedHashSet<String> overviewAllowedToolIds =
        this.getOverviewAllowedTools(sakaiSite.getType());

    if (!overviewAllowedToolIds.contains(synopticToolId)) {
      log.debug(
          "addSynopticTools for toolId: {}, not allowed. Allowed tools are: {}",
          toolId,
          overviewAllowedToolIds);
      return;
    }

    // get overview page
    SitePage overviewPage = getOverviewToolPage(sakaiSite);
    if (overviewPage == null) {
      log.error("Couldn't get overview tool to add synoptic tool.");
      return;
    }

    // do we already have it? some tools have the same synoptic tool
    boolean alreadyExists = !overviewPage.getTools(new String[] {synopticToolId}).isEmpty();
    if (alreadyExists) {
      log.debug(
          "addSynopticTools for toolId: {}, already exists on overview. Skipping.", synopticToolId);
      return;
    }

    // add it
    ToolConfiguration toolConfig = overviewPage.addTool();
    org.sakaiproject.tool.api.Tool synopticTool = this.toolManager.getTool(synopticToolId);
    toolConfig.setTool(synopticToolId, synopticTool);
    toolConfig.setTitle(synopticTool.getTitle());

    // update to two col layout
    overviewPage.setLayout(SitePage.LAYOUT_DOUBLE_COL);

    // determine what row this should be in based on the position of the toolid in the allowed tools
    // config
    List<String> toolPositions = new ArrayList<>(overviewAllowedToolIds);
    int toolPosition = toolPositions.indexOf(synopticToolId);

    if (toolPosition == -1) {
      toolPosition = 0;
    }

    log.debug("addSynopticTools for toolId: {}, position: {}", synopticToolId, toolPosition);

    // and put this tool in the second column (row,col, 0 based)
    toolConfig.setLayoutHints(toolPosition + ",1");

    // and set page position to match?
    // int i = 0;
    // while (i < toolPosition) {
    // toolConfig.moveUp();
    // i++;
    // }

    log.debug(
        "addSynopticTools for toolId: {}, added: {}. Updated overview page: {}",
        toolId,
        ToStringBuilder.reflectionToString(toolConfig, ToStringStyle.MULTI_LINE_STYLE),
        ToStringBuilder.reflectionToString(overviewPage, ToStringStyle.MULTI_LINE_STYLE));
  }

  // TODO removeSynopticTool
}
