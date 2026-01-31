package searchengine.services;

import searchengine.web.dto.ApiResult;

public interface IndexingService {

    ApiResult startIndexing();

    ApiResult stopIndexing();

    ApiResult indexPage(String url);
}
