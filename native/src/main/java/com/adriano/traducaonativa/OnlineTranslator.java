package com.adriano.traducaonativa;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;

/**
 * Adapted from PlayTranslate's LingvaTranslator.kt, GPL-3.0.
 * Called only on a worker and only after explicit network consent.
 */
final class OnlineTranslator {
    static String translate(String text, String source, String target) throws Exception {
        if (!TranslationPolicy.eligible(text) || !TranslationPolicy.language(source, true)
                || !TranslationPolicy.language(target, false)) return null;
        String encoded = URLEncoder.encode(text, "UTF-8");
        URL url = new URL("https://translate.googleapis.com/translate_a/single"
                + "?client=gtx&sl=" + source + "&tl=" + target + "&dt=t&q=" + encoded);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(8000);
        connection.setInstanceFollowRedirects(false);
        try {
            if (connection.getResponseCode() != 200) return null;
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (InputStream input = connection.getInputStream()) {
                byte[] buffer = new byte[4096];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    if (bytes.size() + count > 65536) return null;
                    bytes.write(buffer, 0, count);
                }
            }
            JSONArray chunks = new JSONArray(bytes.toString(StandardCharsets.UTF_8.name())).getJSONArray(0);
            StringBuilder result = new StringBuilder();
            for (int i = 0; i < chunks.length(); i++) {
                JSONArray chunk = chunks.optJSONArray(i);
                if (chunk != null) result.append(chunk.optString(0, ""));
            }
            String translated = result.toString().trim();
            return translated.isEmpty() || translated.length() > 1000 ? null : translated;
        } finally {
            connection.disconnect();
        }
    }
}
