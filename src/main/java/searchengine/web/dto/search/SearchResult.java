package searchengine.web.dto.search;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@RequiredArgsConstructor
public class SearchResult {

    private String site;

    private String siteName;

    private String uri;

    private String title;

    private String snippet;

    private Double relevance;


}
