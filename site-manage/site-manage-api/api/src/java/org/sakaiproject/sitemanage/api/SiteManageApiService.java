package org.sakaiproject.sitemanage.api;

import java.util.List;
import java.util.Set;
import org.sakaiproject.authz.api.AuthzPermissionException;
import org.sakaiproject.authz.api.GroupNotDefinedException;
import org.sakaiproject.exception.IdInvalidException;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.exception.IdUsedException;
import org.sakaiproject.exception.PermissionException;
import org.sakaiproject.sitemanage.api.model.AcademicTerm;
import org.sakaiproject.sitemanage.api.model.GuideQuestion;
import org.sakaiproject.sitemanage.api.model.GuidedSite;
import org.sakaiproject.sitemanage.api.model.Roster;
import org.sakaiproject.sitemanage.api.model.Site;
import org.sakaiproject.sitemanage.api.model.SiteRecommendation;
import org.sakaiproject.sitemanage.api.model.SiteType;
import org.sakaiproject.sitemanage.api.model.Template;
import org.sakaiproject.sitemanage.api.model.Tool;
import org.sakaiproject.sitemanage.api.model.ToolFamily;
import org.sakaiproject.sitemanage.api.type.Order;
import org.sakaiproject.sitemanage.api.type.RecommendationType;
import org.sakaiproject.sitemanage.api.type.RosterOrder;
import org.sakaiproject.sitemanage.api.type.Sort;
import org.sakaiproject.sitemanage.toolrecommendation.spi.ToolRecommendationScoreProvider;
import org.sakaiproject.user.api.UserNotDefinedException;

/** API for creating sites */
public interface SiteManageApiService {

  /**
   * Retrieves a list of tool families
   *
   * @param grouping optional filter for families with a matching grouping
   * @return List of {@link ToolFamily}s
   */
  List<ToolFamily> getToolFamilies(final String grouping);

  /**
   * Retrieves a single tool family
   *
   * @param id id of the tool family to return
   * @return {@link ToolFamily}
   */
  ToolFamily getToolFamily(int id);

  /**
   * Retrieves a list of tools, in alphabetical order by name (by default)
   *
   * @param toolIds Filter to show only the given tools
   * @param siteType limit to this site type
   * @param orderBy by “name” (alphabetical) or “popularity”
   * @param sort sort the tools “asc” or “desc”
   * @return list of {@link Tool}s
   */
  List<Tool> getTools(List<String> toolIds, String siteType, Order order, Sort sort);

  /**
   * Get an individual tool
   *
   * @param toolId id of tool, e.g. sakai.announcements
   * @return {@link Tool}
   */
  Tool getTool(String toolId);

  /**
   * Retrieves a list of site templates
   *
   * @param siteType limit to this site type
   * @param order by “name” (alphabetical) or “recommendation_score”
   * @param sort sort the tools “asc” or “desc”
   * @return list of {@link Template}s
   */
  List<Template> getTemplates(String siteType, Order order, Sort sort);

  /**
   * Retrieves a single template
   *
   * @param siteId template site id
   * @return {@link ToolFamily}
   * @throws IdUnusedException if site cannot be found
   */
  Template getTemplate(String siteId) throws IdUnusedException;

  /**
   * Get an individual site
   *
   * @param siteId
   * @return
   * @throws IdUnusedException if site cannot be found
   */
  Site getSite(String siteId) throws IdUnusedException;

  /**
   * Get a list of sites according to the criteria.
   *
   * <p>If {@link RecommendationType} is history, and a user parameter is also included, a maximum
   * of one site is returned. This site is the one that the user is most likely to duplicate, based
   * on their site creation history. Sites are always filtered to show only the ones that the
   * current user has permission to see information about.
   *
   * @param term Filter to only show sites for the given academic term (eg 1188)
   * @param userEid Filter to only show sites for which the given user identifier is a maintainer
   *     (eg mst3k)
   * @param perPage
   * @param pageNum
   * @return
   * @throws UserNotDefinedException
   */
  List<Site> getSites(Integer term, String userEid, int perPage, int pageNum)
      throws UserNotDefinedException;

  /**
   * Get a list of questions to be used in the site builder guide
   *
   * @return
   */
  List<GuideQuestion> getGuideQuestions();

  /**
   * Get a list of rosters according to the criteria
   *
   * @param term Filter for rosters in the given term
   * @param instructorEid Filter for rosters taught by the given user identifier
   * @param order Sort order among permitted values mnemonic, course, and section
   * @param sort Direction to sort rosters
   * @return
   */
  List<Roster> getRosters(String term, String instructorEid, RosterOrder order, Sort sort);

  /**
   * Get a single roster
   *
   * @param id id of the roster, eg FREN 1010-003
   * @return
   */
  Roster getRoster(String id);

  /**
   * Get the list of academic terms
   *
   * @param onlyActive only include active terms
   * @return
   */
  List<AcademicTerm> getAcademicTerms(boolean onlyActive);

  /**
   * Create a site
   *
   * @param site site data
   * @return the newly created site, hydrated to a full {@link Site} object
   * @throws PermissionException
   * @throws IdUnusedException
   * @throws IdUsedException
   * @throws IdInvalidException
   * @throws AuthzPermissionException
   * @throws GroupNotDefinedException
   */
  Site createSite(Site site)
      throws IdUnusedException, PermissionException, IdInvalidException, IdUsedException,
          GroupNotDefinedException, AuthzPermissionException;

  /**
   * Update a site
   *
   * @param site site data
   * @return the updated site, hydrated to a full {@link Site} object
   * @throws PermissionException
   * @throws IdUnusedException
   * @throws IdUsedException
   * @throws IdInvalidException
   * @throws AuthzPermissionException
   * @throws GroupNotDefinedException
   */
  Site updateSite(Site site)
      throws IdUnusedException, PermissionException, IdInvalidException, IdUsedException,
          GroupNotDefinedException, AuthzPermissionException;

  /**
   * Get the recommended tools for the site. Leverages the {@link ToolRecommendationScoreProvider}
   * framework
   *
   * @param site site data including guide question responses
   * @param order order of the results
   * @param sort ascending or descending
   * @return
   */
  SiteRecommendation getRecommendations(GuidedSite site, Order order, Sort sort);

  /**
   * Retrieves a list of site types
   *
   * @return a list of {@link SiteType}s
   */
  List<SiteType> getSiteTypes();

  /**
   * Update the rosters attached to a site. Note the site must already exist in Sakai.
   *
   * @param siteId the if of the site to update
   * @param rosters the new set of rosters for the site
   * @return the updated site
   * @throws AuthzPermissionException if the user can't update the site
   * @throws GroupNotDefinedException if the roster is invalid
   */
  void updateSiteRosters(String siteId, Set<String> rosters)
      throws IdUnusedException, GroupNotDefinedException, AuthzPermissionException;
}
