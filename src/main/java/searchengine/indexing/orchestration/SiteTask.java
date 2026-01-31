package searchengine.indexing.orchestration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import searchengine.config.IndexingConfig;
import searchengine.config.Site;
import searchengine.domain.model.SiteEntity;
import searchengine.domain.model.Status;
import searchengine.domain.repository.SiteRepository;
import searchengine.indexing.crawl.PageCrawler;
import searchengine.indexing.crawl.PagesQueue;
import searchengine.indexing.crawl.VisitedUrls;
import searchengine.indexing.http.JsoupClient;
import searchengine.indexing.stage1_pages.PageWriter;
import searchengine.indexing.stage2_index.IndexStorage;
import searchengine.indexing.stage2_index.PageIndexer;
import searchengine.lemmatization.core.LemmaCollector;
import searchengine.utils.UrlUtils;

import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ForkJoinPool;

@Slf4j
@RequiredArgsConstructor
public class SiteTask implements Runnable {

    private final CountDownLatch latch;
    private final StopSignal runtime;

    private final Site siteConfig;
    private final IndexingConfig config;
    private final JsoupClient jsoupClient;
    private final SiteRepository siteRepository;

    private final JdbcTemplate jdbcTemplate;
    private final IndexStorage indexStorage;
    private final LemmaCollector lemmaExtractor;

    @Override
    public void run() {

        String siteRoot = siteConfig.getUrl();

        PagesQueue queue = null;
        ForkJoinPool crawlerPool = null;

        try {
            if (runtime.isStopRequested()) {
                fail(siteRoot, "Индексация остановлена пользователем");
                return;
            }

            SiteEntity site = siteRepository.findByUrl(siteRoot)
                    .orElseThrow(() -> new IllegalStateException("SiteEntity not prepared before indexing: " + siteRoot));

            long siteId = site.getId();

            queue = new PagesQueue(config.getQueueCapacity());
            VisitedUrls visited = new VisitedUrls(config);

            Thread writer = startPageWriter(siteId, queue);

            crawlerPool = startCrawler(siteRoot, siteId, queue, visited);

            queue.close();
            writer.join();

            if (!runtime.isStopRequested()) {
                startPageIndexer(siteId);
                markIndexed(siteRoot);
            } else {
                fail(siteRoot, "Индексация остановлена пользователем");
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail(siteRoot, shortMessage(e));
        } catch (Throwable e) {
            log.error("[SITE] ERROR {} {}", siteRoot, shortMessage(e), e);
            fail(siteRoot, shortMessage(e));
        } finally {
            if (queue != null) queue.close();
            if (crawlerPool != null) crawlerPool.shutdown();
            latch.countDown();
        }
    }

    private Thread startPageWriter(long siteId, PagesQueue queue) {
        PageWriter worker = new PageWriter(runtime, queue, config, jdbcTemplate, siteRepository, siteId);
        Thread thread = new Thread(worker, "site-" + siteId + "-page-writer");
        thread.start();
        return thread;
    }

    private ForkJoinPool startCrawler(String siteRoot, long siteId, PagesQueue queue, VisitedUrls visited) {
        PageCrawler crawler = new PageCrawler(
                runtime,
                siteRoot,
                siteId,
                siteRoot,
                visited,
                jsoupClient,
                queue,
                config,
                siteRoot,
                0
        );

        ForkJoinPool pool = new ForkJoinPool(config.getCrawlerParallelism());
        pool.invoke(crawler);
        return pool;
    }

    private void startPageIndexer(long siteId) {
        new PageIndexer(runtime, config, siteId, indexStorage, lemmaExtractor).run();
    }

    private void markIndexed(String siteRoot) {
        siteRepository.updateStatusByUrlIf(siteRoot, Status.INDEXING, Status.INDEXED, LocalDateTime.now(), null);
    }

    private void fail(String siteRoot, String reason) {
        siteRepository.updateStatusByUrlIf(siteRoot, Status.INDEXING, Status.FAILED, LocalDateTime.now(), reason);
    }

    private String shortMessage(Throwable error) {
        String message = error.getMessage();
        return (message == null || message.isBlank()) ? error.getClass().getSimpleName() : message;
    }

}
