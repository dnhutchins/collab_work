package org.sakaiproject.rest.api.toolfamilies;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.sakaiproject.rest.api.WrappedResponse;
import org.sakaiproject.sitemanage.api.SiteManageApiService;
import org.sakaiproject.sitemanage.api.model.ToolFamily;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/tool-families")
public class ToolFamiliesEndpoint {

  @Autowired SiteManageApiService siteManageApiService;

  @GetMapping
  public WrappedResponse getToolFamilies(@RequestParam(required = false) String grouping) {

    log.info("ToolFamiliesEndpoint.getToolFamilies grouping: {}", grouping);

    List<ToolFamily> data = siteManageApiService.getToolFamilies(grouping);

    WrappedResponse response = new ToolFamiliesResponse();
    response.wrap(data);

    log.info("ToolFamiliesEndpoint.getToolFamiliess data: {}", data);
    log.info("ToolFamiliesEndpoint.getToolFamilies response: {}", response);

    return response;
  }

  @GetMapping(value = "/{id}")
  public ToolFamily getToolFamily(@PathVariable int id) {

    log.info("ToolFamiliesEndpoint.getToolFamily id: {}", id);

    // TODO if null, return 404
    return siteManageApiService.getToolFamily(id);
  }
}
