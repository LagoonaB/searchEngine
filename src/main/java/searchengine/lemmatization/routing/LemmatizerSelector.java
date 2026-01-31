package searchengine.lemmatization.routing;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import searchengine.lemmatization.lucene.EnglishLuceneLemmatizer;
import searchengine.lemmatization.lucene.RussianLuceneLemmatizer;
import searchengine.lemmatization.port.Lemmatizer;

@Component
@RequiredArgsConstructor
public class LemmatizerSelector {

    private final RussianLuceneLemmatizer russian;
    private final EnglishLuceneLemmatizer english;


    public Lemmatizer select(String token) {
        if (token == null || token.isBlank()) return null;

        String t = token.replace("'", "");
        if (t.isEmpty()) return null;

        if (isRussianWord(t)) return russian;
        if (isEnglishWord(t)) return english;

        return null;
    }

    public boolean isRussianWord(String token) {
        for (int i = 0; i < token.length(); i++) {
            char ch = token.charAt(i);
            if (!((ch >= 'а' && ch <= 'я') || ch == 'ё')) {
                return false;
            }
        }
        return true;
    }

    public boolean isEnglishWord(String token) {
        for (int i = 0; i < token.length(); i++) {
            char ch = token.charAt(i);
            if (!(ch >= 'a' && ch <= 'z')) {
                return false;
            }
        }
        return true;
    }
}
