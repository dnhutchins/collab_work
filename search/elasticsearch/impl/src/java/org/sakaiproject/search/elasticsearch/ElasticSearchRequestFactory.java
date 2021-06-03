package org.sakaiproject.search.elasticsearch;

import static org.elasticsearch.index.query.QueryBuilders.termsQuery;

import java.util.Collections;
import java.util.List;
import org.elasticsearch.action.search.SearchRequestBuilder;
import org.elasticsearch.action.search.SearchType;
import org.elasticsearch.client.transport.TransportClient;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.script.Script;
import org.elasticsearch.script.ScriptType;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.bucket.terms.Terms.Order;
import org.elasticsearch.search.fetch.subphase.highlight.HighlightBuilder;
import org.sakaiproject.search.api.SearchService;

public class ElasticSearchRequestFactory {
  private ElasticSearchRequestFactory() {}

  public static SearchRequestBuilder getRequestBuilder(
      BoolQueryBuilder outerQuery,
      String indexName,
      TransportClient client,
      List<String> siteIds,
      boolean aggregated,
      int pageRequest,
      int pageSize,
      int aggCount) {

    pageSize = Math.max(pageSize, 1);
    pageRequest = Math.max(pageRequest, 0);
    aggCount = aggCount <= 0 ? 1000 : aggCount;

    HighlightBuilder hb =
        new HighlightBuilder().field(SearchService.FIELD_CONTENTS).field(SearchService.FIELD_TITLE);

    SearchRequestBuilder searchRequestBuilder =
        client
            .prepareSearch(indexName)
            .setSearchType(SearchType.QUERY_THEN_FETCH)
            .setQuery(outerQuery)
            .setFetchSource(false)
            .setTypes(ElasticSearchService.SAKAI_DOC_TYPE);

    if (aggregated) {
      searchRequestBuilder
          .setSize(0)
          .highlighter(hb)
          .addAggregation(
              AggregationBuilders.terms("sites")
                  .size(10000)
                  .order(Order.aggregation("top_hit", false))
                  .field(SearchService.FIELD_SITEID)
                  .subAggregation(
                      AggregationBuilders.topHits("top")
                          .highlighter(hb)
                          .size(aggCount)
                          .storedField(SearchService.FIELD_SITEID)
                          .storedField(SearchService.FIELD_TITLE)
                          .storedField(SearchService.FIELD_URL)
                          .storedField(SearchService.FIELD_TYPE)
                          .storedField(SearchService.FIELD_TOOL)
                          .storedField(SearchService.FIELD_AUTHOR)
                          .storedField(SearchService.FIELD_MIME)
                          .storedField(SearchService.FIELD_REFERENCE))
                  .subAggregation(
                      AggregationBuilders.max("top_hit")
                          .script(
                              new Script(
                                  ScriptType.INLINE,
                                  "painless",
                                  "_score",
                                  Collections.emptyMap()))));
    } else {
      searchRequestBuilder
          .setFrom(pageRequest * pageSize)
          .setSize(pageSize)
          .highlighter(hb)
          .addStoredField(SearchService.FIELD_SITEID)
          .addStoredField(SearchService.FIELD_TITLE)
          .addStoredField(SearchService.FIELD_URL)
          .addStoredField(SearchService.FIELD_TYPE)
          .addStoredField(SearchService.FIELD_TOOL)
          .addStoredField(SearchService.FIELD_AUTHOR)
          .addStoredField(SearchService.FIELD_MIME)
          .addStoredField(SearchService.FIELD_REFERENCE);
    }

    // if we have sites filter results to include only the sites included
    if (siteIds.size() > 0) {
      outerQuery.must(
          termsQuery(SearchService.FIELD_SITEID, siteIds.toArray(new String[siteIds.size()])));
    }

    return searchRequestBuilder;
  }
}
