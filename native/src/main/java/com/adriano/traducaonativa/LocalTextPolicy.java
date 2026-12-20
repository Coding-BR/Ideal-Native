package com.adriano.traducaonativa;

final class LocalTextPolicy {
    private LocalTextPolicy() {}

    static boolean canTranslate(String text) {
        if (!TranslationPolicy.eligible(text)) return false;
        int han = 0;
        for (int i = 0; i < text.length();) {
            int cp = text.codePointAt(i);
            if (Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN) han++;
            i += Character.charCount(cp);
        }
        return han >= 2;
    }
}
