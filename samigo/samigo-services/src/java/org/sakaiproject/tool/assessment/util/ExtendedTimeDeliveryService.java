/*
 * Copyright (c) 2016, The Apereo Foundation
 *
 * Licensed under the Educational Community License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *             http://opensource.org/licenses/ecl2
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package org.sakaiproject.tool.assessment.util;

import java.util.*;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.sakaiproject.authz.api.AuthzGroup;
import org.sakaiproject.authz.api.AuthzGroupService;
import org.sakaiproject.component.cover.ComponentManager;
import org.sakaiproject.tool.assessment.data.dao.assessment.ExtendedTime;
import org.sakaiproject.tool.assessment.data.dao.assessment.PublishedAssessmentData;
import org.sakaiproject.tool.assessment.facade.*;
import org.sakaiproject.tool.assessment.services.PersistenceService;
import org.sakaiproject.tool.assessment.services.assessment.PublishedAssessmentService;

/**
 * This class will instantiate with all the proper values for the current user's extended time
 * values for the given published assessment.
 *
 * @author pdagnall1
 * @author Leonardo Canessa
 */
@Slf4j
public class ExtendedTimeDeliveryService {
  private String siteId;
  private AuthzGroupService authzGroupService;

  @Getter @Setter private boolean extendedTime;
  @Getter @Setter private Integer timeLimit;
  @Getter @Setter private Date startDate;
  @Getter @Setter private Date dueDate;
  @Getter @Setter private Date retractDate;
  @Getter @Setter private Integer lateHandling;
  @Getter private Long publishedAssessmentId;

  /**
   * Creates an ExtendedTimeService object using the userId in the agentFacade as the current user
   *
   * @param publishedAssessment a published assessment object
   */
  public ExtendedTimeDeliveryService(PublishedAssessmentFacade publishedAssessment) {
    this(publishedAssessment, AgentFacade.getAgentString());
  }

  /**
   * Creates an ExtendedTimeDeliveryService object based on a specific agentId (userId)
   *
   * @param publishedAssessment a published assessment object
   * @param agentId a specific userId to look up
   */
  public ExtendedTimeDeliveryService(
      PublishedAssessmentFacade publishedAssessment, String agentId) {
    PublishedAssessmentService publishedAssessmentService = new PublishedAssessmentService();
    if (!assessmentInitialized(publishedAssessment)) {
      publishedAssessment =
          publishedAssessmentService.getPublishedAssessmentQuick(
              publishedAssessment.getPublishedAssessmentId().toString());
      ;
    }
    authzGroupService = ComponentManager.get(AuthzGroupService.class);

    // Grab the site id from the publishedAssessment because the user may
    // not be in a site
    // if they're taking the test via url.
    publishedAssessmentId = publishedAssessment.getPublishedAssessmentId();
    String pubId = publishedAssessmentId.toString();
    siteId = publishedAssessmentService.getPublishedAssessmentSiteId(pubId);
    PublishedAssessmentData pubData =
        publishedAssessmentService.getBasicInfoOfPublishedAssessment(pubId);

    ExtendedTimeFacade extendedTimeFacade =
        PersistenceService.getInstance().getExtendedTimeFacade();
    List<ExtendedTime> extendedTimes = extendedTimeFacade.getEntriesForPub(pubData);
    List<String> groups = getGroups(extendedTimes);
    String group = isUserInGroups(groups, agentId);

    ExtendedTime extendedTime = extendedTimeFacade.getEntryForPubAndUser(pubData, agentId);
    ExtendedTime groupExtendedTime = null;
    if (!group.isEmpty()) {
      groupExtendedTime = extendedTimeFacade.getEntryForPubAndGroup(pubData, group);
    }

    this.extendedTime = (extendedTime != null || groupExtendedTime != null);
    if (this.extendedTime) {
      ExtendedTime useMe;
      if (extendedTime != null) {
        useMe = extendedTime;
        log.info(
            "User '{}' extended time settings found for user for assessment '{}'", agentId, pubId);
      } else {
        useMe = groupExtendedTime;
        log.info(
            "Group '{}' extended time settings found for user '{}' for assessment '{}'",
            group,
            agentId,
            pubId);
      }

      this.timeLimit = useMe.getTimeLimit();
      this.startDate = useMe.getStartDate();
      this.dueDate = useMe.getDueDate();
      this.retractDate = useMe.getRetractDate();
      // Add a null check just in case, this should not be null for the UVA implementation which
      // removed
      // nulls from the exceptions UI (null meant use the assessment setting value).
      Integer lateHandling =
          (useMe.getLateHandling() == null)
              ? publishedAssessment.getLateHandling()
              : Integer.valueOf(useMe.getLateHandling());
      this.lateHandling = lateHandling;
    } else {
      this.timeLimit = 0;
      this.startDate = publishedAssessment.getStartDate();
      this.dueDate = publishedAssessment.getDueDate();
      this.retractDate = publishedAssessment.getRetractDate();
      this.lateHandling = publishedAssessment.getLateHandling();
    }
  }

  private List<String> getGroups(List<ExtendedTime> extendedTimeList) {
    List<String> list = new ArrayList<>();
    extendedTimeList.forEach(
        extendedTime -> {
          if (!"".equals(extendedTime.getGroup())) {
            list.add(extendedTime.getGroup());
          }
        });

    return list;
  }

  // Depending on the scope the assessment info sometimes is not initialized.
  private boolean assessmentInitialized(PublishedAssessmentFacade publishedAssessment) {
    if (publishedAssessment == null) {
      return false;
    }
    if (publishedAssessment.getStartDate() != null) {
      return true;
    }
    if (publishedAssessment.getDueDate() != null) {
      return true;
    }
    if (publishedAssessment.getRetractDate() != null) {
      return true;
    }

    return publishedAssessment.getTimeLimit() != null;
  }

  private String isUserInGroups(List<String> groups, String agentId) {
    boolean multipleGroups = false;
    String returnString = "";
    if (groups != null && !groups.isEmpty()) {
      for (String group : groups) {
        if (isUserInGroup(group, agentId)) {
          // If returnString isn't blank then we already found a group which means
          // this user has multiple group exceptions they could receive
          if (!"".equals(returnString)) {
            multipleGroups = true;
          }
          returnString = group;
        }
      }
    }
    if (multipleGroups) {
      log.info(
          "Multiple group extended time entries found for user '{}', group '{}' will be used",
          agentId,
          returnString);
    }

    return returnString;
  }

  private boolean isUserInGroup(String groupId, String agentId) {
    String realmId = "/site/" + siteId + "/group/" + groupId;
    boolean isMember = false;
    try {
      AuthzGroup group = authzGroupService.getAuthzGroup(realmId);
      if (group.getUserRole(agentId) != null) isMember = true;
    } catch (Exception e) {
      return false; // this isn't a group
    }
    return isMember;
  }
}
