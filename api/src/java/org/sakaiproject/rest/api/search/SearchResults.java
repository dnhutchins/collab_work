package org.sakaiproject.rest.api.search;

import com.fasterxml.jackson.annotation.JsonView;
import java.util.List;
import lombok.Builder;
import lombok.Data;
import lombok.Singular;

@Data
@Builder
class SearchResults {

  private int pageCount;
  private int pageIndex;
  private int pageSize;

  @JsonView(SearchResultView.Ungrouped.class)
  private int resultCount;

  @JsonView(SearchResultView.Grouped.class)
  private int groupCount;

  @JsonView(SearchResultView.Ungrouped.class)
  private List<SearchResultItem> results;

  @JsonView(SearchResultView.Grouped.class)
  @Singular
  private List<SearchResultGroup> groups;
}
