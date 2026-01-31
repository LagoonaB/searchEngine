package searchengine.indexing.prepare;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import searchengine.config.Site;
import searchengine.config.SitesList;
import searchengine.domain.model.SiteEntity;
import searchengine.domain.model.Status;
import searchengine.domain.repository.LemmaRepository;
import searchengine.domain.repository.PageRepository;
import searchengine.domain.repository.IndexRepository;
import searchengine.domain.repository.SiteRepository;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class PrepareService {

    private final SiteRepository siteRepository;
    private final PageRepository pageRepository;
    private final LemmaRepository lemmaRepository;
    private final IndexRepository indexRepository;
    private final SitesList sitesList;

    @Transactional
    public void cleanAndPrepare() {

        for (Site cfg : sitesList.getSites()) {

            String root = cfg.getUrl();

            String name = (cfg.getName() == null || cfg.getName().isBlank())
                    ? root
                    : cfg.getName().trim();

            SiteEntity siteEntity = siteRepository.findByUrl(root)
                    .orElseGet(() -> {
                        SiteEntity s = new SiteEntity();
                        s.setUrl(root);
                        s.setName(name);
                        s.setStatus(Status.INDEXING);
                        s.setStatusTime(LocalDateTime.now());
                        s.setLastError(null);
                        return s;
                    });

            siteEntity.setStatus(Status.INDEXING);
            siteEntity.setStatusTime(LocalDateTime.now());
            siteEntity.setLastError(null);

            siteRepository.save(siteEntity);

            long siteId = siteEntity.getId();

            indexRepository.deleteBySiteId(siteId);
            pageRepository.deleteBySiteId(siteId);
            lemmaRepository.deleteBySiteId(siteId);

        }

    }
}





