package org.sakaiproject.search.elasticsearch;

import com.google.common.collect.ForwardingList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.search.SearchHit;
import org.sakaiproject.search.api.*;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.user.api.UserDirectoryService;

/**
 * Created by IntelliJ IDEA. User: jbush Date: 10/31/12 Time: 2:19 PM To change this template use
 * File | Settings | File Templates.
 */
public class ElasticSearchList extends ForwardingList<SearchResult> implements SearchList {
  private final List<SearchResult> results;
  private final SearchResponse response;

  public ElasticSearchList(
      String searchTerms,
      SearchResponse response,
      ElasticSearchService elasticSearchService,
      ElasticSearchIndexBuilder searchIndexBuilder,
      UserDirectoryService userDirectoryService,
      String facetName,
      SiteService siteService,
      String randomUUIDString) {
    this.response = response;
    results = new ArrayList<SearchResult>();
    for (SearchHit hit : this.response.getHits()) {
      ElasticSearchResult result =
          new ElasticSearchResult(
              hit, searchIndexBuilder, userDirectoryService, siteService, randomUUIDString);
      results.add(result);
    }
  }

  @Override
  public Iterator<SearchResult> iterator(int startAt) {
    Iterator<SearchResult> iterator = iterator();
    // Skip the fist elements
    for (int i = 0; i < startAt && iterator.hasNext(); i++) iterator.next();
    return iterator;
  }

  @Override
  public int getFullSize() {
    if (response == null) {
      return 0;
    }
    return (int) response.getHits().getTotalHits();
  }

  @Override
  public int getStart() {
    return 0;
  }

  @Override
  protected List<SearchResult> delegate() {
    return Collections.unmodifiableList(results);
  }
}
