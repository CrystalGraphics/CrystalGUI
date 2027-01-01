package com.crystalgui.widget.media;

import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.core.CrystalGuiCore;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The volume, mute, stream quality and way of telling the time somebody last chose, every player's, kept in the client's config as {@code media-player.json}.
 * Read at the first ask that has somewhere to read from; written once a change has stood a moment, so a dragged slider
 * writes once.
 */
final class MediaChoice {

    private static final String FILE = "media-player.json";
    private static final long SETTLE_NANOS = 500_000_000L;

    private static float volume = 1f;
    private static float before = 0.5f;
    private static boolean muted;
    private static boolean remaining;
    private static int quality;
    private static boolean loaded;
    private static final int MOST_POSITIONS = 100;
    /* Where each file was left, the one longest untouched first */
    private static final Map<String, Double> POSITIONS = new LinkedHashMap<>();
    private static double subtitleDelay;
    private static String subtitleSize = "", subtitleColour = "", subtitleBackground = "";
    /* Counts changes of how subtitles look, for every player to follow */
    private static int subtitleLook;
    /** When it last changed and is not yet written; 0 for nothing to write. */
    private static long changed;

    private MediaChoice() {
    }

    static synchronized float volume() {
        load();
        return volume;
    }

    static synchronized boolean muted() {
        load();
        return muted;
    }

    /** What unmuting goes back to from no volume at all: the level before the slider was last dragged. */
    static synchronized float before() {
        return before;
    }

    static synchronized void keep(float level) {
        if (level > 0f) before = level;
    }

    static synchronized void choose(float level, boolean off) {
        load();
        if (level == volume && off == muted) return;
        volume = level;
        muted = off;
        changed = System.nanoTime() | 1;
    }

    /** Whether the time says what is left rather than what has played. */
    static synchronized boolean remaining() {
        load();
        return remaining;
    }

    static synchronized void remaining(boolean left) {
        load();
        if (left == remaining) return;
        remaining = left;
        changed = System.nanoTime() | 1;
        settle(true);
    }

    /** The height somebody last chose for a stream, such as 1080; 0 for Auto. */
    static synchronized int quality() {
        load();
        return quality;
    }

    static synchronized void quality(int lines) {
        load();
        if (lines == quality) return;
        quality = lines;
        changed = System.nanoTime() | 1;
        settle(true);
    }

    static synchronized double position(String key) {
        load();
        Double at = POSITIONS.get(key);
        return at == null ? 0 : at;
    }

    /** Where {@code key} was left; 0 forgets it. */
    static synchronized void position(String key, double seconds) {
        load();
        Double before = POSITIONS.remove(key);
        if (seconds > 0) POSITIONS.put(key, seconds);
        if (POSITIONS.size() > MOST_POSITIONS) POSITIONS.remove(POSITIONS.keySet().iterator().next());
        if (before == null ? seconds > 0 : before != seconds) changed = System.nanoTime() | 1;
    }

    static synchronized int subtitleLook() {
        load();
        return subtitleLook;
    }

    static synchronized double subtitleDelay() {
        load();
        return subtitleDelay;
    }

    /** A name the sheet has a class for, such as {@code yellow}; empty for the player's own. */
    static synchronized String subtitleSize() {
        load();
        return subtitleSize;
    }

    static synchronized String subtitleColour() {
        load();
        return subtitleColour;
    }

    static synchronized String subtitleBackground() {
        load();
        return subtitleBackground;
    }

    static synchronized void subtitles(double delay, String size, String colour, String background) {
        load();
        subtitleDelay = delay;
        subtitleSize = size;
        subtitleColour = colour;
        subtitleBackground = background;
        subtitleLook++;
        changed = System.nanoTime() | 1;
        settle(true);
    }

    /** Writes a change that has stood a moment, or at once where {@code now}. */
    static synchronized void settle(boolean now) {
        if (changed == 0 || !now && System.nanoTime() - changed < SETTLE_NANOS) return;
        changed = 0;
        CgConfigStorage config = config();
        if (config == null || !config.isWritable()) return;
        JsonObject out = new JsonObject();
        out.addProperty("volume", volume);
        out.addProperty("muted", muted);
        out.addProperty("remaining", remaining);
        out.addProperty("quality", quality);
        out.addProperty("subtitleDelay", subtitleDelay);
        out.addProperty("subtitleSize", subtitleSize);
        out.addProperty("subtitleColour", subtitleColour);
        out.addProperty("subtitleBackground", subtitleBackground);
        JsonObject positions = new JsonObject();
        POSITIONS.forEach(positions::addProperty);
        out.add("positions", positions);
        config.write(FILE, out.toString());
    }

    private static void load() {
        if (loaded) return;
        CgConfigStorage config = config();
        if (config == null) return;
        loaded = true;
        String text = config.read(FILE);
        if (text == null) return;
        try {
            JsonObject in = new JsonParser().parse(text).getAsJsonObject();
            volume = Math.max(0f, Math.min(1f, in.get("volume").getAsFloat()));
            muted = in.get("muted").getAsBoolean();
            remaining = in.has("remaining") && in.get("remaining").getAsBoolean();
            quality = in.has("quality") ? Math.max(0, in.get("quality").getAsInt()) : 0;
            subtitleDelay = in.has("subtitleDelay") ? in.get("subtitleDelay").getAsDouble() : 0;
            subtitleSize = in.has("subtitleSize") ? in.get("subtitleSize").getAsString() : "";
            subtitleColour = in.has("subtitleColour") ? in.get("subtitleColour").getAsString() : "";
            subtitleBackground = in.has("subtitleBackground") ? in.get("subtitleBackground").getAsString() : "";
            if (in.has("positions")) {
                for (Map.Entry<String, JsonElement> each : in.getAsJsonObject("positions").entrySet()) {
                    POSITIONS.put(each.getKey(), each.getValue().getAsDouble());
                }
            }
        } catch (RuntimeException unreadable) {
            CrystalGuiCore.LOGGER.warn("[cgui] {} could not be read: {}", FILE, unreadable.getMessage());
        }
    }

    private static CgConfigStorage config() {
        ApplicationRuntime runtime = ApplicationRuntime.client();
        return runtime == null ? null : runtime.config();
    }
}
