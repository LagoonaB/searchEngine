package searchengine.search.snippet;

import lombok.RequiredArgsConstructor;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Component;
import searchengine.lemmatization.core.LemmaCollector;

import java.util.Set;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class SnippetBuilder {

    private final LemmaCollector lemmaExtractor;

    private static final int SNIPPET_LENGTH = 250;
    private static final Pattern SENTENCE_SPLIT = Pattern.compile("(?<=[.!?])\\s+");

    public String extractTitle(String html) {
        if (html == null || html.isBlank()) return "";

        try {
            Document document = Jsoup.parse(html);
            return document.title();
        } catch (Exception e) {
            return "";
        }
    }

    public String buildSnippet(String html, Set<String> queryLemmas) {
        if (html == null || html.isBlank() || queryLemmas == null || queryLemmas.isEmpty()) {
            return "";
        }

        String text = Jsoup.clean(html, Safelist.none());
        String[] sentences = SENTENCE_SPLIT.split(text);

        String bestSentence = findBestSentence(sentences, queryLemmas);
        if (bestSentence.isBlank()) return "";

        String trimmed = trim(bestSentence);
        return highlight(trimmed, queryLemmas);
    }

    private String findBestSentence(String[] sentences, Set<String> queryLemmas) {
        String best = "";
        int bestScore = 0;

        for (String sentence : sentences) {
            if (sentence.isBlank()) continue;

            Set<String> sentenceLemmas = lemmaExtractor.collectLemmasFromQuery(sentence);

            int score = 0;
            for (String lemma : queryLemmas) {
                if (sentenceLemmas.contains(lemma)) score++;
            }

            if (score > bestScore) {
                bestScore = score;
                best = sentence;
            }
        }

        return best.isBlank() && sentences.length > 0 ? sentences[0] : best;
    }

    private String trim(String text) {
        return text.length() > SNIPPET_LENGTH
                ? text.substring(0, SNIPPET_LENGTH) + "..."
                : text;
    }

    private String highlight(String text, Set<String> queryLemmas) {
        StringBuilder result = new StringBuilder();

        for (String token : text.split("\\s+")) {
            String clean = token.replaceAll("[^а-яА-Яa-zA-Z]", "");

            if (clean.isBlank()) {
                result.append(token).append(" ");
                continue;
            }

            Set<String> lemmas = lemmaExtractor.collectLemmasFromQuery(clean);

            boolean matched = false;
            for (String lemma : lemmas) {
                if (queryLemmas.contains(lemma)) {
                    matched = true;
                    break;
                }
            }

            if (matched) {
                result.append("<b>").append(token).append("</b>");
            } else {
                result.append(token);
            }
            result.append(" ");
        }

        return result.toString().trim();
    }
}
