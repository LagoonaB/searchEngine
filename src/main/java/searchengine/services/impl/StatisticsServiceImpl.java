package searchengine.services.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import searchengine.domain.model.SiteEntity;
import searchengine.domain.model.Status;
import searchengine.domain.repository.LemmaRepository;
import searchengine.domain.repository.PageRepository;
import searchengine.domain.repository.SiteRepository;
import searchengine.services.StatisticsService;
import searchengine.web.dto.statistics.DetailedStatisticsItem;
import searchengine.web.dto.statistics.StatisticsData;
import searchengine.web.dto.statistics.StatisticsResponse;
import searchengine.web.dto.statistics.TotalStatistics;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements StatisticsService {

    private final SiteRepository siteRepository;
    private final PageRepository pageRepository;
    private final LemmaRepository lemmaRepository;

    @Override
    public StatisticsResponse getStatistics() {
        List<SiteEntity> siteEntityEntities = siteRepository.findAll();

        TotalStatistics total = new TotalStatistics();
        total.setSites(siteEntityEntities.size());
        total.setIndexing(siteRepository.existsByStatus(Status.INDEXING));

        List<DetailedStatisticsItem> detailed = new ArrayList<>(siteEntityEntities.size());

        for (SiteEntity siteEntity : siteEntityEntities) {
            DetailedStatisticsItem item = new DetailedStatisticsItem();
            item.setUrl(siteEntity.getUrl());
            item.setName(siteEntity.getName());
            item.setStatus(siteEntity.getStatus().toString());

            long time = siteEntity.getStatusTime()
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .getEpochSecond();

            item.setStatusTime(time);

            item.setError(siteEntity.getLastError());

            long pagesCount = pageRepository.countBySite_Id(siteEntity.getId());
            long lemmasCount = lemmaRepository.countBySite_Id(siteEntity.getId());
            item.setPages(pagesCount);
            item.setLemmas(lemmasCount);

            detailed.add(item);

            // Суммируем в общую статистику
            total.setPages(total.getPages() + pagesCount);
            total.setLemmas(total.getLemmas() + lemmasCount);
        }

        StatisticsData data = new StatisticsData();
        data.setTotal(total);
        data.setDetailed(detailed);

        StatisticsResponse response = new StatisticsResponse();
        response.setResult(true);
        response.setStatistics(data);
        return response;
    }
}