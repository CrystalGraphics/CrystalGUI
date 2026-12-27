package com.crystalgui.render.text;

import com.crystalgraphics.api.font.CgWebFonts;
import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.storage.web.CgWeb;
import com.crystalgraphics.storage.web.CgWebResource;
import com.crystalgui.core.CrystalGuiCore;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The font files {@code url()}s name on the web, one for each address for the whole run: fetched, then checked and
 * rewritten by the OpenType Sanitiser before anything reads them.
 *
 * <ul>
 *   <li>Asking starts the fetch and never waits. {@code landed} runs once for each address, when its font is ready or
 *       has failed, on whatever thread found out.</li>
 * </ul>
 */
final class WebFonts {

    private static final Map<String, Entry> FONTS = new ConcurrentHashMap<>();

    private WebFonts() {
    }

    static final class Entry {

        @Nullable
        private volatile byte[] bytes;
        private volatile boolean done;

        /** Whether it is still on its way. */
        boolean pending() {
            return !done;
        }

        /** The sanitised font; null while pending and where it failed. */
        @Nullable
        byte[] bytes() {
            return bytes;
        }
    }

    /** Whether any font asked for is still on its way. */
    static boolean pending() {
        for (Entry each : FONTS.values()) if (each.pending()) return true;
        return false;
    }

    static Entry of(String url, Runnable landed) {
        Entry known = FONTS.get(url);
        if (known != null) return known;
        Entry entry = new Entry();
        Entry raced = FONTS.putIfAbsent(url, entry);
        if (raced != null) return raced;
        // From a worker, so its news needs no job loop on the asking thread, and sanitising runs there
        CgJob.executor(CgJobLane.BACKGROUND).execute(() -> {
            CgWebResource resource = CgWeb.fetch(url).kind(CgWeb.Kind.FONT).priority(CgWeb.Priority.VISIBLE).start();
            resource.whenReady(file -> CgJob.executor(CgJobLane.BACKGROUND).execute(() -> {
                try {
                    entry.bytes = CgWebFonts.sanitize(file);
                } catch (RuntimeException refused) {
                    CrystalGuiCore.LOGGER.warn("The font at '{}' is not loaded: {}", url, refused.getMessage());
                }
                done(entry, resource, landed);
            })).onFailure(why -> {
                CrystalGuiCore.LOGGER.warn("The font at '{}' is not loaded: {}", url, why);
                done(entry, resource, landed);
            });
        });
        return entry;
    }

    private static void done(Entry entry, CgWebResource resource, Runnable landed) {
        if (entry.done) return;
        entry.done = true;
        resource.release();
        landed.run();
    }
}
