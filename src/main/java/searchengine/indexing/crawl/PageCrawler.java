package searchengine.indexing.crawl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Connection;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import searchengine.config.IndexingConfig;
import searchengine.indexing.http.JsoupClient;
import searchengine.indexing.orchestration.StopSignal;
import searchengine.utils.UrlUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.RecursiveAction;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@RequiredArgsConstructor
public class PageCrawler extends RecursiveAction {

    private final StopSignal stopSignal;
    private final String url;
    private final long siteId;
    private final String siteRoot;

    private final VisitedUrls visited;
    private final JsoupClient jsoupClient;
    private final PagesQueue pagesQueue;
    private final IndexingConfig config;
    private final String referrer;
    private final int depth;

    @Override
    protected void compute() {


        if (stopSignal.isStopRequested()) return;
        if (depth > config.getMaxDepth()) return;

        if (!visited.markVisited(url)) {
            return;
        }

        log.info("[CRAWLER] start url={}, depth={}", url, depth);

        final String startUrl = url;

        try {
            applyDelay();
            if (stopSignal.isStopRequested()) return;

            Connection.Response resp = jsoupClient.fetch(startUrl, referrer);
            int code = resp.statusCode();

            String finalUrl = resp.url().toString();
            String path = UrlUtils.extractInternalPath(siteRoot, finalUrl);
            if (path == null) return;

            boolean html = isHtml(resp);
            boolean indexable = (code < 400) && html;

            String body = resp.body();
            if (body == null) body = "";

            pagesQueue.put(new PageDto(
                    siteId,
                    path,
                    code,
                    indexable ? body : ""
            ));

            if (!indexable) return;
            if (body.isBlank()) return;

            Document doc = resp.parse();

            List<PageCrawler> tasks = buildSubtasks(doc, finalUrl);
            if (!tasks.isEmpty()) {
                invokeAll(tasks);
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.debug("[CRAWL] Индексация остановлена. URL={}", startUrl);
        } catch (Exception e) {
            log.warn("[CRAWL] Ошибка при обработке страницы. URL={}, причина={}", startUrl, e.getMessage());
        }
    }

    private List<PageCrawler> buildSubtasks(Document doc, String baseUrl) {
        List<PageCrawler> tasks = new ArrayList<>();

        for (Element a : doc.select("a[href]")) {
            if (stopSignal.isStopRequested()) break;

            String path = UrlUtils.toInternalPath(siteRoot, baseUrl, a.attr("href"));
            if (path == null) continue;

            String abs = siteRoot + path;


            tasks.add(new PageCrawler(
                    stopSignal,
                    abs,
                    siteId,
                    siteRoot,
                    visited,
                    jsoupClient,
                    pagesQueue,
                    config,
                    referrer,
                    depth + 1
            ));
        }

        return tasks;
    }

    private boolean isHtml(Connection.Response resp) {
        String ct = resp.contentType();
        return ct != null && ct.toLowerCase().contains("text/html");
    }

    private void applyDelay() throws InterruptedException {
        Thread.sleep(
                ThreadLocalRandom.current()
                        .nextInt(config.getMinDelayMs(), config.getMaxDelayMs() + 1)
        );
    }
}
