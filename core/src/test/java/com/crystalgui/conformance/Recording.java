package com.crystalgui.conformance;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.function.BiConsumer;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Public test pages as {@code tools/conformance/record.py} heard them played in Chrome: each page's CSS and elements, and
 * its cases in order, with Chrome's own answer to each.
 *
 * <pre>{@code
 * Recording.open("reading").forEach((page, test) -> {
 *     if (test.kind().equals("valid")) ... test.property(), test.value(), test.chrome() ...
 * });
 * }</pre>
 *
 * <p>With {@code -Dcrystalgui.conformance.part=2/3} only the second of every three pages is played, so three processes
 * share a suite; {@link Score} joins what they write.
 */
final class Recording {

    /** {@code k/n}, or null for every page. */
    static final String PART = System.getProperty("crystalgui.conformance.part");

    /** One page. {@code css} and {@code body} are "" where it has none. */
    record Page(String path, String css, String body) {
    }

    /** One call to a helper of the tests. {@code all} has everything heard, for what has no method here. */
    record Case(JsonObject all) {

        String kind() {
            return text("kind");
        }

        /** As CSS spells it: some pages write {@code backgroundColor}. */
        String property() {
            String name = text("property");
            return name.startsWith("--") ? name : name.replaceAll("([A-Z])", "-$1").toLowerCase(Locale.ROOT);
        }

        String value() {
            return text("value");
        }

        /** Whether Chrome passes it. */
        boolean chrome() {
            return all.has("chrome") && all.get("chrome").getAsBoolean();
        }

        /** What was heard under {@code name}, or null. */
        String text(String name) {
            JsonElement found = all.get(name);
            return found == null || found.isJsonNull() || !found.isJsonPrimitive() ? null : found.getAsString();
        }
    }

    private final JsonObject pages;

    private Recording(JsonObject pages) {
        this.pages = pages;
    }

    /** One recording: the one just made on this computer, in {@code -Dcrystalgui.conformance.recorded}, or else ours. */
    static InputStream stream(String file) throws IOException {
        String recorded = System.getProperty("crystalgui.conformance.recorded");
        if (recorded != null && Files.isRegularFile(Path.of(recorded, file))) return Files.newInputStream(Path.of(recorded, file));
        return Recording.class.getResourceAsStream("/conformance/" + file);
    }

    static Recording open(String suite) throws IOException {
        try (InputStream in = stream(suite + ".json")) {
            if (in == null) throw new IOException("no recording of " + suite + ": python tools/conformance/record.py " + suite);
            return new Recording(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
                    .getAsJsonObject("pages"));
        }
    }

    /** The pages' paths, in the order played. */
    Set<String> paths() {
        return pages.keySet();
    }

    void forEach(BiConsumer<Page, Case> play) {
        String[] part = PART == null ? new String[] {"1", "1"} : PART.split("/");
        int mine = Integer.parseInt(part[0]) - 1, parts = Integer.parseInt(part[1]), index = 0;
        for (var each : pages.entrySet()) {
            if (index++ % parts != mine) continue;
            JsonObject page = each.getValue().getAsJsonObject();
            Page at = new Page(each.getKey(), text(page, "css"), text(page, "body"));
            for (JsonElement test : page.getAsJsonArray("cases")) play.accept(at, new Case(test.getAsJsonObject()));
        }
    }

    private static String text(JsonObject from, String name) {
        return from.has(name) ? from.get(name).getAsString() : "";
    }
}
