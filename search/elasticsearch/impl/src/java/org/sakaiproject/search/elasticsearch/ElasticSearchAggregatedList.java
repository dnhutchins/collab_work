package org.sakaiproject.search.elasticsearch;

import com.google.common.collect.ForwardingList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.aggregations.metrics.tophits.TopHits;
import org.sakaiproject.search.api.SearchAggregatedList;
import org.sakaiproject.search.api.SearchAggregatedResult;
import org.sakaiproject.search.api.SearchResult;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.user.api.UserDirectoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Created by IntelliJ IDEA. User: jbush Date: 10/31/12 Time: 2:19 PM To change this template use
 * File | Settings | File Templates.
 */
public class ElasticSearchAggregatedList extends ForwardingList<SearchAggregatedResult>
    implements SearchAggregatedList {
  private static final Logger log = LoggerFactory.getLogger(ElasticSearchResult.class);
  private final List<SearchAggregatedResult> results;
  private final SearchResponse response;
  private int fullSize = 0;

  public ElasticSearchAggregatedList(
      String searchTerms,
      SearchResponse response,
      ElasticSearchService elasticSearchService,
      ElasticSearchIndexBuilder searchIndexBuilder,
      UserDirectoryService userDirectoryService,
      SiteService siteService,
      String facetName,
      int pageRequest,
      int pageSize,
      String randomUUIDString) {
    this.response = response;
    results = new ArrayList<>();
    Terms siteBuckets = this.response.getAggregations().get("sites");
    int currentPage = 0;
    int currentItem = 0;
    long start = System.currentTimeMillis();
    for (Terms.Bucket siteBucket : siteBuckets.getBuckets()) {
      this.fullSize++;
      if (currentItem == pageSize) {
        currentPage++;
        currentItem = 0;
      }
      currentItem++;
      if (currentPage != pageRequest) continue;
      String siteId = siteBucket.getKeyAsString();
      TopHits siteHits = siteBucket.getAggregations().get("top");
      List<SearchResult> bucketResults = new ArrayList<>();
      for (SearchHit hit : siteHits.getHits()) {
        ElasticSearchResult result =
            new ElasticSearchResult(
                hit, searchIndexBuilder, userDirectoryService, siteService, randomUUIDString);
        bucketResults.add(result);
      }
      results.add(
          new ElasticSearchAggregatedResult(bucketResults, siteId, siteService, randomUUIDString));
    }
    log.debug(
        "Search Profile ElasticSearchAggregatedList::FILTERING took:"
            + (System.currentTimeMillis() - start)
            + " Key:"
            + randomUUIDString);
  }

  @Override
  public Iterator<SearchAggregatedResult> iterator(int startAt) {
    Iterator<SearchAggregatedResult> iterator = iterator();
    // Skip the fist elements
    for (int i = 0; i < startAt && iterator.hasNext(); i++) iterator.next();
    return iterator;
  }

  @Override
  public int getFullSize() {
    return this.fullSize;
  }

  @Override
  public int getStart() {
    return 0;
  }

  @Override
  protected List<SearchAggregatedResult> delegate() {
    return Collections.unmodifiableList(results);
  }
}
