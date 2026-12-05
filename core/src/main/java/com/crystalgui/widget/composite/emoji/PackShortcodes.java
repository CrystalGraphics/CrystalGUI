package com.crystalgui.widget.composite.emoji;

import com.crystalgraphics.api.emoji.CgEmoji;
import com.crystalgraphics.api.emoji.CgEmojiPack;
import com.crystalgraphics.api.emoji.CgEmojiPacks;
import com.crystalgraphics.api.font.CgEmojiShortcodes;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The pack emoji by what a player types: each a {@link CgEmojiShortcodes.Match} whose name is its shortcode and whose
 * emoji is its {@code <namespace:name>} token, in the picker's order. A name two packs share is the first's; each later
 * one is {@code name~1}, {@code name~2}, as Discord's.
 *
 * <pre>{@code
 * PackShortcodes.find("kek");        // the token "<pakacord:kek>", or null
 * PackShortcodes.matching("ke");     // those starting with it, then those containing it
 * }</pre>
 */
public final class PackShortcodes {

    /** One pack and its emoji, under their shortcodes. */
    public record Section(CgEmojiPack pack, List<CgEmojiShortcodes.Match> emoji) {
    }

    private record Built(int generation, List<Section> sections, Map<String, String> byName,
                         Map<String, CgEmojiShortcodes.Match> byToken) {
    }

    // Threads: replaced whole; two documents building at once build the same thing
    private static volatile Built built;

    private PackShortcodes() {
    }

    /** Every loaded pack's section, in picker order. */
    public static List<Section> sections() {
        return built().sections;
    }

    /** The token {@code shortcode} writes, case ignored, or null. */
    @Nullable
    public static String find(String shortcode) {
        return built().byName.get(shortcode.toLowerCase(Locale.ROOT));
    }

    /** The emoji {@code token} writes, under its shortcode, or null where no loaded pack has it. */
    @Nullable
    public static CgEmojiShortcodes.Match of(String token) {
        return built().byToken.get(token);
    }

    /** The emoji whose shortcode starts with {@code query}, then those containing it, case ignored. */
    public static List<CgEmojiShortcodes.Match> matching(String query) {
        String wanted = query.toLowerCase(Locale.ROOT);
        List<CgEmojiShortcodes.Match> starting = new ArrayList<>(), containing = new ArrayList<>();
        for (Section section : built().sections) {
            for (CgEmojiShortcodes.Match emoji : section.emoji) {
                String name = emoji.name().toLowerCase(Locale.ROOT);
                if (name.startsWith(wanted)) starting.add(emoji);
                else if (name.contains(wanted)) containing.add(emoji);
            }
        }
        starting.addAll(containing);
        return starting;
    }

    private static Built built() {
        int generation = CgEmojiPacks.generation();
        Built current = built;
        if (current != null && current.generation == generation) return current;
        List<Section> sections = new ArrayList<>();
        Map<String, String> byName = new HashMap<>();
        Map<String, CgEmojiShortcodes.Match> byToken = new HashMap<>();
        for (CgEmojiPack pack : CgEmojiPacks.all()) {
            List<CgEmojiShortcodes.Match> emoji = new ArrayList<>(pack.emoji().size());
            for (CgEmoji each : pack.emoji()) {
                String shortcode = each.name();
                for (int n = 1; byName.containsKey(shortcode.toLowerCase(Locale.ROOT)); n++) {
                    shortcode = each.name() + "~" + n;
                }
                byName.put(shortcode.toLowerCase(Locale.ROOT), each.token());
                CgEmojiShortcodes.Match match = new CgEmojiShortcodes.Match(shortcode, each.token());
                emoji.add(match);
                byToken.put(each.token(), match);
            }
            sections.add(new Section(pack, Collections.unmodifiableList(emoji)));
        }
        return built = new Built(generation, Collections.unmodifiableList(sections), byName, byToken);
    }
}
