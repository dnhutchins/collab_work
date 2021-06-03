package org.sakaiproject.search.elasticsearch;

import java.util.List;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.search.api.SearchAggregatedResult;
import org.sakaiproject.search.api.SearchResult;
import org.sakaiproject.site.api.SiteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Created by IntelliJ IDEA. User: jbush Date: 10/31/12 Time: 2:19 PM To change this template use
 * File | Settings | File Templates.
 */
public class ElasticSearchAggregatedResult implements SearchAggregatedResult {
  private static final Logger log = LoggerFactory.getLogger(ElasticSearchResult.class);
  private List<SearchResult> bucketResults;
  private String siteId;
  private SiteService siteService;
  private String randomUUIDString;

  public ElasticSearchAggregatedResult(
      List<SearchResult> bucketResults,
      String siteId,
      SiteService siteService,
      String randomUUIDString) {
    this.bucketResults = bucketResults;
    this.siteId = siteId;
    this.siteService = siteService;
    this.randomUUIDString = randomUUIDString;
  }

  @Override
  public String getSiteUrl() {
    long start = System.currentTimeMillis();
    try {
      String siteUrl = this.siteService.getSite(this.siteId).getUrl();
      log.debug(
          "Search Profile ElasticSearchAggregatedResult::getSiteUrl took:"
              + (System.currentTimeMillis() - start)
              + " Key:"
              + randomUUIDString);
      return siteUrl;
    } catch (IdUnusedException ex) {
      log.debug(
          "Search Profile ElasticSearchAggregatedResult::getSiteUrl took:"
              + (System.currentTimeMillis() - start)
              + " Key:"
              + randomUUIDString);
      return null;
    }
  }

  @Override
  public String getSiteTitle() {
    long start = System.currentTimeMillis();
    try {
      String siteTitle = this.siteService.getSite(this.siteId).getTitle();
      log.debug(
          "Search Profile ElasticSearchAggregatedResult::getSiteTitle took:"
              + (System.currentTimeMillis() - start)
              + " Key:"
              + randomUUIDString);
      return siteTitle;
    } catch (IdUnusedException ex) {
      log.debug(
          "Search Profile ElasticSearchAggregatedResult::getSiteTitle took:"
              + (System.currentTimeMillis() - start)
              + " Key:"
              + randomUUIDString);
      return null;
    }
  }

  @Override
  public String getSiteId() {
    return this.siteId;
  }

  @Override
  public List<SearchResult> getResults() {
    return this.bucketResults;
  }
}
