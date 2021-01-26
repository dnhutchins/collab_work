package org.sakaiproject.rest.api.recommendedtoolset;

import lombok.extern.slf4j.Slf4j;
import org.sakaiproject.sitemanage.api.SiteManageApiService;
import org.sakaiproject.sitemanage.api.model.SiteRecommendation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/recommended-toolset")
public class RecommendedToolsetEndpoint {

  @Autowired SiteManageApiService siteManageApiService;

  @PostMapping
  public SiteRecommendation getRecommendations(@RequestBody RecommendedToolsetRequest request) {

    log.info("RecommendedToolsetEndpoint.getRecommendations: {}", request);

    return this.siteManageApiService.getRecommendations(
        request.getGuidedSite(), request.getOrder(), request.getSort());
  }
}
