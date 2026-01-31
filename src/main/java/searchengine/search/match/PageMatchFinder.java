package searchengine.search.match;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import searchengine.domain.repository.IndexRepository;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PageMatchFinder {

    private final IndexRepository indexRepository;

    public List<Long> findMatchingPageIds(long siteId, List<Long> lemmaIds) {
        if (lemmaIds == null || lemmaIds.isEmpty()) return List.of();


        if (lemmaIds.size() == 1) {
            return indexRepository.findPageIdsBySiteAndLemma(siteId, lemmaIds.getFirst());
        }

        List<Long> candidates = indexRepository.findPageIdsBySiteAndLemma(siteId, lemmaIds.getFirst());

        for (int i = 1; i < lemmaIds.size() && !candidates.isEmpty(); i++) {
            candidates = indexRepository.findPageIdsBySiteAndLemmaWithinPages(
                    siteId, lemmaIds.get(i), candidates
            );
        }

        return candidates;
    }

}
