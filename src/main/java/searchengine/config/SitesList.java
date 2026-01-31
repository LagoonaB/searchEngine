package searchengine.config;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import searchengine.utils.UrlUtils;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "indexing-settings")
@Getter
@Setter
@Slf4j
public class SitesList {

    private List<Site> sites;

    @PostConstruct
    public void normalizeSites() {
        if (sites == null || sites.isEmpty()) {
            return;
        }

        List<Site> normalized = new ArrayList<>();

        for (Site cfg : sites) {

            String canonicalRoot = UrlUtils.canonicalSiteRoot(cfg.getUrl());
            if (canonicalRoot == null) {
                continue;
            }

            cfg.setUrl(canonicalRoot);

            if (cfg.getName() != null) cfg.setName(cfg.getName().trim());

            normalized.add(cfg);
        }


        this.sites = normalized;

        log.info("Итого сайтов для индексации: {}", normalized.size());
    }

    public Site findByRoot(String siteRoot) {
        for (Site cfg : sites) {
            if (cfg.getUrl().equals(siteRoot)) {
                return cfg;
            }
        }
        return null;
    }
}

