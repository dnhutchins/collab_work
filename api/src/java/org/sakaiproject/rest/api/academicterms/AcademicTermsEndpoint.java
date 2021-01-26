package org.sakaiproject.rest.api.academicterms;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.BooleanUtils;
import org.sakaiproject.rest.api.WrappedResponse;
import org.sakaiproject.sitemanage.api.SiteManageApiService;
import org.sakaiproject.sitemanage.api.model.AcademicTerm;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/academic-terms")
public class AcademicTermsEndpoint {

  @Autowired SiteManageApiService siteManageApiService;

  @GetMapping
  public WrappedResponse getAcademicTerms(
      @RequestParam(required = false, defaultValue = "false") String active) {

    boolean onlyActive = BooleanUtils.toBoolean(active);

    log.info("AcademicTermsEndpoint.getAcademicTerms active: {}", active);
    log.info("AcademicTermsEndpoint.getAcademicTerms onlyActive: {}", onlyActive);

    List<AcademicTerm> data = siteManageApiService.getAcademicTerms(onlyActive);

    WrappedResponse response = new AcademicTermsResponse();
    response.wrap(data);

    log.info("AcademicTermsEndpoint.getAcademicTerms data: {}", data);
    log.info("AcademicTermsEndpoint.getAcademicTerms response: {}", response);

    return response;
  }
}
