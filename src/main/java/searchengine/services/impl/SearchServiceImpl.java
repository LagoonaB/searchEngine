package searchengine.services.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import searchengine.domain.model.LemmaEntity;
import searchengine.domain.model.PageEntity;
import searchengine.domain.model.SiteEntity;
import searchengine.domain.repository.PageRepository;
import searchengine.lemmatization.core.LemmaCollector;
import searchengine.search.lemma.LemmaSelection;
import searchengine.search.match.PageMatchFinder;
import searchengine.search.rank.RelevanceCalculator;
import searchengine.search.scope.SearchScopeResolver;
import searchengine.search.snippet.SnippetBuilder;
import searchengine.search.storage.SearchStorage;
import searchengine.services.SearchService;
import searchengine.web.dto.search.SearchResponse;
import searchengine.web.dto.search.SearchResult;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SearchServiceImpl implements SearchService {

    private final SearchScopeResolver scopeResolver;
    private final LemmaCollector lemmaExtractor;
    private final LemmaSelection lemmaSelection;
    private final PageMatchFinder pageMatchFinder;
    private final RelevanceCalculator relevanceCalculator;
    private final SearchStorage searchStorage;

    private final PageRepository pageRepository;
    private final SnippetBuilder snippetBuilder;

    @Override
    public SearchResponse search(String query, String site, int offset, int limit) {

        if (query == null || query.isBlank()) {
            return SearchResponse.error("Задан пустой поисковый запрос");
        }

        offset = Math.max(0, offset);
        limit = (limit <= 0) ? 20 : limit;

        List<SiteEntity> sites = scopeResolver.resolve(site);
        if (sites.isEmpty()) {
            return SearchResponse.error("Сайт не найден или не проиндексирован");
        }

        Set<String> queryLemmas = lemmaExtractor.collectLemmasFromQuery(query);
        if (queryLemmas.isEmpty()) {
            return SearchResponse.error("Задан пустой поисковый запрос (или только стоп-слова)");
        }

        Map<Long, Double> absAll = new HashMap<>();

        for (SiteEntity s : sites) {
            long siteId = s.getId();

            // 1) найти леммы запроса в рамках сайта
            List<LemmaEntity> foundLemmas = searchStorage.findLemmasBySiteAndText(siteId, queryLemmas);
            if (foundLemmas.isEmpty()) continue;

            // если хотя бы одной леммы нет в БД — на этом сайте совпадений быть не может
            if (foundLemmas.size() != queryLemmas.size()) continue;

            // 2) отфильтровать "слишком частые" + отсортировать по редкости
            long totalPages = searchStorage.countPagesBySite(siteId);
            List<LemmaEntity> selected = lemmaSelection.selectAndSortByRarity(foundLemmas, totalPages);

            // важно: если фильтр выкинул хотя бы одну лемму — этот сайт пропускаем
            if (selected.size() != queryLemmas.size()) continue;

            List<Long> lemmaIds = selected.stream()
                    .map(LemmaEntity::getId)
                    .toList();

            // 3) найти страницы, где есть все леммы
            List<Long> matchedPageIds = pageMatchFinder.findMatchingPageIds(siteId, lemmaIds);
            if (matchedPageIds.isEmpty()) continue;

            // 4) посчитать абсолютную релевантность
            Map<Long, Double> absSite = relevanceCalculator.calculateAbsRelevance(siteId, matchedPageIds, lemmaIds);
            if (absSite.isEmpty()) continue;

            absAll.putAll(absSite);
        }

        if (absAll.isEmpty()) {
            return SearchResponse.success(0, List.of());
        }

        // 5) нормализация в относительную релевантность
        Map<Long, Double> rel = relevanceCalculator.toRelative(absAll);
        if (rel.isEmpty()) {
            return SearchResponse.success(0, List.of());
        }

        // 6) сортировка pageId по релевантности DESC
        List<Long> sortedPageIds = new ArrayList<>(rel.keySet());
        sortedPageIds.sort(Comparator.comparing(rel::get).reversed());

        int totalCount = sortedPageIds.size();

        int from = Math.min(offset, totalCount);
        int to = Math.min(from + limit, totalCount);
        List<Long> pageIdsPage = sortedPageIds.subList(from, to);

        if (pageIdsPage.isEmpty()) {
            return SearchResponse.success(totalCount, List.of());
        }

        // 7) подтянуть страницы и собрать ответ
        List<PageEntity> pagesFromDb = pageRepository.findAllById(pageIdsPage);

        Map<Long, PageEntity> pageMap = pagesFromDb.stream()
                .collect(Collectors.toMap(PageEntity::getId, Function.identity()));

        List<SearchResult> data = new ArrayList<>(pageIdsPage.size());

        for (Long pageId : pageIdsPage) {
            PageEntity page = pageMap.get(pageId);
            if (page == null) continue;

            double relevance = rel.getOrDefault(pageId, 0.0);

            String content = page.getContent();
            String title = snippetBuilder.extractTitle(content);
            String snippet = snippetBuilder.buildSnippet(content, queryLemmas);

            SearchResult result = new SearchResult();
            result.setSite(page.getSiteEntity().getUrl());
            result.setSiteName(page.getSiteEntity().getName());
            result.setUri(page.getPath());
            result.setTitle(title);
            result.setSnippet(snippet);
            result.setRelevance(relevance);

            data.add(result);
        }

        return SearchResponse.success(totalCount, data);
    }
}
