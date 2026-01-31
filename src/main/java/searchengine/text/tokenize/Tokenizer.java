package searchengine.text.tokenize;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;


@Component
public class Tokenizer {

    private static final Pattern SPLIT = Pattern.compile("[^\\p{L}\\p{N}']+");

    private static final Pattern FORMAT = Pattern.compile("\\p{Cf}+");

    public List<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }

        String normalized = text.toLowerCase(Locale.ROOT)
                .replace('—', '-')
                .replace('–', '-')
                .replace('’', '\'')
                .replace('`', '\'')
                .trim();


        normalized = FORMAT.matcher(normalized).replaceAll(" ");

        normalized = normalized.replace('-', ' ');

        String[] parts = SPLIT.split(normalized);

        List<String> tokens = new ArrayList<>(parts.length);
        for (String part : parts) {
            if (part.isEmpty()) continue;

            String token = trimApostrophes(part);
            if (token.isEmpty()) continue;

            tokens.add(token);
        }

        return tokens;
    }

    private String trimApostrophes(String s) {
        int start = 0;
        int end = s.length();

        while (start < end && s.charAt(start) == '\'') start++;
        while (end > start && s.charAt(end - 1) == '\'') end--;

        return (start == 0 && end == s.length())
                ? s
                : s.substring(start, end);
    }
}