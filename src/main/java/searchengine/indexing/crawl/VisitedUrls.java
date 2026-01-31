    package searchengine.indexing.crawl;

    import searchengine.config.IndexingConfig;
    import searchengine.utils.UrlUtils;

    import java.util.Set;
    import java.util.concurrent.ConcurrentHashMap;

    public class VisitedUrls {

        private final Set<String> visited = ConcurrentHashMap.newKeySet();
        private final int maxPages;

        public VisitedUrls(IndexingConfig config) {
            this.maxPages = config.getMaxPages();
        }

        public boolean markVisited(String absoluteUrl) {
            if (visited.size() >= maxPages) {
                return false;
            }

            String normalized = UrlUtils.normalizeAbsoluteUrl(absoluteUrl);
            if (normalized == null) {
                return false;
            }

            return visited.add(normalized);
        }

        public int size() {
            return visited.size();
        }
    }

