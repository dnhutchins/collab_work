package org.sakaiproject.search.elasticsearch;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.codec.binary.Base64;
import org.apache.commons.lang.StringEscapeUtils;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.analysis.tokenattributes.OffsetAttribute;
import org.apache.lucene.analysis.tokenattributes.PositionIncrementAttribute;
import org.elasticsearch.action.admin.indices.analyze.AnalyzeResponse.AnalyzeToken;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.SearchHitField;
import org.elasticsearch.search.fetch.subphase.highlight.HighlightField;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.search.api.EntityContentProducer;
import org.sakaiproject.search.api.PortalUrlEnabledProducer;
import org.sakaiproject.search.api.SearchIndexBuilder;
import org.sakaiproject.search.api.SearchResult;
import org.sakaiproject.search.api.SearchService;
import org.sakaiproject.search.api.TermFrequency;
import org.sakaiproject.site.api.Site;
import org.sakaiproject.site.api.SiteService;
import org.sakaiproject.user.api.User;
import org.sakaiproject.user.api.UserDirectoryService;
import org.sakaiproject.user.api.UserNotDefinedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Created by IntelliJ IDEA. User: jbush Date: 10/31/12 Time: 2:19 PM To change this template use
 * File | Settings | File Templates.
 */
public class ElasticSearchResult implements SearchResult {
  private static final Logger log = LoggerFactory.getLogger(ElasticSearchResult.class);
  private int index;
  private SearchHit hit;
  private String newUrl;
  private SearchIndexBuilder searchIndexBuilder;
  private UserDirectoryService userDirectoryService;
  private SiteService siteService;
  private String randomUUIDString;

  public ElasticSearchResult(
      SearchHit hit,
      SearchIndexBuilder searchIndexBuilder,
      UserDirectoryService userDirectoryService,
      SiteService siteService,
      String randomUUIDString) {
    this.hit = hit;
    this.searchIndexBuilder = searchIndexBuilder;
    this.userDirectoryService = userDirectoryService;
    this.siteService = siteService;
    this.randomUUIDString = randomUUIDString;
  }

  @Override
  public float getScore() {
    return hit.getScore();
  }

  @Override
  public String getId() {
    return hit.getId();
  }

  @Override
  public Map<String, List<String>> getHighlights() {
    long start = System.currentTimeMillis();
    HashMap<String, List<String>> highlights = new HashMap<>();
    for (Map.Entry<String, HighlightField> entry : hit.getHighlightFields().entrySet()) {
      List<String> highlightStrings = new ArrayList<>();
      for (int i = 0; i < entry.getValue().fragments().length; i++)
        highlightStrings.add(entry.getValue().fragments()[i].toString());
      if (highlights.containsKey(entry.getKey())) {
        highlights.get(entry.getKey()).addAll(highlightStrings);
      } else {
        highlights.put(entry.getKey(), highlightStrings);
      }
    }
    log.debug(
        "Search Profile ElasticSearchResult::getHighlights took:"
            + (System.currentTimeMillis() - start)
            + " Key:"
            + randomUUIDString);
    return highlights;
  }

  @Override
  public String[] getFieldNames() {
    return hit.getFields().keySet().toArray(new String[hit.getFields().size()]);
  }

  @Override
  public String[] getValues(String string) {
    long start = System.currentTimeMillis();
    String[] values = new String[hit.getFields().size()];
    int i = 0;
    for (SearchHitField field : hit.getFields().values()) {
      values[i++] = field.getValue();
    }
    log.debug(
        "Search Profile ElasticSearchResult::getValues took:"
            + (System.currentTimeMillis() - start)
            + " Key:"
            + randomUUIDString);
    return values;
  }

  @Override
  public Map<String, String[]> getValueMap() {
    return new HashMap<String, String[]>();
  }

  @Override
  public String getUrl() {
    if (newUrl == null) {
      return getFieldFromSearchHit(SearchService.FIELD_URL);
    }
    return newUrl;
  }

  @Override
  public String getSiteTitle() {
    long start = System.currentTimeMillis();
    try {
      Site siteForTitle =
          this.siteService.getSite((String) getFieldFromSearchHit(SearchService.FIELD_SITEID));
      if (siteForTitle != null) {
        log.debug(
            "Search Profile ElasticSearchResult::getSiteTitle took:"
                + (System.currentTimeMillis() - start)
                + " Key:"
                + randomUUIDString);
        return siteForTitle.getTitle();
      } else {
        log.debug(
            "Search Profile ElasticSearchResult::getSiteTitle took:"
                + (System.currentTimeMillis() - start)
                + " Key:"
                + randomUUIDString);
        return null;
      }
    } catch (IdUnusedException ex) {
      log.debug(
          "Search Profile ElasticSearchResult::getSiteTitle took:"
              + (System.currentTimeMillis() - start)
              + " Key:"
              + randomUUIDString);
      return null;
    }
  }

  @Override
  public String getTitle() {
    return getFieldFromSearchHit(SearchService.FIELD_TITLE);
  }

  @Override
  public String getReference() {
    return getFieldFromSearchHit(SearchService.FIELD_REFERENCE);
  }

  @Override
  public TermFrequency getTerms() throws IOException {
    // if (facet == null) {
    //    return new ElasticSearchTermFrequency();
    // }

    String[] terms = {"test1", "test2"}; // new String[facet.getEntries().size()];
    int[] frequencies = {1, 2}; // new int[facet.getEntries().size()];

    // int i = 0;

    // for (TermsFacet.Entry termFacet : facet.getEntries()) {
    //    terms[i] = termFacet.getTerm().string();
    //    frequencies[i] = termFacet.getCount();
    //    i++;
    // }

    return new ElasticSearchTermFrequency(terms, frequencies);
  }

  @Override
  public User getAuthor() {
    long start = System.currentTimeMillis();
    String userId = getFieldFromSearchHit(SearchService.FIELD_AUTHOR);
    try {
      User user = userDirectoryService.getUser(userId);
      log.debug(
          "Search Profile ElasticSearchResult::getAuthor took:"
              + (System.currentTimeMillis() - start)
              + " Key:"
              + randomUUIDString);
      return user;
    } catch (UserNotDefinedException ex) {
      log.debug(
          "Search Profile ElasticSearchResult::getAuthor took:"
              + (System.currentTimeMillis() - start)
              + " Key:"
              + randomUUIDString);
      log.warn("User not found: " + ex.getId());
      return null;
    }
  }

  @Override
  public String getTool() {
    return getFieldFromSearchHit(SearchService.FIELD_TOOL);
  }

  @Override
  public boolean isCensored() {
    return false;
  }

  protected String getFieldFromSearchHit(String field) {
    return ElasticSearchIndexBuilder.getFieldFromSearchHit(field, hit);
  }

  @Override
  public String getSiteId() {
    return getFieldFromSearchHit(SearchService.FIELD_SITEID);
  }

  @Override
  public String getMime() {
    return getFieldFromSearchHit(SearchService.FIELD_MIME);
  }

  @Override
  public void toXMLString(StringBuilder sb) {
    sb.append("<result");
    sb.append(" index=\"").append(getIndex()).append("\" ");
    sb.append(" score=\"").append(getScore()).append("\" ");
    sb.append(" sid=\"").append(StringEscapeUtils.escapeXml(getId())).append("\" ");
    sb.append(" site=\"").append(StringEscapeUtils.escapeXml(getSiteId())).append("\" ");
    sb.append(" reference=\"").append(StringEscapeUtils.escapeXml(getReference())).append("\" ");
    try {
      sb.append(" title=\"")
          .append(new String(Base64.encodeBase64(getTitle().getBytes("UTF-8")), "UTF-8"))
          .append("\" ");
    } catch (UnsupportedEncodingException e) {
      sb.append(" title=\"").append(StringEscapeUtils.escapeXml(getTitle())).append("\" ");
    }
    sb.append(" tool=\"").append(StringEscapeUtils.escapeXml(getTool())).append("\" ");
    sb.append(" url=\"").append(StringEscapeUtils.escapeXml(getUrl())).append("\" />");
  }

  @Override
  public void setUrl(String newUrl) {
    this.newUrl = newUrl;
  }

  public boolean hasPortalUrl() {
    log.debug("hasPortalUrl(" + getReference());
    EntityContentProducer sep = searchIndexBuilder.newEntityContentProducer(getReference());
    if (sep != null) {
      log.debug("got ECP for " + getReference());
      if (PortalUrlEnabledProducer.class.isAssignableFrom(sep.getClass())) {
        log.debug("has portalURL!");
        return true;
      }
    }
    return false;
  }

  public int getIndex() {
    return index;
  }

  public void setIndex(int index) {
    this.index = index;
  }

  public SearchHit getHit() {
    return hit;
  }

  public void setHit(SearchHit hit) {
    this.hit = hit;
  }

  public class ElasticSearchTermFrequency implements TermFrequency {
    String[] terms;
    int[] frequencies;

    public ElasticSearchTermFrequency() {
      this.terms = new String[0];
      this.frequencies = new int[0];
    }

    public ElasticSearchTermFrequency(String[] terms, int[] frequencies) {
      this.terms = terms;
      this.frequencies = frequencies;
    }

    public String[] getTerms() {
      return terms;
    }

    public int[] getFrequencies() {
      return frequencies;
    }
  }

  public class ElasticSearchTokenStream extends TokenStream {

    public ElasticSearchTokenStream(List<AnalyzeToken> data) {
      tokens = data;
      reset();
    }

    private List<AnalyzeToken> tokens;
    private int index;
    private int lastpos = 0;

    @Override
    public void reset() {
      index = 0;
    }

    @Override
    public final boolean incrementToken() throws IOException {
      clearAttributes();
      if (index == tokens.size()) {
        return false;
      } else {
        AnalyzeToken tkn = tokens.get(index);
        offsetAtt.setOffset(tkn.getStartOffset(), tkn.getEndOffset());
        posIncrAtt.setPositionIncrement(tkn.getPosition() - lastpos);
        termAtt.setEmpty();
        termAtt.append(tkn.getTerm());
        lastpos = tkn.getPosition();
        index++;
        return true;
      }
    }

    private final CharTermAttribute termAtt = addAttribute(CharTermAttribute.class);
    private final OffsetAttribute offsetAtt = addAttribute(OffsetAttribute.class);
    private final PositionIncrementAttribute posIncrAtt =
        addAttribute(PositionIncrementAttribute.class);
  }
}
