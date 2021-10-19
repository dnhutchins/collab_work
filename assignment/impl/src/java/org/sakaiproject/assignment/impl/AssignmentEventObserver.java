package org.sakaiproject.assignment.impl;

import static org.sakaiproject.assignment.api.AssignmentConstants.*;
import static org.sakaiproject.assignment.api.AssignmentServiceConstants.*;
import static org.sakaiproject.assignment.api.model.Assignment.GradeType.*;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Observable;
import java.util.Observer;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.StopWatch;
import org.sakaiproject.assignment.api.AssignmentReferenceReckoner;
import org.sakaiproject.assignment.api.AssignmentService;
import org.sakaiproject.assignment.api.model.Assignment;
import org.sakaiproject.assignment.api.model.AssignmentSubmission;
import org.sakaiproject.assignment.api.model.AssignmentSubmissionSubmitter;
import org.sakaiproject.assignment.api.persistence.AssignmentRepository;
import org.sakaiproject.event.api.Event;
import org.sakaiproject.event.api.EventTrackingService;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.exception.PermissionException;
import org.sakaiproject.service.gradebook.shared.AssessmentNotFoundException;
import org.sakaiproject.service.gradebook.shared.GradebookExternalAssessmentService;
import org.sakaiproject.service.gradebook.shared.GradebookService;
import org.sakaiproject.site.api.Group;
import org.sakaiproject.site.api.Site;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.tool.api.Session;
import org.sakaiproject.tool.api.SessionManager;
import org.sakaiproject.user.api.User;
import org.sakaiproject.user.api.UserDirectoryService;
import org.sakaiproject.user.api.UserNotDefinedException;
import org.sakaiproject.util.FormattedText;

@Slf4j
public class AssignmentEventObserver implements Observer {

  @Setter private AssignmentService assignmentService;
  @Setter private AssignmentRepository assignmentRepository;
  @Setter private EventTrackingService eventTrackingService;
  @Setter private GradebookService gradebookService;
  @Setter private GradebookExternalAssessmentService gradebookExternalAssessmentService;
  @Setter private UserDirectoryService userDirectoryService;
  @Setter private SiteService siteService;
  @Setter private SessionManager sessionManager;

  // whether to update all scores or single submission (based on event type)
  private enum SubmissionUpdateMode {
    SINGLE,
    BULK
  };

  public void init() {
    eventTrackingService.addLocalObserver(this);
  }

  public void destroy() {
    eventTrackingService.deleteObserver(this);
  }

  @Override
  public void update(Observable o, Object arg) {
    if (arg instanceof Event) {
      Event event = (Event) arg;
      if (event.getModify() && StringUtils.isNoneBlank(event.getEvent(), event.getContext())) {
        String[] parts = StringUtils.split(event.getResource(), '/');
        switch (event.getEvent()) {
          case "gradebook.updateAssignment": // gradebook item definition updated
            if (parts.length >= 5) {
              final String source = parts[0];
              final String gradebookId = parts[1];
              final String itemId = parts[2];
              // final String itemName = parts[3];
              final String maxPoints = parts[4];
              // final String itemDueDate = parts[5];
              // final String itemReleased = parts[6];
              // final String itemCounted = parts[7];
              // final String itemCategoryId = parts[8];
              // final String userRole = parts[9];
              log.debug(
                  "Updating scores for item {} in gradebook {} by {}", itemId, gradebookId, source);
              if ("gradebookng".equals(source)) {
                updateAssignmentSubmissions(
                    SubmissionUpdateMode.BULK, event.getContext(), itemId, null, null, null);
              } else {
                log.debug("Score update not supported for event with source of {}", source);
              }
            }
            break;
          case "gradebook.updateItemScore": // grade updated in gradebook lets attempt to update the
            // submission
            if (parts.length >= 5) {
              final String source = parts[0];
              final String gradebookId = parts[1];
              final String itemId = parts[2];
              final String studentId = parts[3];
              final String score = parts[4];
              log.debug(
                  "Updating score for user {} for item {} with score {} in gradebook {} by {}",
                  studentId,
                  itemId,
                  score,
                  gradebookId,
                  source);
              if ("gradebookng".equals(source)) {
                updateAssignmentSubmissions(
                    SubmissionUpdateMode.SINGLE,
                    event.getContext(),
                    itemId,
                    event.getUserId(),
                    studentId,
                    score);
              } else {
                log.debug("Score update not supported for event with source of {}", source);
              }
            }
            break;
          case "realm.upd": // group membership(s) have been changed
            // NOTE: don't care about realm.add since new groups won't be associated
            //       don't care about realm.del since associated groups are locked against deletion
            if (parts.length >= 5) {
              final String siteId = parts[2];
              final String groupId = parts[4];

              try {
                syncAssignmentGroups(siteId, groupId);
              } catch (Exception e) {
                log.warn(
                    "caught exception syncing groups for s {}, g {}: {} ; {}",
                    siteId,
                    groupId,
                    e.getMessage(),
                    e.getStackTrace());
              }
            }
            break;
          default:
            log.debug("This observer is not interested in event [{}]", event);
            break;
        }
      } else if (event.getModify() && StringUtils.isNotBlank(event.getEvent())) {
        // realm updates posted by CM have a null context
        String[] parts = StringUtils.split(event.getResource(), '/');
        switch (event.getEvent()) {
          case "realm.upd": // group membership(s) have been changed
            // NOTE: don't care about realm.add since new groups won't be associated
            //       don't care about realm.del since associated groups are locked against deletion
            if (parts.length >= 5) {
              final String siteId = parts[2];
              final String groupId = parts[4];

              // CmSync logs in and runs as admin, but the follow-up authzGroup provider sync
              // triggered by CM runs as 'null' user. This fails various assignment/gradebook
              // user permission checks, so we'll execute the sync method for these realms
              // as the 'admin' user as well
              Session session = sessionManager.getCurrentSession();
              final String sessionUserId = session.getUserId();
              final String sessionUserEid = session.getUserEid();
              if (sessionUserId == null) {
                session.setUserId(UserDirectoryService.ADMIN_ID);
                session.setUserEid(UserDirectoryService.ADMIN_EID);
              }

              try {
                syncAssignmentGroups(siteId, groupId);
              } catch (Exception e) {
                log.warn(
                    "caught exception syncing groups for s {}, g {}: {} ; {}",
                    siteId,
                    groupId,
                    e.getMessage(),
                    e.getStackTrace());
              }

              // restore the old session user if we switched it
              if (sessionUserId == null) {
                session.setUserId(sessionUserId);
                session.setUserEid(sessionUserEid);
              }
            }
            break;
          default:
            break;
        }
      }
    }
  }

  private void updateAssignmentSubmissions(
      final SubmissionUpdateMode updateMode,
      final String gradebookUid,
      final String gradebookItemId,
      final String graderId,
      final String studentId,
      final String score) {
    Optional<Assignment> assignment = Optional.empty();
    // Assignments stores the gradebook item name and not the id :(, so we need to look
    // it up
    try {
      org.sakaiproject.service.gradebook.shared.Assignment gradebookAssignment =
          gradebookService.getAssignmentByNameOrId(gradebookUid, gradebookItemId);
      assignment =
          Optional.ofNullable(
              assignmentService.getAssignmentForGradebookLink(
                  gradebookUid, gradebookAssignment.getName()));
      if (assignment.isPresent()) {
        final Assignment a = assignment.get();

        // if single-score change in gb, update just that student's submission
        // otherwise, update all submissions (gb item definition change in gb)
        if (updateMode == SubmissionUpdateMode.SINGLE) {
          updateSubmissionScore(
              a, gradebookAssignment, gradebookUid, gradebookItemId, graderId, studentId, score);
        } else {
          // only need to do the bulk-update on points-entry gradebooks, since percentage-based
          // gradebooks maintain the same *relative* scores
          if (gradebookService.getGradeEntryType(gradebookUid)
              == GradebookService.GRADE_TYPE_POINTS) {

            final Set<AssignmentSubmission> assignmentSubmissions =
                assignmentService.getSubmissions(a);
            for (AssignmentSubmission assignmentSubmission : assignmentSubmissions) {
              final Collection<User> submitters =
                  assignmentService.getSubmissionSubmittersAsUsers(assignmentSubmission);
              for (User submitter : submitters) {
                final org.sakaiproject.service.gradebook.shared.GradeDefinition gbGradeDef =
                    gradebookService.getGradeDefinitionForStudentForItem(
                        gradebookUid, Long.valueOf(gradebookItemId), submitter.getId());
                if (gbGradeDef != null) {
                  final String gbStudentScore = gbGradeDef.getGrade();
                  if (gbStudentScore != null) {
                    updateSubmissionScore(
                        a,
                        gradebookAssignment,
                        gradebookUid,
                        gradebookItemId,
                        null,
                        submitter.getId(),
                        gbStudentScore);
                  }
                }
              }
            }
          }
        }

      } else {
        log.warn("No matching assignment found with gradebook item id, {}", gradebookItemId);
      }
    } catch (IdUnusedException | PermissionException e) {
      if (!assignment.isPresent()) {
        log.warn(
            "Can't retrieve assignment for gradebook item id {}, {}",
            gradebookItemId,
            e.getMessage());
      } else {
        log.warn("Can't update assignment {}, {}", gradebookItemId, e.getMessage());
      }
    } catch (AssessmentNotFoundException anfe) {
      log.warn(
          "Can't retrieve gradebook assignment for gradebook {} and item {}, {}",
          gradebookUid,
          gradebookItemId,
          anfe.getMessage());
    }
  }

  private void updateSubmissionScore(
      final Assignment a,
      final org.sakaiproject.service.gradebook.shared.Assignment gradebookAssignment,
      final String gradebookUid,
      final String gradebookItemId,
      final String graderId,
      final String studentId,
      final String score) {
    Optional<AssignmentSubmission> submission = Optional.empty();
    try {
      final User user = userDirectoryService.getUser(studentId);
      submission = Optional.ofNullable(assignmentService.getSubmission(a.getId(), user.getId()));
      submission =
          Optional.ofNullable(
              submission.orElseGet(
                  () -> {
                    try {
                      return assignmentService.addSubmission(
                          a.getId(), assignmentService.getSubmitterIdForAssignment(a, user));
                    } catch (PermissionException e) {
                      log.warn(
                          "Can't access submission for assignment {} and user {}, {}",
                          a.getId(),
                          user.getId(),
                          e.getMessage());
                    }
                    return null;
                  }));

      if (submission.isPresent()) {
        AssignmentSubmission s = submission.get();
        final String grade;
        if (Assignment.GradeType.SCORE_GRADE_TYPE.equals(a.getTypeOfGrade())) {

          // convert based on asn/gb max point scaling
          Double scoreDbl = Double.valueOf(score);
          final Double aMaxPoints = new Double(a.getMaxGradePoint());
          final Double gbItemMaxPoints = gradebookAssignment.getPoints();

          if (gbItemMaxPoints > 0 && a.getScaleFactor() > 0) {
            if (gradebookService.getGradeEntryType(gradebookUid)
                == GradebookService.GRADE_TYPE_PERCENTAGE) {
              // convert to points (relative to gradebook weight) if percent-gb
              scoreDbl = (scoreDbl * gbItemMaxPoints) / 100;
            }
            if (!aMaxPoints.equals(gbItemMaxPoints * a.getScaleFactor())) {
              scoreDbl = (scoreDbl * aMaxPoints) / (gbItemMaxPoints * a.getScaleFactor());
            }

            // chop off any remainder post-scaling (rounding if needed)
            int scoreInt = (int) Math.round(scoreDbl * a.getScaleFactor());

            grade = String.valueOf(scoreInt);
          } else {
            // would be a divide-by-zero error
            grade = score;
          }
        } else {
          grade = score;
        }
        if (a.getIsGroup()) {
          // grades will show up as overrides for group assignments
          Set<AssignmentSubmissionSubmitter> submitters = s.getSubmitters();
          submitters
              .stream()
              .filter(u -> studentId.equals(u.getSubmitter()))
              .findAny()
              .ifPresent(u -> u.setGrade(grade));
        } else {
          s.setGrade(grade);
        }
        s.setGraded(true);
        if (graderId != null) // leave as-is for gb-item update
        s.setGradedBy(graderId);
        assignmentService.updateSubmission(s);
        log.debug(
            "Updated score for user {} for submission {} with score {}",
            studentId,
            s.getId(),
            score);
      } else {
        log.warn(
            "Submission not found for assignment {} and student {}, ", gradebookItemId, studentId);
      }
    } catch (PermissionException e) {
      if (!submission.isPresent()) {
        log.warn(
            "Can't retrieve submission for user {} for assignment {}, {}",
            studentId,
            a.getId(),
            e.getMessage());
      } else {
        log.warn("Can't update submission for user {}, {}", studentId, e.getMessage());
      }
    } catch (UserNotDefinedException e) {
      log.warn("Can't retrieve user {}, {}", studentId, e.getMessage());
    }
  }

  // syncAssignmentGroups()
  // compare current group-released submitter list w/ site group's membership, and keep in sync
  private void syncAssignmentGroups(final String siteId, final String groupId) {
    // start clock
    StopWatch stopWatch = new StopWatch();
    stopWatch.start();

    // get the list of submissions scoped to the given group
    Set<AssignmentSubmission> submissions = new HashSet();
    assignmentRepository
        .findAssignmentsBySite(siteId)
        .stream()
        .filter(a -> a.getIsGroup())
        .forEach(
            a -> {
              AssignmentSubmission s = null;
              try {
                s = assignmentRepository.findSubmissionForGroup(a.getId(), groupId);
              } catch (Exception e) {
                log.warn(
                    "exception caught during submission lookup for assignment {}, group {}: {}, {}",
                    a.getId(),
                    groupId,
                    e.getMessage(),
                    e.getStackTrace());
              }

              if (s != null) {
                submissions.add(s);
              }
            });

    final String realmId = "/site/" + siteId + "/group/" + groupId;
    log.debug("TIMER ({}): submissions fetch: {}", realmId, stopWatch.getTime());

    if (submissions == null || submissions.isEmpty()) {
      // no group-submission submissions, nothing to do
      return;
    }

    // get the list of intended group members via site group lookup
    Site site;
    Set<String> groupSubmitters = new HashSet<>();
    try {
      site = siteService.getSite(siteId);
      if (site == null) {
        return;
      }
      Group group = site.getGroup(groupId);
      if (group != null) {
        group
            .getMembers()
            .stream()
            .filter(
                m ->
                    (m.getRole().isAllowed(SECURE_ADD_ASSIGNMENT_SUBMISSION)
                            || group.isAllowed(m.getUserId(), SECURE_ADD_ASSIGNMENT_SUBMISSION))
                        && !m.getRole().isAllowed(SECURE_GRADE_ASSIGNMENT_SUBMISSION)
                        && !group.isAllowed(m.getUserId(), SECURE_GRADE_ASSIGNMENT_SUBMISSION))
            .forEach(
                member -> {
                  groupSubmitters.add(member.getUserId());
                });
      } else {
        log.warn("Group lookup failed for {} in site {}", groupId, siteId);
      }

    } catch (IdUnusedException iue) {
      log.warn(
          "Site not found while attempting to sync assignment submitters for site: {}, group: {}",
          groupId,
          siteId);
      return;
    } catch (Exception e) {
      log.warn(
          "exception caught during site lookup for site-id {}: {}, {}",
          siteId,
          e.getMessage(),
          e.getStackTrace());
      return;
    }

    log.debug("TIMER ({}): group membership fetch: {}", realmId, stopWatch.getTime());

    for (AssignmentSubmission s : submissions) {
      // assignment info (for logging and grade sync later)
      final String assignmentId = s.getAssignment() != null ? s.getAssignment().getId() : null;

      // get current list of submission's submitters
      Set<AssignmentSubmissionSubmitter> submissionSubmitters = s.getSubmitters();
      if (submissionSubmitters == null)
        submissionSubmitters = new HashSet<AssignmentSubmissionSubmitter>();

      // set up add/drop lists
      Set<String> submittersToAdd = new HashSet();
      Set<AssignmentSubmissionSubmitter> submittersToRemove = new HashSet();
      if (groupSubmitters.isEmpty()) {
        submittersToRemove.addAll(submissionSubmitters);
        submissionSubmitters.clear();
      } else {
        submittersToAdd.addAll(groupSubmitters);
        for (AssignmentSubmissionSubmitter ss : submissionSubmitters) {
          if (!groupSubmitters.contains(ss.getSubmitter())) {
            // remove
            submittersToRemove.add(ss);
          } else {
            // leave alone (remove from to-add list)
            submittersToAdd.remove(ss.getSubmitter());
          }
        }

        if (submittersToAdd.isEmpty() && submittersToRemove.isEmpty()) {
          // NOTE: assuming groups are kept in sync (and thus all submissions w/ same group have
          // same submitter list), could potentially return here and re-use lists?
          continue;
        }

        // remove the deleted submitters
        submissionSubmitters.removeAll(submittersToRemove);

        // now add any new submitters
        for (String sta : submittersToAdd) {
          AssignmentSubmissionSubmitter ass = new AssignmentSubmissionSubmitter();
          ass.setSubmitter(sta);
          ass.setSubmission(s);
          submissionSubmitters.add(ass);
        }
      }

      try {
        // update the submitter list
        assignmentRepository.updateSubmission(s);
        log.info(
            "COL-8459 assignment submitter list synced w/ site group; site: {}, group: {}, assignment {}, submission {}",
            siteId,
            groupId,
            assignmentId,
            s.getId());
      } catch (Exception e) {
        log.warn(
            "unexpected exception attempting to update submission {}: {} ; {}",
            s.getId(),
            e.getMessage(),
            e.getStackTrace());
      }

      log.debug(
          "TIMER ({}): finished group membership sync for submission {}: {}",
          realmId,
          s.getId(),
          stopWatch.getTime());

      // sync w/ gradebook for externally-maintained assignments, if needed
      // basic gist:
      //   push/add a grade for any added submitters (overwrite OK)
      //   remove grades for removed users (after excluding same student in other groups)
      if (s.getAssignment() != null) {
        final Assignment a = s.getAssignment();
        final String integrateWithGradebook =
            a.getProperties().get(NEW_ASSIGNMENT_ADD_TO_GRADEBOOK);
        String aRef = a.getProperties().get(PROP_ASSIGNMENT_ASSOCIATE_GRADEBOOK_ASSIGNMENT);
        if (aRef == null)
          aRef = AssignmentReferenceReckoner.reckoner().assignment(a).reckon().getReference();

        if (Assignment.GradeType.SCORE_GRADE_TYPE.equals(a.getTypeOfGrade())
            && aRef != null
            && integrateWithGradebook != null
            && !integrateWithGradebook.equals(GRADEBOOK_INTEGRATION_NO)) {

          try {
            if (gradebookService.isGradebookDefined(siteId)) {

              boolean isExternalAssignmentDefined =
                  gradebookExternalAssessmentService.isExternalAssignmentDefined(siteId, aRef);

              // only sync gradebook for externally-maintained assignments
              // don't want to overwrite or remove grades entered into gradebook
              if (!isExternalAssignmentDefined) {
                continue;
              }

              // set up maps/lists
              HashMap<String, String> gradesToAdd = new HashMap<String, String>();
              HashMap<String, String> commentsToAdd = new HashMap<String, String>();

              if (!submittersToAdd.isEmpty() && s.getGradeReleased()) {
                // lookup/format grade/comment
                String gradeString = StringUtils.trimToNull(s.getGrade());
                String commentString =
                    FormattedText.convertFormattedTextToPlaintext(s.getFeedbackComment());

                String grade =
                    gradeString != null ? getDisplayGrade(gradeString, a.getScaleFactor()) : null;

                for (String sta : submittersToAdd) {
                  gradesToAdd.put(sta, grade);
                  commentsToAdd.put(sta, commentString);
                }
              }

              Set<String> gradesToRemove = new HashSet<String>();
              if (!submittersToRemove.isEmpty()) {
                // get the list of other submissions for the assignment that are also released
                Set<AssignmentSubmission> assignmentSubmissions =
                    a.getSubmissions()
                        .stream()
                        .filter(
                            aSub ->
                                (!s.getId().equals(aSub.getId())
                                    && aSub.getSubmitters() != null
                                    && !aSub.getSubmitters().isEmpty()
                                    && aSub.getGradeReleased()
                                    && (StringUtils.isNotEmpty(aSub.getGrade())
                                        || StringUtils.isNotEmpty(aSub.getFeedbackComment()))))
                        .collect(Collectors.toSet());
                for (AssignmentSubmissionSubmitter str : submittersToRemove) {
                  // need to check for possibility of other groups containing same user
                  // multiple-membership is an error state and assignments tool will warn
                  // users of it, but don't want to delete released grades that may still be
                  // valid
                  AssignmentSubmission firstDupe = null;
                  for (AssignmentSubmission aSub : assignmentSubmissions) {
                    for (AssignmentSubmissionSubmitter subSub : aSub.getSubmitters()) {
                      if (str.getSubmitter().equals(subSub.getSubmitter())) {
                        firstDupe = aSub;
                        break;
                      }
                    }
                    if (firstDupe != null) break;
                  }

                  if (firstDupe != null) {
                    // if we have at least one other group sub w/ submitter, update gb with
                    // that one
                    final String firstDupeGradeString =
                        StringUtils.trimToNull(firstDupe.getGrade());
                    final String firstDupeGrade =
                        firstDupeGradeString != null
                            ? getDisplayGrade(firstDupeGradeString, a.getScaleFactor())
                            : null;
                    gradesToAdd.put(str.getSubmitter(), firstDupeGrade);

                    final String firstDupeComment =
                        FormattedText.convertFormattedTextToPlaintext(
                            firstDupe.getFeedbackComment());
                    commentsToAdd.put(str.getSubmitter(), firstDupeComment);

                  } else {
                    // if not, queue it for removal
                    // note: skipping release check, because currently, resubmitted submissions
                    //       clear the released bit, but leave grades in gradebook; students
                    //       removed from group(s) w/ submissions in this state still need their
                    //       grade removed from gb
                    gradesToRemove.add(str.getSubmitter());
                  }
                }
              }

              // now, process the gradebook adds/updates
              for (String gta : gradesToAdd.keySet()) {
                final String grade = gradesToAdd.get(gta);
                final String commentString = commentsToAdd.get(gta);
                // following code lifted from AssignmentToolUtils.integrateGradebook()
                gradebookExternalAssessmentService.updateExternalAssessmentScore(
                    siteId, aRef, gta, (grade != null) ? grade : "");
                gradebookExternalAssessmentService.updateExternalAssessmentComment(
                    siteId, aRef, gta, (commentString != null) ? commentString : "");
              } // end foreach gradesToAdd

              gradebookExternalAssessmentService.removeExternalAssessmentScores(
                  siteId, aRef, gradesToRemove);

              if (!gradesToAdd.isEmpty() || !gradesToRemove.isEmpty()) {
                log.info(
                    "COL-8459 assignment grades synced w/ gradebook; site {}, group {}, assignment {}, submission {}",
                    siteId,
                    groupId,
                    assignmentId,
                    s.getId());
              }
            } // end if (gbItemDefined)
          } catch (Exception e) {
            log.warn(
                "unexpected exception attempting to sync submission {} to gradebook {}: {} ; {}",
                s.getId(),
                siteId,
                e.getMessage(),
                e.getStackTrace());
          }

          log.debug(
              "TIMER ({}): finished gradebook sync for submission {}: {}",
              realmId,
              s.getId(),
              stopWatch.getTime());
        } // end if (various assignment checks)
      } // end if s.getAssignment() != null, end of gb-sync code
    } // end foreach submissions

    log.debug("TIMER ({}): assignment group sync complete: {}", realmId, stopWatch.getTime());
    stopWatch.stop();
  }

  private String getDisplayGrade(final String gradeString, final int factor) {
    return assignmentService.getGradeDisplay(gradeString, SCORE_GRADE_TYPE, factor);
  }
}
