package searchengine.text.classify;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import searchengine.text.script.Script;
import searchengine.text.script.TokenScriptDetector;

@Component
@RequiredArgsConstructor
public class TokenClassifier {

    private static final int MIN_LEN = 2;
    private static final int MAX_LEN = 64;

    private final TokenScriptDetector scriptDetector;


    public TokenKind classify(String token) {

        if (token == null || token.isBlank()) {
            return TokenKind.NOISE;
        }

        if (!isLengthOk(token)) {
            return TokenKind.NOISE;
        }

        return classify(token, scriptDetector.detect(token));
    }

    public TokenKind classify(String token, Script script) {

        if (script == null || script == Script.OTHER || script == Script.MIXED) {
            return TokenKind.NOISE;
        }

        if (hasDigit(token)) {
            return TokenKind.NOISE;
        }

        return TokenKind.WORD;
    }

    private static boolean isLengthOk(String token) {
        int len = token.length();
        return len >= MIN_LEN && len <= MAX_LEN;
    }

    private static boolean hasDigit(String token) {
        for (int i = 0; i < token.length(); i++) {
            if (Character.isDigit(token.charAt(i))) {
                return true;
            }
        }
        return false;
    }
}
