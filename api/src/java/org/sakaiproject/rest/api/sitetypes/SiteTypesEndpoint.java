package org.sakaiproject.rest.api.sitetypes;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.sakaiproject.rest.api.WrappedResponse;
import org.sakaiproject.sitemanage.api.SiteManageApiService;
import org.sakaiproject.sitemanage.api.model.SiteType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/site-types")
public class SiteTypesEndpoint {

  @Autowired SiteManageApiService siteManageApiService;

  @GetMapping
  public WrappedResponse getSiteTypes() {

    log.info("SiteTypesEndpoint.getSiteTypes");

    List<SiteType> data = siteManageApiService.getSiteTypes();

    WrappedResponse response = new SiteTypesResponse();
    response.wrap(data);

    log.info("SiteTypesEndpoint.getSiteTypes data: {}", data);
    log.info("SiteTypesEndpoint.getSiteTypes response: {}", response);

    return response;
  }
}
