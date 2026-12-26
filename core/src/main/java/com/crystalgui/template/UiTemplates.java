package com.crystalgui.template;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.crystalgraphics.serialization.CgCodecException;
import com.crystalgraphics.storage.web.CgWeb;
import com.crystalgraphics.storage.web.CgWebUrl;
import com.crystalgraphics.serialization.format.CgJsonOps;
import com.crystalgraphics.util.io.CgIO;

import com.crystalgui.core.async.Broadcast;
import com.crystalgui.style.sheet.SheetUrls;

import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.NodeContract;
import com.crystalgui.ui.dom.UIElementRegistry;

/**
 * Where {@code .cgui} documents are loaded from, and cached.
 *
 * <pre>{@code
 * UiTemplate status = UiTemplates.load("mymod:ui/status");     // assets/mymod/ui/status.cgui
 * UIElement tree = status.inflate();
 * }</pre>
 *
 * <p>An id is {@code namespace:path}, read through {@code CgIO} as
 * {@code /assets/<namespace>/<path>.cgui} — so an override directory, a resource pack and the classpath
 * are all tried, in that order. Parsed once and cached; {@link #reloadAll} drops the cache, which is
 * what a resource reload and F3+T call.</p>
 *
 * <p>A server's document (a mounted namespace's) has the web addresses in its inline styles marked as the server's,
 * as its sheets do, and its relative {@code url()}s resolved against it.</p>
 *
 * <p><b>{@link #parse} is the headless half</b> and does no I/O: a dedicated server inflating a template
 * into a panel, and the workbench editing a workspace file, both already have the bytes.</p>
 */
public final class UiTemplates {

    private UiTemplates() {
    }

    /** Path to parsed template. <b>Threads:</b> any; a template is immutable and each inflation builds its own tree. */
    private static final Map<String, UiTemplate> CACHE = new ConcurrentHashMap<>();

    /**
     * Fires after any document is forgotten, so what was built from one can rebuild itself.
     *
     * <p>Every connected {@code TemplateInstance} listens, which is what makes editing a template under
     * a running client show up without reopening the screen. A host drives it: F3+T on 1.7.10, the
     * resource-reload event on 1.20, a workspace change in the builder — all of them call
     * {@link #reloadAll}. Carries the reload's number.</p>
     */
    public static final Broadcast<Long> onDidReload = Broadcast.create("templates");

    private static final AtomicLong RELOADS = new AtomicLong();

    /**
     * The document under {@code assetId}, parsed once.
     *
     * @param assetId {@code namespace:path}, without the {@code .cgui} extension
     * @throws UiTemplateException if there is no such document, or it will not load
     */
    public static UiTemplate load(String assetId) {
        UiTemplate cached = CACHE.get(assetId);
        if (cached != null) return cached;
        UiTemplate parsed = parse(read(assetId), assetId);
        // putIfAbsent, not put: two threads racing on one id must agree on the instance, since a
        // registered kind's factory closes over whichever they got.
        UiTemplate raced = CACHE.putIfAbsent(assetId, parsed);
        return raced != null ? raced : parsed;
    }

    /** The one already loaded under {@code assetId}, or null — no I/O. */
    @Nullable
    public static UiTemplate loaded(String assetId) {
        return CACHE.get(assetId);
    }

    /**
     * Parses {@code json} as a document.
     *
     * @param origin what to name in a refusal — an asset id, or a workspace path
     */
    public static UiTemplate parse(String json, String origin) {
        JsonObject header;
        try {
            JsonElement parsed = CgJsonOps.fromText(json);
            if (!parsed.isJsonObject()) {
                throw new UiTemplateException(origin, null, "a document is a JSON object");
            }
            header = parsed.getAsJsonObject();
        } catch (CgCodecException malformed) {
            throw new UiTemplateException(origin, null, "this is not JSON", malformed);
        }
        return parse(header, origin);
    }

    /** As {@link #parse(String, String)}, for a caller that already has the tree. */
    public static UiTemplate parse(JsonObject document, String origin) {
        int format = intOr(document, "cgui", 0);
        if (format <= 0) {
            throw new UiTemplateException(origin, null,
                    "a document declares its format with \"cgui\": " + UiTemplate.FORMAT);
        }
        if (format > UiTemplate.FORMAT) {
            // REFUSED, never read on a best effort. A newer document may place kinds and keys this
            // reader would drop, and a tree silently missing half of itself is worse than not opening.
            throw new UiTemplateException(origin, null, "this document is format " + format
                    + " and this build reads " + UiTemplate.FORMAT + " -- update the mod");
        }
        if (format < 2) document = atScaleOne(document);

        JsonElement root = document.get("root");
        if (root == null || !root.isJsonObject()) {
            throw new UiTemplateException(origin, null, "a document has exactly one \"root\" node");
        }

        Name kindName = null;
        JsonElement declaredKind = document.get("kind-name");
        if (declaredKind != null && declaredKind.isJsonPrimitive()) {
            try {
                kindName = Name.parse(declaredKind.getAsString());
            } catch (RuntimeException bad) {
                throw new UiTemplateException(origin, null,
                        "\"kind-name\" is not a name: " + declaredKind.getAsString(), bad);
            }
        }

        if (SheetUrls.isServers(origin)) asServers(root, origin);

        List<String> sheets = strings(document, "stylesheets");
        if (SheetUrls.isServers(origin)) sheets = sheets.stream().map(CgWeb::ofServer).toList();

        UiTemplate template = new UiTemplate(origin, UiTemplate.FORMAT, sheets,
                stringOr(document, "model"), stringOr(document, "package"), kindName,
                TemplateParams.declare(document, origin), objectOr(document, "preview"),
                root.getAsJsonObject());
        template.validate();
        return template;
    }

    /**
     * Forgets every parsed document, so the next load reads the file again.
     *
     * <p>What a resource reload calls. Trees already inflated are unaffected — they are ordinary
     * elements and nothing here holds one.</p>
     */
    public static void reloadAll() {
        CACHE.clear();
        onDidReload.post(RELOADS.incrementAndGet());
    }

    /** Drops one document. */
    public static void reload(String assetId) {
        CACHE.remove(assetId);
        onDidReload.post(RELOADS.incrementAndGet());
    }

    /** Puts an already-parsed document in the cache under {@code assetId} — the builder's live copy. */
    public static void install(String assetId, UiTemplate template) {
        CACHE.put(assetId, template);
    }

    /**
     * Registers a document that declares {@code kind-name} as an element kind, so other documents place
     * it by tag and a sheet styles it — Unity's Project tab, and it needs no Java.
     *
     * <pre>{@code
     * UiTemplates.register(UiTemplates.load("mymod:ui/parts/plate"));   // "kind-name": "mymod:plate"
     * }</pre>
     *
     * @return whether it registered; a document with no {@code kind-name} declares no kind
     */
    public static boolean register(UiTemplate template) {
        Name kind = template.kindName();
        if (kind == null) return false;
        UIElementRegistry.register(kind, () -> new TemplateInstance(template.origin()),
                NodeContract.INERT);
        return true;
    }

    /**
     * Adds {@code sheets} to {@code window}, in order, skipping any already there.
     *
     * <p>Client side only — resolving a sheet id reads a file, which a dedicated server cannot do. For a
     * caller holding sheet ids rather than a whole template; {@link UiTemplate#installSheets} is the
     * same call for one.</p>
     */
    public static void installSheets(UIDocument window, List<String> sheets) {
        if (window == null) return;
        for (String id : sheets) TemplateSheets.install(window, id, null);
    }

    // Every string of every inline style, and an image's src, so a server's address is fetched through it and never names
    // a file here
    private static void asServers(JsonElement node, String origin) {
        if (node.isJsonArray()) {
            for (JsonElement each : node.getAsJsonArray()) asServers(each, origin);
        } else if (node.isJsonObject()) {
            serversPicture(node.getAsJsonObject(), origin);
            for (Map.Entry<String, JsonElement> entry : node.getAsJsonObject().entrySet()) {
                JsonElement value = entry.getValue();
                if (entry.getKey().equals("style") && value.isJsonObject()) servers(value, origin);
                else asServers(value, origin);
            }
        }
    }

    // An image node's src is a file it names. A "$name" is a parameter, filled in later
    private static void serversPicture(JsonObject node, String origin) {
        JsonElement kind = node.get("kind"), state = node.get("state");
        if (kind == null || state == null || !kind.isJsonPrimitive() || !state.isJsonObject()) return;
        String name = kind.getAsString();
        if (!name.equals("image") && !name.equals("crystalgui:image")) return;
        JsonElement src = state.getAsJsonObject().get("src");
        if (src == null || !src.isJsonPrimitive() || src.getAsString().startsWith("$")) return;
        state.getAsJsonObject().addProperty("src", SheetUrls.resolvePath(src.getAsString(), origin));
    }

    private static void servers(JsonElement style, String origin) {
        for (Map.Entry<String, JsonElement> entry : style.getAsJsonObject().entrySet()) {
            entry.setValue(server(entry.getValue(), origin));
        }
    }

    private static JsonElement server(JsonElement value, String origin) {
        if (value.isJsonObject()) servers(value, origin);
        if (value.isJsonArray()) {
            JsonArray marked = new JsonArray();
            for (JsonElement each : value.getAsJsonArray()) marked.add(server(each, origin));
            return marked;
        }
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) return value;
        String text = value.getAsString();
        // A data: picture too, so it is held to a server's limits; only a picture's, since a label may start "data:"
        boolean marked = CgWebUrl.is(text) || text.regionMatches(true, 0, "data:image/", 0, 11);
        return new JsonPrimitive(marked ? CgWeb.ofServer(text) : SheetUrls.resolve(text, origin));
    }

    // ── Reading ─────────────────────────────────────────────────────────────

    /** {@code mymod:ui/status} to {@code /assets/mymod/ui/status.cgui}. */
    public static String pathOf(String assetId) {
        int colon = assetId.indexOf(':');
        if (colon <= 0 || colon == assetId.length() - 1) {
            throw new UiTemplateException(assetId, null,
                    "a document id is namespace:path, as in mymod:ui/status");
        }
        return "/assets/" + assetId.substring(0, colon) + "/" + assetId.substring(colon + 1) + ".cgui";
    }

    private static String read(String assetId) {
        String path = pathOf(assetId);
        // CgIO, like every other asset this project reads: it answers an override directory first, then
        // the resource manager, then the classpath -- so a resource pack can ship a document and a dev
        // run can point at a source tree, neither of which a raw classloader read would see.
        String source = CgIO.loadSource(path);
        if (source == null) throw new UiTemplateException(assetId, null, "no such document at " + path);
        return source;
    }

    // ── Migration ───────────────────────────────────────────────────────────

    private static final Pattern PX = Pattern.compile("(?<![\\w.#-])(-?)(\\d+(?:\\.\\d+)?|\\.\\d+)px\\b");

    /**
     * A format 1 document as format 2: written for a scale of 2, so every px length in a style and every preview
     * size doubles. A copy; the caller's tree is untouched.
     */
    static JsonObject atScaleOne(JsonObject document) {
        // Through text: JsonObject.deepCopy is newer than the Gson a Java 8 host ships.
        JsonObject out = CgJsonOps.fromText(document.toString()).getAsJsonObject();
        out.addProperty("cgui", UiTemplate.FORMAT);
        doubleStyles(out);
        JsonElement preview = out.get("preview");
        JsonElement sizes = preview != null && preview.isJsonObject() ? preview.getAsJsonObject().get("sizes") : null;
        if (sizes != null && sizes.isJsonArray()) {
            // Rebuilt rather than set in place: JsonArray.set is newer than the Gson a Java 8 host ships.
            JsonArray doubled = new JsonArray();
            for (JsonElement each : sizes.getAsJsonArray()) {
                if (!each.isJsonArray()) {
                    doubled.add(each);
                    continue;
                }
                JsonArray pair = new JsonArray();
                for (JsonElement n : each.getAsJsonArray()) {
                    pair.add(n.isJsonPrimitive() && n.getAsJsonPrimitive().isNumber() ? new JsonPrimitive(n.getAsFloat() * 2f) : n);
                }
                doubled.add(pair);
            }
            preview.getAsJsonObject().add("sizes", doubled);
        }
        return out;
    }

    private static void doubleStyles(JsonElement node) {
        if (node.isJsonArray()) {
            for (JsonElement each : node.getAsJsonArray()) doubleStyles(each);
        } else if (node.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : node.getAsJsonObject().entrySet()) {
                JsonElement value = entry.getValue();
                if (entry.getKey().equals("style") && value.isJsonObject()) {
                    for (Map.Entry<String, JsonElement> declaration : value.getAsJsonObject().entrySet()) {
                        JsonElement text = declaration.getValue();
                        if (text.isJsonPrimitive() && text.getAsJsonPrimitive().isString()) {
                            declaration.setValue(new JsonPrimitive(doublePx(text.getAsString())));
                        }
                    }
                } else {
                    doubleStyles(value);
                }
            }
        }
    }

    static String doublePx(String css) {
        Matcher m = PX.matcher(css);
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            float doubled = Float.parseFloat(m.group(2)) * 2f;
            String number = doubled == (int) doubled ? Integer.toString((int) doubled) : Float.toString(doubled);
            m.appendReplacement(out, m.group(1) + number + "px");
        }
        m.appendTail(out);
        return out.toString();
    }

    // ── Header helpers ──────────────────────────────────────────────────────

    private static int intOr(JsonObject document, String key, int fallback) {
        JsonElement value = document.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsInt() : fallback;
    }

    @Nullable
    private static String stringOr(JsonObject document, String key) {
        JsonElement value = document.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : null;
    }

    @Nullable
    private static JsonObject objectOr(JsonObject document, String key) {
        JsonElement value = document.get(key);
        return value != null && value.isJsonObject() ? value.getAsJsonObject() : null;
    }

    private static List<String> strings(JsonObject document, String key) {
        JsonElement value = document.get(key);
        if (value == null || !value.isJsonArray()) return List.of();
        JsonArray array = value.getAsJsonArray();
        List<String> out = new ArrayList<>(array.size());
        for (JsonElement each : array) if (each.isJsonPrimitive()) out.add(each.getAsString());
        return out;
    }
}
