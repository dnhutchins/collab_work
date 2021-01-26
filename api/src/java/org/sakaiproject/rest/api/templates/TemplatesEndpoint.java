package org.sakaiproject.rest.api.templates;

import com.fasterxml.jackson.annotation.JsonView;
import com.google.common.base.Enums;
import com.google.common.base.Strings;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.rest.api.WrappedResponse;
import org.sakaiproject.sitemanage.api.SiteManageApiService;
import org.sakaiproject.sitemanage.api.model.ItemView;
import org.sakaiproject.sitemanage.api.model.Template;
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
@RequestMapping("/templates")
public class TemplatesEndpoint {

  @Autowired SiteManageApiService siteManageApiService;

  @GetMapping
  @JsonView(ItemView.List.class)
  public WrappedResponse getTemplates(
      @RequestParam(required = false, name = "site-type", defaultValue = "course") String siteType,
      @RequestParam(required = false, defaultValue = "name") String orderby,
      @RequestParam(required = false, defaultValue = "asc") String sort) {

    Order orderBy =
        Enums.getIfPresent(Order.class, StringUtils.upperCase(Strings.nullToEmpty(orderby)))
            .orNull();
    Sort sortBy =
        Enums.getIfPresent(Sort.class, StringUtils.upperCase(Strings.nullToEmpty(sort))).orNull();

    log.info("TemplatesEndpoint.getTemplates orderby (raw): {}", orderby);
    log.info("TemplatesEndpoint.getTemplates sort (raw): {}", sort);
    log.info("TemplatesEndpoint.getTemplates siteType: {}", siteType);
    log.info("TemplatesEndpoint.getTemplates orderBy: {}", orderBy);
    log.info("TemplatesEndpoint.getTemplates sortBy: {}", sortBy);

    List<Template> data = this.siteManageApiService.getTemplates(siteType, orderBy, sortBy);

    WrappedResponse response = new TemplatesResponse();
    response.wrap(data);

    log.info("TemplatesEndpoint.getTemplates data: {}", data);
    log.info("TemplatesEndpoint.getTemplates response: {}", response);

    return response;
  }

  @GetMapping(value = "/{id}")
  @JsonView(ItemView.Single.class)
  public Template getTemplate(@PathVariable String id) throws IdUnusedException {

    log.info("TemplatesEndpoint.getTemplate id: {}", id);

    return siteManageApiService.getTemplate(id);
  }
}
