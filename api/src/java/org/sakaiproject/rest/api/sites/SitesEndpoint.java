package org.sakaiproject.rest.api.sites;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.sakaiproject.authz.api.AuthzPermissionException;
import org.sakaiproject.authz.api.GroupNotDefinedException;
import org.sakaiproject.exception.IdInvalidException;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.exception.IdUsedException;
import org.sakaiproject.exception.PermissionException;
import org.sakaiproject.rest.api.WrappedResponse;
import org.sakaiproject.sitemanage.api.SiteManageApiService;
import org.sakaiproject.sitemanage.api.model.Site;
import org.sakaiproject.user.api.UserNotDefinedException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/sites")
public class SitesEndpoint {

  @Autowired SiteManageApiService siteManageApiService;

  @GetMapping(value = "/{siteId}")
  public Site getSite(@PathVariable String siteId) throws IdUnusedException {

    log.info("SitesEndpoint.getSite siteId: {}", siteId);

    return siteManageApiService.getSite(siteId);
  }

  @GetMapping
  public WrappedResponse getSites(
      @RequestParam(required = false) Integer term,
      @RequestParam(required = false) String user,
      @RequestParam(required = false, defaultValue = "30", name = "per-page") Integer perPage,
      @RequestParam(required = false, defaultValue = "0", name = "page") Integer pageNum)
      throws UserNotDefinedException {

    log.info("SitesEndpoint.getSites term: {}", term);
    log.info("SitesEndpoint.getSites user: {}", user);
    log.info("SitesEndpoint.getSites perPage: {}", perPage);
    log.info("SitesEndpoint.getSites pageNum: {}", pageNum);

    List<Site> data = this.siteManageApiService.getSites(term, user, perPage, pageNum);

    WrappedResponse response = new SitesResponse();
    response.wrap(data);

    log.info("SitesEndpoint.getSites data: {}", data);
    log.info("SitesEndpoint.getSites response: {}", response);

    return response;
  }

  @PostMapping
  public Site createSite(@RequestBody Site create)
      throws IdUnusedException, PermissionException, IdInvalidException, IdUsedException,
          GroupNotDefinedException, AuthzPermissionException {
    log.info("SitesEndpoint.createSite: {}", create);
    return this.siteManageApiService.createSite(create);
  }

  @PatchMapping(value = "/{siteId}")
  public Site updateSite(@PathVariable String siteId, @RequestBody Site update)
      throws IdUnusedException, PermissionException, IdInvalidException, IdUsedException,
          GroupNotDefinedException, AuthzPermissionException {

    log.info("SitesEndpoint.updateSite siteId: {}", siteId);
    log.info("SitesEndpoint.updateSite update: {}", update);

    update.setId(siteId);

    return this.siteManageApiService.updateSite(update);
  }
}
