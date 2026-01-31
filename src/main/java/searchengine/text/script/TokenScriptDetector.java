    package searchengine.text.script;

    import org.springframework.stereotype.Component;

    @Component
    public class TokenScriptDetector {

        public Script detect(String token) {
            if (token == null || token.isBlank()) {
                return Script.OTHER;
            }

            boolean hasLatin = false;
            boolean hasCyrillic = false;
            boolean hasAnyLetter = false;

            for (int i = 0; i < token.length(); i++) {
                char ch = token.charAt(i);

                if (!Character.isLetter(ch)) {
                    continue;
                }

                hasAnyLetter = true;

                if (isLatin(ch)) {
                    hasLatin = true;
                } else if (isCyrillic(ch)) {
                    hasCyrillic = true;
                }

                if (hasLatin && hasCyrillic) {
                    return Script.MIXED;
                }
            }

            if (!hasAnyLetter) return Script.OTHER;
            if (hasLatin) return Script.LATIN;
            if (hasCyrillic) return Script.CYRILLIC;

            return Script.OTHER;
        }

        private boolean isLatin(char ch) {
            Character.UnicodeBlock block = Character.UnicodeBlock.of(ch);
            return block == Character.UnicodeBlock.BASIC_LATIN ||
                    block == Character.UnicodeBlock.LATIN_1_SUPPLEMENT;
        }

        private boolean isCyrillic(char ch) {
            Character.UnicodeBlock block = Character.UnicodeBlock.of(ch);
            return block == Character.UnicodeBlock.CYRILLIC ||
                    block == Character.UnicodeBlock.CYRILLIC_SUPPLEMENTARY;
        }
    }
