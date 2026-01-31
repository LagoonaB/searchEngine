package searchengine.web.dto.search;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SearchResponse {

    private boolean result;

    private int count;

    private List<SearchResult> data;

    private String error;

    public static SearchResponse success(int count, List<SearchResult> data) {
        return new SearchResponse(true, count, data, null);
    }

    public static SearchResponse error(String message) {
        return new SearchResponse(false, 0, null, message);
    }
}
