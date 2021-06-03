package org.sakaiproject.rest.api.search;

import com.fasterxml.jackson.annotation.JsonView;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
class SearchResultItem {

  private String title;

  private String author;

  @JsonView(SearchResultView.Ungrouped.class)
  private String siteId;

  @JsonView(SearchResultView.Ungrouped.class)
  private String siteTitle;

  private String toolId;

  private String mimeType;

  private String url;

  private List<String> titleHits;
  private List<String> bodyHits;
}
