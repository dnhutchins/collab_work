package org.sakaiproject.assignment.impl;

import java.util.Collection;
import java.util.Observable;
import java.util.Observer;
import java.util.Optional;
import java.util.Set;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.sakaiproject.assignment.api.AssignmentService;
import org.sakaiproject.assignment.api.model.Assignment;
import org.sakaiproject.assignment.api.model.AssignmentSubmission;
import org.sakaiproject.assignment.api.model.AssignmentSubmissionSubmitter;
import org.sakaiproject.event.api.Event;
import org.sakaiproject.event.api.EventTrackingService;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.exception.PermissionException;
import org.sakaiproject.service.gradebook.shared.AssessmentNotFoundException;
import org.sakaiproject.service.gradebook.shared.GradebookService;
import org.sakaiproject.user.api.User;
import org.sakaiproject.user.api.UserDirectoryService;
import org.sakaiproject.user.api.UserNotDefinedException;

@Slf4j
public class AssignmentEventObserver implements Observer {

  @Setter private AssignmentService assignmentService;
  @Setter private EventTrackingService eventTrackingService;
  @Setter private GradebookService gradebookService;
  @Setter private UserDirectoryService userDirectoryService;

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
          default:
            log.debug("This observer is not interested in event [{}]", event);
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
}
