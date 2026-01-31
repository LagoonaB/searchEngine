package searchengine.search.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import searchengine.domain.model.LemmaEntity;
import searchengine.domain.repository.LemmaRepository;
import searchengine.domain.repository.PageRepository;

import java.util.List;
import java.util.Set;


@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SearchStorage {

    private final PageRepository pageRepository;
    private final LemmaRepository lemmaRepository;

    public long countPagesBySite(long siteId) {
        return pageRepository.countBySite_Id(siteId);
    }


    public List<LemmaEntity> findLemmasBySiteAndText(long siteId, Set<String> lemmaTexts) {
        if(lemmaTexts.isEmpty()) return List.of();
        return lemmaRepository.findAllBySite_IdAndLemmaIn(siteId, lemmaTexts);
    }

}
