package searchengine.search.lemma;

import org.springframework.stereotype.Component;
import searchengine.domain.model.LemmaEntity;

import java.util.Comparator;
import java.util.List;

@Component
public class LemmaSelection {

    // Доля страниц, на которых лемма встречается.
    // 0.9 = отсекаем леммы, которые есть на 90%+ страниц.
    private static final float FREQUENCY_RATIO_THRESHOLD = 0.9f;

    /**
     * 1) отфильтровать слишком частые леммы
     * 2) отсортировать по редкости (frequency ASC)
     */
    public List<LemmaEntity> selectAndSortByRarity(List<LemmaEntity> lemmas, long totalPagesCount) {
        if (lemmas == null || lemmas.isEmpty() || totalPagesCount <= 0) return List.of();

        return lemmas.stream()
                .filter(l -> isRelevant(l, totalPagesCount))
                .sorted(Comparator.comparing(LemmaEntity::getFrequency))
                .toList();
    }

    private boolean isRelevant(LemmaEntity lemma, long totalPagesCount) {
        if (lemma == null) return false;

        float ratio = lemma.getFrequency() / (float) totalPagesCount;
        return ratio < FREQUENCY_RATIO_THRESHOLD;
    }
}
