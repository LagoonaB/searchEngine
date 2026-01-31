package searchengine.text.pipeline;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import searchengine.text.classify.TokenClassifier;
import searchengine.text.classify.TokenKind;
import searchengine.text.clean.HtmlCleaner;
import searchengine.text.tokenize.Tokenizer;

import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
@Component
public class TokenPipeline {

    private final HtmlCleaner htmlCleaner;
    private final Tokenizer tokenizer;
    private final TokenClassifier tokenClassifier;

   public List<String> extractWordTokensFromHtml(String html) {
        if (html == null || html.isBlank()) {
            return List.of();
        }

        String cleaned = htmlCleaner.cleanText(html);
        List<String> rawTokens = tokenizer.tokenize(cleaned);

        return filterWordTokens(rawTokens);
    }


    public List<String> extractWordTokensFromQuery(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }

        List<String> rawTokens = tokenizer.tokenize(query);
        return filterWordTokens(rawTokens);
    }


    private List<String> filterWordTokens(List<String> rawTokens) {
        if (rawTokens == null || rawTokens.isEmpty()) {
            return List.of();
        }

        List<String> result = new ArrayList<>(rawTokens.size());

        for (String token : rawTokens) {
            if (token == null || token.isBlank()) {
                continue;
            }
            if (tokenClassifier.classify(token) == TokenKind.WORD) {
                result.add(token);
            }
        }

        return result;
    }
}