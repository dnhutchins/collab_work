package org.sakaiproject.rest.api.rosters;

import com.google.common.base.Enums;
import com.google.common.base.Strings;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.sakaiproject.rest.api.WrappedResponse;
import org.sakaiproject.sitemanage.api.SiteManageApiService;
import org.sakaiproject.sitemanage.api.model.Roster;
import org.sakaiproject.sitemanage.api.type.RosterOrder;
import org.sakaiproject.sitemanage.api.type.Sort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/rosters")
public class RostersEndpoint {

  @Autowired SiteManageApiService siteManageApiService;

  @GetMapping
  public WrappedResponse getRosters(
      @RequestParam(required = false) String term,
      @RequestParam(required = false) String instructor,
      @RequestParam(required = false, defaultValue = "mnemonic,course,section") String orderby,
      @RequestParam(required = false, defaultValue = "asc") String sort,
      @RequestParam(required = false, defaultValue = "30", name = "per-page") Integer perPage,
      @RequestParam(required = false, defaultValue = "0", name = "page") Integer pageNum) {

    RosterOrder orderBy =
        Enums.getIfPresent(RosterOrder.class, processOrderByParam(orderby)).orNull();
    Sort sortBy =
        Enums.getIfPresent(Sort.class, StringUtils.upperCase(Strings.nullToEmpty(sort))).orNull();

    log.info("RostersEndpoint.getRosters term: {}", term);
    log.info("RostersEndpoint.getRosters instructor: {}", instructor);
    log.info("RostersEndpoint.getRosters orderby (raw): {}", orderby);
    log.info("RostersEndpoint.getRosters sort (raw): {}", sort);
    log.info("RostersEndpoint.getRosters orderBy: {}", orderBy);
    log.info("RostersEndpoint.getRosters sortBy: {}", sortBy);
    log.info("RostersEndpoint.getRosters perPage: {}", perPage);
    log.info("RostersEndpoint.getRosters pageNum: {}", pageNum);

    // note that paging is not currently supported

    List<Roster> data = siteManageApiService.getRosters(term, instructor, orderBy, sortBy);

    WrappedResponse response = new RostersResponse();
    response.wrap(data);

    log.info("RostersEndpoint.getRosters data: {}", data);
    log.info("RostersEndpoint.getRosters response: {}", response);

    return response;
  }

  @GetMapping(value = "/{id}")
  public Roster getRoster(@PathVariable String id) {

    log.info("RostersEndpoint.getRoster id: {}", id);

    return siteManageApiService.getRoster(id);
  }

  /**
   * Process this param since there is a fair bit going on and this makes it clearer
   *
   * @param rawParam
   * @return the processed version
   */
  private String processOrderByParam(String rawParam) {
    String processed = rawParam;
    processed = Strings.nullToEmpty(processed);
    processed = StringUtils.upperCase(processed);
    processed = StringUtils.remove(processed, " ");
    processed = StringUtils.replace(processed, ",", "_");

    log.info("RostersEndpoint.getRosters orderby (processed): {}", processed);

    return processed;
  }
}
