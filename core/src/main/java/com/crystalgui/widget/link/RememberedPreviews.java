package com.crystalgui.widget.link;

import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.platform.service.CgGameDirectory;
import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgraphics.storage.config.CgLocalConfigStorage;
import com.crystalgui.core.storage.CrystalGuiStorage;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;

/**
 * What each link's card last showed, so the next card for it shows that at once while its page is asked again: in
 * memory, and in {@code crystalgui/cache/linkcards} across runs.
 */
final class RememberedPreviews {

    private static final int IN_MEMORY = 256;

    private static final Map<String, LinkPreview> RECENT = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, LinkPreview> eldest) {
            return size() > IN_MEMORY;
        }
    };

    /* A site's icon by its home page, for one whose links are not read as pages */
    private static final Map<String, String> ICONS = new ConcurrentHashMap<>();
    private static final Set<String> CHECKED = ConcurrentHashMap.newKeySet();

    private RememberedPreviews() {
    }

    /** From this run, without reading anything. */
    @Nullable
    static synchronized LinkPreview recent(String address) {
        return RECENT.get(address);
    }

    /** From an earlier run; null where there is none. Reads a file: on a worker. */
    @Nullable
    static LinkPreview stored(String address) {
        try {
            String text = storage().read(file(address));
            if (text == null) return null;
            JsonObject in = new JsonParser().parse(text).getAsJsonObject();
            // The name is a hash: make sure this is the address it was written for
            if (!in.get("address").getAsString().equals(address)) return null;
            return new LinkPreview(in.get("title").getAsString(), in.get("site").getAsString(),
                    in.get("author").getAsString(), in.get("description").getAsString(), in.get("picture").getAsString(),
                    in.get("video").getAsBoolean(), in.get("small").getAsBoolean(), in.get("tall").getAsBoolean(),
                    in.get("oembed").getAsString(), in.get("film").getAsString(), in.get("loops").getAsBoolean(),
                    // One kept without these is read again: a null here, caught below
                    in.get("icon").getAsString(), in.get("authorPage").getAsString(),
                    in.get("authorPicture").getAsString());
        } catch (RuntimeException unreadable) {
            return null;
        }
    }

    static void remember(String address, LinkPreview preview) {
        synchronized (RememberedPreviews.class) {
            if (preview.equals(RECENT.put(address, preview))) return;
        }
        CgJob.run(() -> {
            JsonObject out = new JsonObject();
            out.addProperty("address", address);
            out.addProperty("title", preview.title());
            out.addProperty("site", preview.site());
            out.addProperty("author", preview.author());
            out.addProperty("description", preview.description());
            out.addProperty("picture", preview.picture());
            out.addProperty("video", preview.video());
            out.addProperty("small", preview.small());
            out.addProperty("tall", preview.tall());
            out.addProperty("oembed", preview.oembed());
            out.addProperty("film", preview.film());
            out.addProperty("loops", preview.loops());
            out.addProperty("icon", preview.icon());
            out.addProperty("authorPage", preview.authorPage());
            out.addProperty("authorPicture", preview.authorPicture());
            CgConfigStorage storage = storage();
            if (storage.isWritable()) storage.write(file(address), out.toString());
        });
    }

    /** The icon {@code site} named, from this run; null where none was heard. */
    @Nullable
    static String icon(String site) {
        return ICONS.get(site);
    }

    /** As {@link #icon}, from an earlier run too. Reads a file: on a worker. */
    @Nullable
    static String storedIcon(String site) {
        LinkPreview kept = stored(site);
        if (kept == null || kept.icon().isEmpty()) return icon(site);
        ICONS.put(site, kept.icon());
        return kept.icon();
    }

    /** Whether {@code site} has been asked this run: what it named before may have moved since. */
    static boolean iconChecked(String site) {
        return CHECKED.contains(site);
    }

    static void rememberIcon(String site, String icon) {
        CHECKED.add(site);
        if (icon.isEmpty() || icon.equals(ICONS.put(site, icon))) return;
        remember(site, LinkPreview.EMPTY.withIcon(icon));
    }

    private static CgConfigStorage storage() {
        return new CgLocalConfigStorage(CrystalGuiStorage.LAYOUT.cacheIn(CgGameDirectory.game()).resolve("linkcards"));
    }

    private static String file(String address) {
        return UUID.nameUUIDFromBytes(address.getBytes(StandardCharsets.UTF_8)) + ".json";
    }
}
