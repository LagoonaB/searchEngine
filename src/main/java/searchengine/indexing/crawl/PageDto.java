package searchengine.indexing.crawl;

public record PageDto(
        long siteId,
        String path,
        int code,
        String html
) {}
