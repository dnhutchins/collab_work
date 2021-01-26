package org.sakaiproject.rest.api.guidequestions;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.sakaiproject.rest.api.WrappedResponse;
import org.sakaiproject.sitemanage.api.SiteManageApiService;
import org.sakaiproject.sitemanage.api.model.GuideQuestion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/guide-questions")
public class GuideQuestionsEndpoint {

  @Autowired SiteManageApiService siteManageApiService;

  @GetMapping
  public WrappedResponse getGuideQuestions() {

    log.info("GuideQuestionsEndpoint.getGuideQuestions");

    List<GuideQuestion> data = this.siteManageApiService.getGuideQuestions();

    WrappedResponse response = new GuideQuestionsResponse();
    response.wrap(data);

    log.info("GuideQuestionsEndpoint.getGuideQuestions data: {}", data);
    log.info("GuideQuestionsEndpoint.getGuideQuestions response: {}", response);

    return response;
  }
}
