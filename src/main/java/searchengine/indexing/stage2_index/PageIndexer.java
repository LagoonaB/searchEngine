package searchengine.indexing.stage2_index;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import searchengine.config.IndexingConfig;
import searchengine.indexing.orchestration.StopSignal;
import searchengine.indexing.stage2_index.dto.PageRow;
import searchengine.lemmatization.core.LemmaCollector;

import java.util.List;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
public class PageIndexer implements Runnable {

    private final StopSignal stopSignal;
    private final IndexingConfig config;
    private final long siteId;

    private final IndexStorage dao;
    private final LemmaCollector extractor;

    @Override
    public void run() {
        int batchSize = Math.max(1, config.getBatchSize());
        long lastId = 0;

        while (!stopSignal.isStopRequested()) {

            List<PageRow> pages = dao.getNextPages(siteId, lastId, batchSize);
            if (pages.isEmpty()) {
                return;
            }

            for (PageRow page : pages) {
                if (stopSignal.isStopRequested()) return;

                lastId = page.pageId();

                String html = page.content();
                if (html == null || html.isBlank()) continue;

                try {
                    Map<String, Integer> lemmas = extractor.collectLemmaCountsFromHtml(html);
                    if (!lemmas.isEmpty()) {
                        dao.indexPage(siteId, page.pageId(), lemmas);
                    }
                } catch (Exception e) {
                    log.warn("[STAGE2] Failed to index page. siteId={}, pageId={}, msg={}",
                            siteId, page.pageId(), e.getMessage(), e);
                }
            }
        }
    }
}
