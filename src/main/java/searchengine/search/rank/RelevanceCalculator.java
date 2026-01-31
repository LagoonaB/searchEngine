package searchengine.search.rank;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import searchengine.domain.repository.IndexRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class RelevanceCalculator {

    private final IndexRepository indexRepository;

    public Map<Long, Double> calculateAbsRelevance(long siteId, List<Long> pageIds, List<Long> lemmaIds) {
        if (pageIds == null || pageIds.isEmpty() || lemmaIds == null || lemmaIds.isEmpty()) {
            return Map.of();
        }

        List<PageRelevanceRow> rows = indexRepository.calculateAbsRelevance(siteId, pageIds, lemmaIds);
        if (rows.isEmpty()) return Map.of();

        Map<Long, Double> abs = new HashMap<>(rows.size() * 2);
        for (PageRelevanceRow row : rows) {
            abs.put(row.getPageId(), row.getAbsRelevance());
        }
        return abs;
    }


    public Map<Long, Double> toRelative(Map<Long, Double> abs) {
        if (abs == null || abs.isEmpty()) return Map.of();

        double max = 0.0;

        for (double absRel : abs.values()) {
            if (absRel > max) max = absRel;
        }

        if (max == 0.0) return Map.of();

        Map<Long, Double> relative = new HashMap<>(abs.size() * 2);

        for (var e : abs.entrySet()) {
            relative.put(e.getKey(), e.getValue() / max);
        }
        return relative;
    }
}
