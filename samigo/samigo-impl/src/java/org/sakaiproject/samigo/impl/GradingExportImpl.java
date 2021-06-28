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
package org.sakaiproject.samigo.impl;

import org.sakaiproject.samigo.api.GradingExport;
import org.sakaiproject.tool.assessment.services.GradingService;

/**
 * The GradingAnalyasisExportAPI declares a shared interface for exporting assessment scoring data.
 *
 * @author David Hutchins <dnh8f@virginia.edu>
 */
public class GradingExportImpl implements GradingExport {

  @Override
  public ResponsesExport getAssessmentGradingExport(String assessmentId) {
    GradingService gradingService = new GradingService();
    return gradingService.getExportResponsesDataForAPI(assessmentId);
  }

  @Override
  public QuestionsExport getAssessmentGradingExportQuestions(String assessmentId) {
    GradingService gradingService = new GradingService();
    return gradingService.getExportQuestionDataForAPI(assessmentId);
  }

  @Override
  public AssessmentExport getExportAssessmentForAPI(String assessmentId) {
    GradingService gradingService = new GradingService();
    return gradingService.getExportAssessmentForAPI(assessmentId);
  }
}
