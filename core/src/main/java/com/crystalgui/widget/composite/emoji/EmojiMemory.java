package com.crystalgui.widget.composite.emoji;

import com.crystalgraphics.api.font.CgEmojiShortcodes;
import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.settings.PreferencesStore;
import com.crystalgui.core.settings.SettingsCodec;
import com.crystalgui.core.settings.SettingsModel;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * What the picker remembers about the player: favourites, how often and how lately each emoji was used, and the skin
 * tone. Kept in {@code emoji.json} beside the preferences, and for as long as the application runs where nothing
 * attached a storage ({@link PreferencesStore#attach}).
 *
 * <pre>{@code
 * EmojiMemory.used("😭");                       // an emoji the player typed: the emoji, or a pack's <namespace:name>
 * EmojiMemory.frequentlyUsed();                 // every emoji used, the most frecent first
 *
 * EmojiMemory.setFavourite("<pakacord:kek>", true);   // false when FAVOURITES_MAX are held already
 * EmojiMemory.favourites();                     // in the order they were added
 *
 * EmojiMemory.setSkinTone(3);                   // 0 for none, 1 (light) to 5 (dark)
 * }</pre>
 *
 * <ul>
 *   <li>Frecency is Discord's: an emoji's total uses times the mean weight of its last {@value #SAMPLES}, a use
 *       weighing 100 up to 3 days old, then 70, 50, 30, 10, and 1 past 80 days.</li>
 *   <li>A search ranks an emoji higher the more it was used lately, as Discord's does ({@link #searchWeights}).</li>
 *   <li>A player who has used none is listed Discord's ten starters, which stay in the count once they use one.</li>
 *   <li>Answers may name emoji no longer loaded, a pack's from another server: the picker leaves those out.</li>
 * </ul>
 */
public final class EmojiMemory {

    public static final String FILE = "emoji.json";
    /** Discord's limits: how many favourites it holds and how many frequently used it lists. */
    public static final int FAVOURITES_MAX = 250, FREQUENT = 42;

    private static final int SAMPLES = 10;
    /** How many emoji's uses are kept; the least frecent past it are forgotten. */
    private static final int KEPT = 200;
    private static final long DAY = 86_400_000L;
    private static final String TONE = "tone", FAVOURITES = "favourites", USED = "used.";

    /** Discord's starters, in its order, by name. */
    private static final String[] STARTERS = {"thumbsup", "eyes", "laughing", "watermelon", "fork_and_knife", "yum",
            "weary", "tired_face", "poop", "100"};

    /** One emoji's history: every use counted, and the times of the latest, oldest first. */
    private record Use(int total, long[] recent) {
        Use and(long now) {
            long[] times = new long[Math.min(SAMPLES, recent.length + 1)];
            System.arraycopy(recent, recent.length - (times.length - 1), times, 0, times.length - 1);
            times[times.length - 1] = now;
            return new Use(total + 1, times);
        }

        /** Discord's: the total times the mean weight of the recent uses, rounded up. */
        long frecency(long now) {
            return (total * lately(now) + recent.length - 1) / recent.length;
        }

        /** The weights of the recent uses, together. */
        long lately(long now) {
            long weights = 0;
            for (long time : recent) weights += weight((now - time) / DAY);
            return weights;
        }

        private static int weight(long days) {
            return days <= 3 ? 100 : days <= 15 ? 70 : days <= 30 ? 50 : days <= 45 ? 30 : days <= 80 ? 10 : 1;
        }
    }

    // Documents on different threads share one player
    // Threads: guarded by the class
    private static final LinkedHashSet<String> favourites = new LinkedHashSet<>();
    /** In the order each was first used, which breaks a tie. */
    // Threads: guarded by the class
    private static final LinkedHashMap<String, Use> uses = new LinkedHashMap<>();
    private static int tone;
    private static boolean loaded;
    private static int favouritesRevision;
    @Nullable
    private static CgConfigStorage from;

    private EmojiMemory() {
    }

    public static synchronized List<String> favourites() {
        load();
        return List.copyOf(favourites);
    }

    /** Moves whenever the favourites do, for a picker to follow. */
    static synchronized int favouritesRevision() {
        load();
        return favouritesRevision;
    }

    public static synchronized boolean isFavourite(String emoji) {
        load();
        return favourites.contains(emoji);
    }

    /** Adds or removes a favourite; false when it is not added because {@link #FAVOURITES_MAX} are held. */
    public static synchronized boolean setFavourite(String emoji, boolean favourite) {
        load();
        if (favourite) {
            if (favourites.contains(emoji)) return true;
            if (favourites.size() >= FAVOURITES_MAX) return false;
            favourites.add(emoji);
        } else if (!favourites.remove(emoji)) {
            return true;
        }
        favouritesRevision++;
        save();
        return true;
    }

    public static synchronized int skinTone() {
        load();
        return tone;
    }

    public static synchronized void setSkinTone(int chosen) {
        load();
        int next = Math.max(0, Math.min(5, chosen));
        if (next == tone) return;
        tone = next;
        save();
    }

    /** Counts one use of {@code emoji}. */
    public static synchronized void used(String emoji) {
        used(emoji, System.currentTimeMillis());
    }

    static synchronized void used(String emoji, long now) {
        load();
        if (uses.isEmpty()) {
            for (String starter : starters()) uses.put(starter, new Use(1, new long[] {now}));
        }
        Use before = uses.get(emoji);
        uses.put(emoji, before == null ? new Use(1, new long[] {now}) : before.and(now));
        if (uses.size() > KEPT) {
            List<String> ranked = ranked(now);
            for (int i = ranked.size() - 1; uses.size() > KEPT; i--) {
                if (!ranked.get(i).equals(emoji)) uses.remove(ranked.get(i));
            }
        }
        save();
    }

    /** Every emoji used, the most frecent first; a list shows the first {@link #FREQUENT} it can draw. */
    public static synchronized List<String> frequentlyUsed() {
        return frequentlyUsed(System.currentTimeMillis());
    }

    static synchronized List<String> frequentlyUsed(long now) {
        load();
        return List.copyOf(uses.isEmpty() ? starters() : ranked(now));
    }

    /**
     * What a search multiplies each used emoji's rank by: the weights of its recent uses over 100, and never under 1,
     * as Discord's does. A skin tone's uses count for its emoji. An emoji not in the map weighs 1.
     */
    static Map<String, Double> searchWeights() {
        return searchWeights(System.currentTimeMillis());
    }

    static synchronized Map<String, Double> searchWeights(long now) {
        load();
        Map<String, Long> lately = new HashMap<>();
        uses.forEach((emoji, use) -> lately.merge(untoned(emoji), use.lately(now), Long::sum));
        Map<String, Double> out = new HashMap<>();
        lately.forEach((emoji, weights) -> {
            if (weights > 100) out.put(emoji, weights / 100.0);
        });
        return out;
    }

    /** 👍 for 👍🏽; anything else as it is. */
    private static String untoned(String emoji) {
        String name = CgEmojiShortcodes.name(emoji);
        int tone = name == null ? -1 : name.indexOf("_tone");
        String base = tone < 0 ? null : CgEmojiShortcodes.emoji(name.substring(0, tone));
        return base == null ? emoji : base;
    }

    private static List<String> ranked(long now) {
        Map<String, Long> score = new LinkedHashMap<>();
        uses.forEach((emoji, use) -> score.put(emoji, use.frecency(now)));
        List<String> out = new ArrayList<>(score.keySet());
        out.sort(Comparator.comparing((String emoji) -> score.get(emoji)).reversed());
        return out;
    }

    private static List<String> starters() {
        List<String> out = new ArrayList<>();
        for (String name : STARTERS) {
            String emoji = CgEmojiShortcodes.emoji(name);
            if (emoji != null) out.add(emoji);
        }
        return out;
    }

    private static void load() {
        CgConfigStorage storage = PreferencesStore.storage();
        // Again when a storage attaches after something already asked
        if (loaded && storage == from) return;
        loaded = true;
        from = storage;
        favouritesRevision++;
        favourites.clear();
        uses.clear();
        tone = 0;
        if (storage == null) return;
        Map<String, String> values = SettingsCodec.fromJson(storage.read(FILE)).asMap();
        values.forEach((key, value) -> {
            try {
                if (key.equals(TONE)) {
                    tone = Math.max(0, Math.min(5, Integer.parseInt(value.trim())));
                } else if (key.equals(FAVOURITES)) {
                    for (String emoji : value.split("\n")) {
                        if (!emoji.isEmpty() && favourites.size() < FAVOURITES_MAX) favourites.add(emoji);
                    }
                } else if (key.startsWith(USED)) {
                    String[] parts = value.trim().split(" ");
                    String[] times = parts[1].split(",");
                    long[] recent = new long[Math.min(SAMPLES, times.length)];
                    for (int i = 0; i < recent.length; i++) {
                        recent[i] = Long.parseLong(times[times.length - recent.length + i]);
                    }
                    uses.put(key.substring(USED.length()),
                            new Use(Math.max(recent.length, Integer.parseInt(parts[0])), recent));
                }
            } catch (RuntimeException unreadable) {
                CrystalGuiCore.LOGGER.warn("[cgui] {} entry {} is unreadable", FILE, key);
            }
        });
    }

    private static void save() {
        CgConfigStorage storage = from;
        if (storage == null || !storage.isWritable()) return;
        Map<String, String> values = new LinkedHashMap<>();
        if (tone != 0) values.put(TONE, Integer.toString(tone));
        if (!favourites.isEmpty()) values.put(FAVOURITES, String.join("\n", favourites));
        uses.forEach((emoji, use) -> {
            StringBuilder text = new StringBuilder().append(use.total()).append(' ');
            for (int i = 0; i < use.recent().length; i++) {
                if (i > 0) text.append(',');
                text.append(use.recent()[i]);
            }
            values.put(USED + emoji, text.toString());
        });
        SettingsModel model = new SettingsModel();
        model.replaceAll(values);
        try {
            storage.write(FILE, SettingsCodec.toJson(model));
        } catch (RuntimeException unwritable) {
            CrystalGuiCore.LOGGER.warn("[cgui] {} was not saved: {}", FILE, unwritable.getMessage());
        }
    }

    /** Nothing remembered, and the storage read again at the next ask. For tests, which share one process. */
    static synchronized void forgetForTesting() {
        loaded = false;
        from = null;
        favourites.clear();
        uses.clear();
        tone = 0;
    }
}
