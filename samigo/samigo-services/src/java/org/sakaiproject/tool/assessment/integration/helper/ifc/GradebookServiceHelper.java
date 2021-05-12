/**
 * ******************************************************************************** $URL$ $Id$
 * **********************************************************************************
 *
 * <p>Copyright (c) 2004, 2005, 2006, 2007, 2008 The Sakai Foundation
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
package org.sakaiproject.tool.assessment.integration.helper.ifc;

import java.io.Serializable;
import java.util.Map;
import org.sakaiproject.service.gradebook.shared.GradebookExternalAssessmentService;
import org.sakaiproject.tool.assessment.data.dao.assessment.PublishedAssessmentData;
import org.sakaiproject.tool.assessment.data.dao.grading.AssessmentGradingData;
import org.sakaiproject.tool.assessment.data.ifc.assessment.PublishedAssessmentIfc;

/**
 * Description: This is a context implementation helper delegate interface for the GradebookService
 * class. Using Spring injection via the integrationContext.xml selected by the build process for
 * the implementation.
 *
 * <p>Sakai Project Copyright (c) 2005
 *
 * <p>
 *
 * @author Ed Smiley <esmiley@stanford.edu>
 */
public interface GradebookServiceHelper extends Serializable {
  public boolean gradebookExists(String gradebookUId, GradebookExternalAssessmentService g);

  public boolean isGradebookExist(String SiteId);

  public void removeExternalAssessment(
      String gradebookUId, String publishedAssessmentId, GradebookExternalAssessmentService g)
      throws Exception;

  public boolean addToGradebook(
      PublishedAssessmentData publishedAssessment,
      Long categoryId,
      GradebookExternalAssessmentService g,
      Boolean extraCredit,
      Boolean released)
      throws Exception;

  public boolean updateGradebook(
      PublishedAssessmentIfc publishedAssessment, GradebookExternalAssessmentService g)
      throws Exception;

  public boolean isAssignmentDefined(String assessmentTitle, GradebookExternalAssessmentService g)
      throws Exception;

  public void updateExternalAssessmentScore(
      AssessmentGradingData ag, GradebookExternalAssessmentService g) throws Exception;

  public void updateExternalAssessmentScores(
      Long publishedAssessmentId,
      final Map<String, Double> studentUidsToScores,
      GradebookExternalAssessmentService g)
      throws Exception;

  public void updateExternalAssessmentComment(
      Long publishedAssessmentId,
      String studentUid,
      String comment,
      GradebookExternalAssessmentService g)
      throws Exception;

  public Long getExternalAssessmentCategoryId(
      String gradebookUId, String publishedAssessmentId, GradebookExternalAssessmentService g);

  public Boolean getExternalAssessmentExtraCredit(
      String gradebookUId, String publishedAssessmentId, GradebookExternalAssessmentService g);

  public Boolean getExternalAssessmentReleased(
      String gradebookUId, String publishedAssessmentId, GradebookExternalAssessmentService g);

  public String getAppName();
}
