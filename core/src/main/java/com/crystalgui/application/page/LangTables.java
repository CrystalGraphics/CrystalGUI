package com.crystalgui.application.page;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.crystalgraphics.platform.service.CgI18n;
import com.crystalgraphics.util.io.CgIO;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * A namespace's own language table, read from its {@code lang/} files: what a page answers a key with where the host's
 * translation has none, as for a server's files mounted after the game loaded its languages.
 *
 * <pre>{@code
 * String text = LangTables.of("mybank").getOrDefault("mybank.title", "mybank.title");
 * LangTables.forget("mybank");     // its files changed
 * }</pre>
 *
 * <p>The player's language over {@code en_us}; read once per namespace until forgotten.</p>
 */
final class LangTables {

    private static final Map<String, Map<String, String>> TABLES = new ConcurrentHashMap<>();

    private LangTables() {
    }

    static Map<String, String> of(String namespace) {
        return TABLES.computeIfAbsent(namespace, LangTables::read);
    }

    static void forget(String namespace) {
        TABLES.remove(namespace);
    }

    private static Map<String, String> read(String namespace) {
        Map<String, String> out = new HashMap<>();
        load(namespace, "en_us", out);
        String language = CgI18n.language();
        if (language != null && !language.equals("en_us")) load(namespace, language, out);
        return out;
    }

    private static void load(String namespace, String language, Map<String, String> into) {
        try (InputStream in = CgIO.openStream(namespace + ":lang/" + language + ".json")) {
            if (in == null) return;
            JsonObject table = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : table.entrySet()) {
                if (e.getValue().isJsonPrimitive()) into.put(e.getKey(), e.getValue().getAsString());
            }
        } catch (IOException | RuntimeException unreadable) {
            // no table, or a broken one: keys show as themselves
        }
    }
}
