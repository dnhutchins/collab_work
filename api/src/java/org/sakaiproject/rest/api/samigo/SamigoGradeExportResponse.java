package org.sakaiproject.rest.api.samigo;

import java.util.Map;
import org.sakaiproject.samigo.api.GradingExport.AssessmentExport;
import org.sakaiproject.samigo.api.GradingExport.QuestionsExport;
import org.sakaiproject.samigo.api.GradingExport.ResponsesExport;

public class SamigoGradeExportResponse {
  public AssessmentExport assessmentExport;
  public ResponsesExport responsesExport;
  public QuestionsExport questionsExport;
  public Map<String, String> messages;
}
