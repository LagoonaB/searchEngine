package searchengine.indexing.single_page;

import lombok.RequiredArgsConstructor;
import org.jsoup.Connection;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import searchengine.config.Site;
import searchengine.config.SitesList;
import searchengine.domain.model.*;
import searchengine.domain.repository.*;
import searchengine.indexing.http.JsoupClient;
import searchengine.lemmatization.core.LemmaCollector;
import searchengine.utils.UrlUtils;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class SinglePageIndexing {

    private final SitesList sitesList;
    private final SiteRepository siteRepository;
    private final PageRepository pageRepository;
    private final LemmaRepository lemmaRepository;
    private final IndexRepository indexRepository;
    private final JsoupClient jsoupClient;
    private final LemmaCollector lemmaCollector;

    @Transactional
    public void indexOnePage(String rawUrl) throws IOException {

        String url = UrlUtils.normalizeAbsoluteUrl(rawUrl);
        if (url == null || url.isBlank()) {
            throw new RuntimeException("Invalid URL");
        }

        String siteRoot = UrlUtils.canonicalSiteRoot(url);
        if (siteRoot == null) {
            throw new RuntimeException("Invalid site root");
        }

        Site cfg = sitesList.findByRoot(siteRoot);
        if (cfg == null) {
            throw new RuntimeException("Page is outside configured sites");
        }

        String initialPath = UrlUtils.extractInternalPath(siteRoot, url);
        if (initialPath == null) {
            throw new RuntimeException("Invalid page path");
        }

        SiteEntity site = siteRepository.findByUrl(siteRoot)
                .orElseGet(() -> {
                    SiteEntity s = new SiteEntity();
                    s.setUrl(siteRoot);
                    s.setName((cfg.getName() == null || cfg.getName().isBlank()) ? siteRoot : cfg.getName());
                    s.setStatus(Status.INDEXING);
                    s.setStatusTime(LocalDateTime.now());
                    return siteRepository.save(s);
                });

        Connection.Response resp = jsoupClient.fetch(url, siteRoot);
        int code = resp.statusCode();

        String finalUrl = resp.url() != null ? resp.url().toString() : url;
        String redirectedPath = UrlUtils.extractInternalPath(siteRoot, finalUrl);
        String finalPath = (redirectedPath != null) ? redirectedPath : initialPath;

        PageEntity page = pageRepository
                .findBySite_IdAndPath(site.getId(), finalPath)
                .orElseGet(() -> {
                    PageEntity p = new PageEntity();
                    p.setSiteEntity(site);
                    p.setPath(finalPath);
                    return p;
                });

        // если страница уже была — чистим старые index + корректируем frequency
        if (page.getId() != null) {
            clearPageIndex(page);
        }

        // правило проекта: >=400 сохраняем, но БЕЗ контента
        String html = resp.body();
        if (html == null) html = "";

        page.setCode(code);
        page.setContent(code >= 400 ? "" : html);

        PageEntity savedPage = pageRepository.save(page);

        // для ошибок — на этом всё
        if (code >= 400) {
            touchSite(site);
            return;
        }

        if (savedPage.getContent().isBlank()) {
            touchSite(site);
            return;
        }

        Map<String, Integer> lemmaCounts = lemmaCollector.collectLemmaCountsFromHtml(savedPage.getContent());
        if (lemmaCounts == null || lemmaCounts.isEmpty()) {
            touchSite(site);
            return;
        }

        persistLemmaAndIndex(site, savedPage, lemmaCounts);
        touchSite(site);
    }

    private void touchSite(SiteEntity site) {
        site.setStatusTime(LocalDateTime.now());
        siteRepository.save(site);
    }

    private void clearPageIndex(PageEntity page) {
        List<IndexEntity> indices = indexRepository.findAllByPageEntity_Id(page.getId());
        if (indices.isEmpty()) return;

        Set<Long> lemmaIds = new HashSet<>();
        for (IndexEntity idx : indices) {
            lemmaIds.add(idx.getLemmaEntity().getId());
        }

        indexRepository.deleteAllByPageEntity_Id(page.getId());

        // у тебя методы принимают Collection<Long> — ок
        lemmaRepository.decrementFrequency(lemmaIds);
        lemmaRepository.deleteZeroFrequencyBySite(page.getSiteEntity().getId());
    }

    private void persistLemmaAndIndex(SiteEntity site, PageEntity page, Map<String, Integer> lemmaCounts) {
        long siteId = site.getId();

        // 1) подготовим леммы (find existing, create missing)
        Map<String, LemmaEntity> existing = new HashMap<>();

        // Для одной страницы можно так: по одной findBy... (просто и безопасно),
        // но чтобы было чище — лучше одним запросом:
        Set<String> lemmaTexts = lemmaCounts.keySet();
        List<LemmaEntity> found = lemmaRepository.findAllBySite_IdAndLemmaIn(siteId, lemmaTexts);
        for (LemmaEntity l : found) {
            existing.put(l.getLemma(), l);
        }

        List<LemmaEntity> toSaveLemmas = new ArrayList<>();
        for (String lemmaText : lemmaTexts) {
            if (lemmaText == null || lemmaText.isBlank()) continue;

            LemmaEntity lemma = existing.get(lemmaText);
            if (lemma == null) {
                lemma = new LemmaEntity();
                lemma.setSiteEntity(site);
                lemma.setLemma(lemmaText);
                lemma.setFrequency(0);
                existing.put(lemmaText, lemma);
            }
            lemma.setFrequency(lemma.getFrequency() + 1);
            toSaveLemmas.add(lemma);
        }

        List<LemmaEntity> savedLemmas = lemmaRepository.saveAll(toSaveLemmas);

        // чтобы быстро получить entity по тексту после saveAll
        Map<String, LemmaEntity> byText = new HashMap<>(savedLemmas.size() * 2);
        for (LemmaEntity l : savedLemmas) {
            byText.put(l.getLemma(), l);
        }

        // 2) создать индекс
        List<IndexEntity> toSaveIndexes = new ArrayList<>(lemmaCounts.size());

        for (var e : lemmaCounts.entrySet()) {
            String lemmaText = e.getKey();
            Integer count = e.getValue();
            if (lemmaText == null || lemmaText.isBlank() || count == null || count <= 0) continue;

            LemmaEntity lemma = byText.get(lemmaText);
            if (lemma == null) continue;

            IndexEntity idx = new IndexEntity();
            idx.setPageEntity(page);
            idx.setLemmaEntity(lemma);
            idx.setRankValue(count.floatValue());
            toSaveIndexes.add(idx);
        }

        if (!toSaveIndexes.isEmpty()) {
            indexRepository.saveAll(toSaveIndexes);
        }
    }
}
