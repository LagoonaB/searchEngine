package searchengine.services.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import searchengine.config.IndexingConfig;
import searchengine.config.Site;
import searchengine.config.SitesList;
import searchengine.domain.repository.SiteRepository;
import searchengine.indexing.http.JsoupClient;
import searchengine.indexing.orchestration.StopSignal;
import searchengine.indexing.orchestration.SiteTask;
import searchengine.indexing.prepare.PrepareService;
import searchengine.indexing.single_page.SinglePageIndexing;
import searchengine.indexing.stage2_index.IndexStorage;
import searchengine.lemmatization.core.LemmaCollector;
import searchengine.services.IndexingService;
import searchengine.web.dto.ApiResult;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
@RequiredArgsConstructor
@Slf4j
public class IndexingServiceImpl implements IndexingService {

    private final IndexingConfig config;
    private final SitesList sitesList;
    private final SiteRepository siteRepository;
    private final JsoupClient jsoupClient;
    private final PrepareService prepareService;
    private final SinglePageIndexing singlePageIndexing;

    private final JdbcTemplate jdbcTemplate;
    private final LemmaCollector lemmaExtractor;
    private final IndexStorage indexStorage;

    private final AtomicBoolean running = new AtomicBoolean(false);

    private volatile StopSignal stopSignal;
    private volatile ExecutorService sitesExecutor;

    @Override
    public ApiResult startIndexing() {
        if (!running.compareAndSet(false, true)) {
            return ApiResult.error("Индексация уже запущена");
        }

        List<Site> siteConfigs = sitesList.getSites();
        if (siteConfigs == null || siteConfigs.isEmpty()) {
            running.set(false);
            return ApiResult.error("В конфигурации нет сайтов для индексации");
        }

        try {
            prepareService.cleanAndPrepare();

            stopSignal = new StopSignal();

            int poolSize = Math.max(1, Math.min(config.getParallelism(), siteConfigs.size()));
            sitesExecutor = Executors.newFixedThreadPool(poolSize);

            CountDownLatch latch = new CountDownLatch(siteConfigs.size());

            for (Site cfg : siteConfigs) {
                sitesExecutor.submit(new SiteTask(
                        latch,
                        stopSignal,
                        cfg,
                        config,
                        jsoupClient,
                        siteRepository,
                        jdbcTemplate,
                        indexStorage,
                        lemmaExtractor
                ));
            }

            new Thread(() -> awaitAndFinish(latch), "indexing-await").start();
            return ApiResult.success();

        } catch (Exception e) {
            StopSignal rc = stopSignal;
            if (rc != null) rc.requestStop();
            finishIndexing();
            return ApiResult.error("Ошибка старта индексации: " + e.getMessage());
        }
    }

    @Override
    public ApiResult stopIndexing() {
        if (!running.get()) {
            return ApiResult.error("Индексация не запущена");
        }

        StopSignal rc = stopSignal;
        if (rc != null) {
            rc.requestStop();
        }

        // помечаем все INDEXING как FAILED
        siteRepository.markIndexingAsFailed(
                LocalDateTime.now(),
                "Индексация остановлена пользователем"
        );

        // Важно: НЕ делаем finishIndexing() тут.
        // Пусть поток await корректно дождётся latch и завершит всё в одном месте.
        return ApiResult.success();
    }

    @Override
    public ApiResult indexPage(String url) {
        try {
            singlePageIndexing.indexOnePage(url);
            return ApiResult.success();
        } catch (Exception e) {
            return ApiResult.error("Данная страница находится за пределами сайтов, указанных в конфигурационном файле");
        }
    }

    private void awaitAndFinish(CountDownLatch latch) {
        try {
            latch.await();

            StopSignal rc = stopSignal;
            if (rc != null && rc.isStopRequested()) {
                log.info("Индексация остановлена пользователем");
            } else {
                log.info("Индексация завершена: все сайты успешно обработаны");
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Индексация была прервана");
        } finally {
            finishIndexing();
        }
    }

    private void finishIndexing() {
        if (!running.getAndSet(false)) return;

        ExecutorService exec = sitesExecutor;
        sitesExecutor = null;

        if (exec != null) {
            exec.shutdown();
            try {
                if (!exec.awaitTermination(60, TimeUnit.SECONDS)) {
                    exec.shutdownNow();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                exec.shutdownNow();
            }
        }

        stopSignal = null;
        log.info("Индексация корректно остановлена");
    }
}
