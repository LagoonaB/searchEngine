package searchengine.search.scope;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import searchengine.domain.model.SiteEntity;
import searchengine.domain.model.Status;
import searchengine.domain.repository.SiteRepository;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class SearchScopeResolver {
    private final SiteRepository siteRepository;

    public List<SiteEntity> resolve(String siteRoot) {
        if(siteRoot == null) return resolveAllIndexed();

        return resolveSingleSite(siteRoot).stream().toList();
    }

    Optional<SiteEntity> resolveSingleSite(String siteRoot) {
        return siteRepository.findByUrlAndStatus(siteRoot, Status.INDEXED);
    }



    List<SiteEntity> resolveAllIndexed() {
        return siteRepository.findAllByStatus(Status.INDEXED);
    }
}
