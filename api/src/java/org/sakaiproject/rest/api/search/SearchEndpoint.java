package org.sakaiproject.rest.api.search;

import com.fasterxml.jackson.annotation.JsonView;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.sakaiproject.rest.api.RestApiException;
import org.sakaiproject.search.api.InvalidSearchQueryException;
import org.sakaiproject.search.api.SearchAggregatedList;
import org.sakaiproject.search.api.SearchAggregatedResult;
import org.sakaiproject.search.api.SearchList;
import org.sakaiproject.search.api.SearchResult;
import org.sakaiproject.search.api.SearchService;
import org.sakaiproject.site.api.SiteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/search")
public class SearchEndpoint {

  @Autowired SearchService searchService;
  @Autowired SiteService siteService;

  @GetMapping
  @JsonView(SearchResultView.Ungrouped.class)
  public SearchResults searchResults(
      @RequestParam String q,
      @RequestParam(required = false) List<String> siteIds,
      @RequestParam(defaultValue = "0") int pageIndex,
      @RequestParam(defaultValue = "50") int pageSize)
      throws InvalidSearchQueryException {

    SearchResults.SearchResultsBuilder resultsBuilder = SearchResults.builder();

    SearchList searchResults;
    searchResults = searchService.search(q, siteIds, pageIndex, pageSize);

    resultsBuilder
        .results(processSearchResults(searchResults))
        .resultCount(searchResults.getFullSize())
        .pageIndex(pageIndex)
        .pageSize(pageSize)
        .pageCount((searchResults.getFullSize() + pageSize - 1) / pageSize);

    return resultsBuilder.build();
  }

  @GetMapping("/grouped")
  @JsonView(SearchResultView.Grouped.class)
  public SearchResults searchResultsGrouped(
      @RequestParam String q,
      @RequestParam(required = false) List<String> siteIds,
      @RequestParam(defaultValue = "5") int groupSize,
      @RequestParam(defaultValue = "0") int pageIndex,
      @RequestParam(defaultValue = "20") int pageSize)
      throws InvalidSearchQueryException {

    SearchResults.SearchResultsBuilder resultsBuilder = SearchResults.builder();

    SearchAggregatedList searchResultGroups;
    searchResultGroups = searchService.searchAggregated(q, siteIds, pageIndex, pageSize, groupSize);

    SearchResultGroup.SearchResultGroupBuilder groupBuilder = SearchResultGroup.builder();
    for (SearchAggregatedResult searchGroup : searchResultGroups) {
      groupBuilder.siteId(searchGroup.getSiteId()).siteTitle(searchGroup.getSiteTitle());
      List<SearchResult> results = searchGroup.getResults();
      groupBuilder.resultCount(results.size()).results(processSearchResults(results));
      resultsBuilder.group(groupBuilder.build());
    }

    resultsBuilder
        .groupCount(searchResultGroups.getFullSize())
        .pageIndex(pageIndex)
        .pageSize(pageSize)
        .pageCount((searchResultGroups.getFullSize() + pageSize - 1) / pageSize);

    return resultsBuilder.build();
  }

  @GetMapping("/checkAccess")
  public ResponseEntity<Void> checkAccess(@RequestParam String reference) {
    if (searchService.canRead(reference)) return ResponseEntity.ok().build();
    return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
  }

  private List<SearchResultItem> processSearchResults(List<SearchResult> searchResults) {
    List<SearchResultItem> results = new ArrayList<>();
    for (SearchResult searchResult : searchResults) {
      SearchResultItem.SearchResultItemBuilder resultItemBuilder = SearchResultItem.builder();
      resultItemBuilder
          .title(searchResult.getTitle())
          .url(searchResult.getUrl())
          .toolId(searchResult.getTool())
          .mimeType(searchResult.getMime())
          .siteId(searchResult.getSiteId())
          .siteTitle(searchResult.getSiteTitle());

      Map<String, List<String>> highlights = searchResult.getHighlights();
      if (highlights != null) {
        if (highlights.containsKey("title")) {
          resultItemBuilder.titleHits(highlights.get("title"));
        }
        if (highlights.containsKey("contents")) {
          resultItemBuilder.bodyHits(highlights.get("contents"));
        }
      }

      if (searchResult.getAuthor() != null)
        resultItemBuilder.author(searchResult.getAuthor().getDisplayName());

      results.add(resultItemBuilder.build());
    }
    return results;
  }

  @ExceptionHandler(InvalidSearchQueryException.class)
  @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
  public RestApiException handleException(InvalidSearchQueryException e) {
    log.error(e.getMessage(), e);
    return new RestApiException("There was an error processing your search query.", e);
  }
}
