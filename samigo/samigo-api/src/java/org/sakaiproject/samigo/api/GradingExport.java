/**
 * ******************************************************************************** $URL$ $Id$
 * **********************************************************************************
 *
 * <p>Copyright (c) 2004, 2005, 2006, 2008 The Sakai Foundation
 *
 * <p>Licensed under the Educational Community License, Version 2.0 (the "License"); you may not use
 * this file except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.opensource.org/licenses/ECL-2.0
 *
 * <p>Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * <p>********************************************************************************
 */
package org.sakaiproject.samigo.api;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * The GradingAnalyasisExportAPI declares a shared interface for exporting assessment scoring data.
 *
 * @author David Hutchins <dnh8f@virginia.edu>
 */
public interface GradingExport {
  public ResponsesExport getAssessmentGradingExport(String assessmentId);

  public QuestionsExport getAssessmentGradingExportQuestions(String assessmentId);

  public AssessmentExport getExportAssessmentForAPI(String assessmentId);

  public class QuestionResponseItem {
    public String id;
    public Long questionTextId;
    public Long gradingId;
    public Long pubItemId;
    public String mainText;
    public String questionAsked;
    public String gradingComments;
    public Boolean isCorrect;
    public Boolean selected;
    public Double autoScore;
    public Double overrideScore;
  }

  public class QuestionResponse {
    public Long id;
    public Double autoScore;
    public Double overrideScore;
    public List<QuestionResponseItem> responseItems;
    public List<ResponseAttachment> responseAttachments;
  }

  public class ResponseAttachment {
    public Long id;
    public String description;
    public Long attachmentType;
    public String filename;
  }

  public class ResponseStudent {
    public String userName;
    public String firstName;
    public String lastName;
    public String id;
  }

  public class StudentResponses {
    public List<StudentResponse> studentResponse;
    public ResponseStudent student;
  }

  public class StudentResponse {
    public Long id;
    public Long submissionOrder;
    public Double finalScore;
    public String assessmentGradingComments;
    public Integer numSubmission;
    public Integer timeElapsed;
    public Boolean submittedForGrade;
    public Boolean isAutoSubmited;
    public Boolean isLate;
    public Boolean isRecorded;
    public Double totalAutoScore;
    public Double totalOverrideScore;
    public Date attempDate;
    public Date gradeDate;
    public Date submitDate;
    // public Map<String, String> partScores;
    public List<QuestionResponse> responses;
  }

  public class ResponsesExport {
    public Integer numStudents;
    public Integer numResponses;
    public Boolean anonymous;
    public List<StudentResponses> students;
  }

  public class AssessmentExport {
    public String id;
    public String title;
    public String description;
    public String createdBy;
    public Date createdDate;
    public Date dueDate;
    public Date startDate;
    public String releaseTo;
    public List<String> releaseToGroupsList;
    public String ownerSite;
    public String ownerSiteId;
    public Double totalScore;
    public Integer timeLimit;
  }

  public class AnswerExport {
    public String id;
    public String label;
    public Long sequence;
    public String text;
    public Boolean isCorrect;
  }

  public class QuestionText {
    public Long id;
    public Long sequence;
    public String text;
    public List<AnswerExport> answers;
  }

  public class QuestionExport {
    public Long id;
    public Integer sequence;
    public Long type;
    public String description;
    public String instruction;
    public String questionHash;
    public List<QuestionText> texts;
    public Map<String, String> metadata;
    public List<QuestionAttachmentExport> attachments;
  }

  public class QuestionAttachmentExport {
    public Long id;
    public String filename;
    public String resoueceId;
    public String mimeType;
    public String description;
    public String createdBy;
    public Long fileSize;
    public Long attachmentType;
    public Date createdDate;
    public Boolean isLink;
  }

  public class SectionsExport {
    public Long id;
    public Integer sequence;
    public String description;
    public List<QuestionExport> questions;
  }

  public class QuestionsExport {
    public List<SectionsExport> sections;
  }
}
