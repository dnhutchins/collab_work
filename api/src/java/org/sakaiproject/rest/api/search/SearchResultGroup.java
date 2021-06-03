package org.sakaiproject.rest.api.search;

import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
class SearchResultGroup {

  private String siteId;
  private String siteTitle;

  private int resultCount;

  private List<SearchResultItem> results;
}
