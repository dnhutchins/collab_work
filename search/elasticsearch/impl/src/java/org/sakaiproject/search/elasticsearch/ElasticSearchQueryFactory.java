package org.sakaiproject.search.elasticsearch;

import static org.elasticsearch.index.query.QueryBuilders.boolQuery;
import static org.elasticsearch.index.query.QueryBuilders.matchPhraseQuery;
import static org.elasticsearch.index.query.QueryBuilders.matchQuery;
import static org.elasticsearch.index.query.QueryBuilders.multiMatchQuery;
import static org.elasticsearch.index.query.QueryBuilders.scriptQuery;
import static org.elasticsearch.index.query.QueryBuilders.termsQuery;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang.StringUtils;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.MultiMatchQueryBuilder;
import org.elasticsearch.script.Script;
import org.elasticsearch.script.ScriptType;
import org.sakaiproject.search.api.SearchService;

public class ElasticSearchQueryFactory {

  Map<String, Object> scriptParams = new HashMap<>();

  public ElasticSearchQueryFactory(
      String prefilterProtocol,
      String prefilterPort,
      String prefilterApi,
      String prefilterQuery,
      String prefilterField,
      String serverId) {

    this.scriptParams.put("serverId", serverId);
    this.scriptParams.put("api", prefilterApi);
    this.scriptParams.put("port", prefilterPort);
    this.scriptParams.put("protocol", prefilterProtocol);
    this.scriptParams.put("queryName", prefilterQuery);
    this.scriptParams.put("queryField", prefilterField);
  }

  public BoolQueryBuilder getQueryBuilder(
      String searchTerms, List<String> references, String sessionId) {
    this.scriptParams.put("sessionId", sessionId);
    BoolQueryBuilder outerQuery = boolQuery();
    MultiMatchQueryBuilder mainQuery =
        multiMatchQuery(searchTerms).type(MultiMatchQueryBuilder.Type.CROSS_FIELDS);
    mainQuery.minimumShouldMatch("3<75%");
    mainQuery.field(SearchService.FIELD_CONTENTS).field(SearchService.FIELD_TITLE, 2f);
    outerQuery.should(mainQuery);
    outerQuery.should(matchQuery(SearchService.FIELD_TITLE, searchTerms).boost(3f));

    outerQuery.must(
        scriptQuery(
            new Script(ScriptType.INLINE, "sakai_scripts", "checkStatus", this.scriptParams)));

    outerQuery.minimumShouldMatch(1);
    String[] searchTermsQuoted = StringUtils.substringsBetween(searchTerms, "\"", "\"");
    if (searchTermsQuoted != null) {
      for (String searchTermQuoted : searchTermsQuoted) {
        BoolQueryBuilder quotedTermQuery = boolQuery();
        quotedTermQuery.should(
            matchPhraseQuery(SearchService.FIELD_TITLE, searchTermQuoted).boost(2f));
        quotedTermQuery.should(
            matchPhraseQuery(SearchService.FIELD_CONTENTS, searchTermQuoted)
                .analyzer("sakai_main_analyzer"));
        quotedTermQuery.minimumShouldMatch(1);
        outerQuery.must(quotedTermQuery);
      }
    }

    if (references.size() > 0) {
      outerQuery.must(
          termsQuery(
              SearchService.FIELD_REFERENCE, references.toArray(new String[references.size()])));
    }

    return outerQuery;
  }
}
