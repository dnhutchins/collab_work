package org.sakaiproject.rest.api.samigo;

import lombok.extern.slf4j.Slf4j;
import org.sakaiproject.samigo.api.GradingExport;
import org.sakaiproject.samigo.api.GradingExport.AssessmentExport;
import org.sakaiproject.samigo.api.GradingExport.QuestionsExport;
import org.sakaiproject.samigo.api.GradingExport.ResponsesExport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/samigo")
public class SamigoEndpoint {

  @Autowired GradingExport gradingExport;

  @GetMapping("/assessment/{assessmentId}")
  public ResponseEntity<AssessmentExport> getAssessment(@PathVariable String assessmentId) {

    AssessmentExport assessmentExport = gradingExport.getExportAssessmentForAPI(assessmentId);
    if (assessmentExport == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

    return new ResponseEntity<>(assessmentExport, HttpStatus.OK);
  }

  @GetMapping("/assessment/{assessmentId}/responses")
  public ResponseEntity<ResponsesExport> getAssessmentResponses(@PathVariable String assessmentId) {

    ResponsesExport responsesExport = gradingExport.getAssessmentGradingExport(assessmentId);
    if (responsesExport == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

    return new ResponseEntity<>(responsesExport, HttpStatus.OK);
  }

  @GetMapping("/assessment/{assessmentId}/questions")
  public ResponseEntity<QuestionsExport> getAssessmentQuestions(@PathVariable String assessmentId) {

    QuestionsExport questionsExport =
        gradingExport.getAssessmentGradingExportQuestions(assessmentId);
    if (questionsExport == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

    return new ResponseEntity<>(questionsExport, HttpStatus.OK);
  }
}
