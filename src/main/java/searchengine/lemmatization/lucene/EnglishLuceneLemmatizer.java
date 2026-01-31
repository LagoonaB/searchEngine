package searchengine.lemmatization.lucene;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.lucene.morphology.LuceneMorphology;
import org.springframework.stereotype.Component;
import searchengine.lemmatization.port.Lemmatizer;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class EnglishLuceneLemmatizer implements Lemmatizer {

    private final LuceneMorphology englishLuceneMorphology;

    private static final Set<String> STOP_POS_MARKERS =
            Set.of("PREP", "CONJ", "ARTICLE", "PART", "INT");


    @Override
    public String extractLemmaFromToken(String token) {
        if (isStopPartOfSpeech(token)) {
            return "";
        }
        return computeLemma(token);
    }

    private String computeLemma(String token) {
        List<String> forms = englishLuceneMorphology.getNormalForms(token);
        if (forms == null || forms.isEmpty()) {
            return "";
        }
        return forms.getFirst().toLowerCase(Locale.ROOT);
    }

    private boolean isStopPartOfSpeech(String token) {
        List<String> morphInfo = englishLuceneMorphology.getMorphInfo(token);
        if (morphInfo == null || morphInfo.isEmpty()) {
            return false;
        }

        for (String info : morphInfo) {
            String upper = info.toUpperCase(Locale.ROOT);
            for (String marker : STOP_POS_MARKERS) {
                if (upper.contains(marker)) {
                    return true;
                }
            }
        }
        return false;
    }

}
