package searchengine.indexing.stage1_pages;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import searchengine.config.IndexingConfig;
import searchengine.domain.repository.SiteRepository;
import searchengine.indexing.crawl.PageDto;
import searchengine.indexing.crawl.PagesQueue;
import searchengine.indexing.orchestration.StopSignal;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
public class PageWriter implements Runnable {

    private final StopSignal stopSignal;
    private final PagesQueue queue;
    private final IndexingConfig config;

    private final JdbcTemplate jdbcTemplate;
    private final SiteRepository siteRepository;

    private final long siteId;

    @Override
    public void run() {
        List<PageDto> batch = new ArrayList<>(config.getBatchSize());
        long totalWritten = 0;

        try {
            while (!stopSignal.isStopRequested()
                    && !(queue.isClosed() && queue.isEmpty())) {

                PageDto payload = queue.poll(config.getWriterMaxWaitMs());
                if (payload != null) batch.add(payload);

                if (batch.size() >= config.getBatchSize()) {
                    totalWritten += flush(batch);
                }
            }

            if (!batch.isEmpty()) {
                totalWritten += flush(batch);
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.debug("[STAGE1][WRITER] interrupted, siteId={}, written={}", siteId, totalWritten);
        } catch (Exception e) {
            log.warn("[STAGE1][WRITER] error, siteId={}, written={}, msg={}", siteId, totalWritten, e.getMessage(), e);
        }
    }

    private int flush(List<PageDto> batch) {
        int size = batch.size();
        saveBatch(batch);
        batch.clear();
        return size;
    }

    @Transactional
    void saveBatch(List<PageDto> pages) {
        if (pages == null || pages.isEmpty()) return;

        String sql = """
            INSERT INTO pages (site_id, path, code, content)
            VALUES (?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                code = VALUES(code),
                content = VALUES(content)
            """;

        jdbcTemplate.batchUpdate(
                sql,
                pages,
                pages.size(),
                (ps, p) -> {
                    ps.setLong(1, p.siteId());
                    ps.setString(2, p.path());
                    ps.setInt(3, p.code());
                    ps.setString(4, p.html());
                }
        );

        siteRepository.touch(pages.getFirst().siteId(), LocalDateTime.now());
    }
}
