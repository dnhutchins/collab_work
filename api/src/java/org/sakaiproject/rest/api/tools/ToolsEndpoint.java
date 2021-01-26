package org.sakaiproject.rest.api.tools;

import com.fasterxml.jackson.annotation.JsonView;
import com.google.common.base.Enums;
import com.google.common.base.Strings;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.sakaiproject.rest.api.WrappedResponse;
import org.sakaiproject.sitemanage.api.SiteManageApiService;
import org.sakaiproject.sitemanage.api.model.ItemView;
import org.sakaiproject.sitemanage.api.model.Tool;
import org.sakaiproject.sitemanage.api.type.Order;
import org.sakaiproject.sitemanage.api.type.Sort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/tools")
public class ToolsEndpoint {

  @Autowired SiteManageApiService siteManageApiService;

  @GetMapping(value = "/{toolId:.+}")
  @JsonView(ItemView.Single.class)
  public Tool getTool(@PathVariable String toolId) {

    log.info("ToolsEndpoint.getTool toolId: {}", toolId);

    return siteManageApiService.getTool(toolId);
  }

  @GetMapping
  @JsonView(ItemView.List.class)
  public WrappedResponse getTools(
      @RequestParam(required = false, name = "site-type", defaultValue = "course") String siteType,
      @RequestParam(required = false, defaultValue = "name") String orderby,
      @RequestParam(required = false, defaultValue = "asc") String sort,
      @RequestParam(required = false) List<String> tools) {

    Order orderBy =
        Enums.getIfPresent(Order.class, StringUtils.upperCase(Strings.nullToEmpty(orderby)))
            .orNull();
    Sort sortBy =
        Enums.getIfPresent(Sort.class, StringUtils.upperCase(Strings.nullToEmpty(sort))).orNull();

    log.info("ToolsEndpoint.getTools orderby (raw): {}", orderby);
    log.info("ToolsEndpoint.getTools sort (raw): {}", sort);
    log.info("ToolsEndpoint.getTools siteType: {}", siteType);
    log.info("ToolsEndpoint.getTools tools: {}", tools);
    log.info("ToolsEndpoint.getTools orderBy: {}", orderBy);
    log.info("ToolsEndpoint.getTools sortBy: {}", sortBy);

    List<Tool> data = this.siteManageApiService.getTools(tools, siteType, orderBy, sortBy);

    WrappedResponse response = new ToolsResponse();
    response.wrap(data);

    log.info("ToolsEndpoint.getTools data: {}", data);
    log.info("ToolsEndpoint.getTools response: {}", response);

    return response;
  }
}
