package searchengine.lemmatization.core;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import searchengine.lemmatization.port.Lemmatizer;
import searchengine.lemmatization.routing.LemmatizerSelector;
import searchengine.lemmatization.clean.HtmlCleaner;
import searchengine.lemmatization.splitter.WordSplitter;

import java.util.*;

@Component
@RequiredArgsConstructor
public class LemmaCollector {

    private final HtmlCleaner htmlCleaner;
    private final WordSplitter wordSplitter;
    private final LemmatizerSelector lemmatizerSelector;

    private static final int MIN_LEMMA_LENGTH = 2;


    public Map<String, Integer> collectLemmaCountsFromHtml(String html) {
        String text = htmlCleaner.cleanText(html);
        if (text.isBlank()) return Map.of();

        List<String> tokens = wordSplitter.getSplitWords(text);

        Map<String, Integer> freq = new HashMap<>();
        for (String token : tokens) {

            if (token.length() < MIN_LEMMA_LENGTH) continue;

            Lemmatizer lemmatizer = lemmatizerSelector.select(token);
            if (lemmatizer == null) continue;

            String lemma = lemmatizer.extractLemmaFromToken(token);
            if (lemma == null || lemma.isBlank()) continue;
            if (lemma.length() < MIN_LEMMA_LENGTH) continue;

            freq.merge(lemma, 1, Integer::sum);
        }

        return freq;
    }



    public Set<String> collectLemmasFromQuery(String query) {
        if (query == null || query.isBlank()) {
            return Set.of();
        }

        String text = htmlCleaner.cleanText(query);
        List<String> tokens = wordSplitter.getSplitWords(text);

        Set<String> lemmas = new HashSet<>();

        for (String token : tokens) {

            if (token.length() < MIN_LEMMA_LENGTH) continue;

            Lemmatizer lemmatizer = lemmatizerSelector.select(token);
            if (lemmatizer == null) continue;

            String lemma = lemmatizer.extractLemmaFromToken(token);
            if (lemma == null || lemma.isBlank()) continue;
            if (lemma.length() < MIN_LEMMA_LENGTH) continue;

            lemmas.add(lemma);
        }

        return lemmas;
    }



}
