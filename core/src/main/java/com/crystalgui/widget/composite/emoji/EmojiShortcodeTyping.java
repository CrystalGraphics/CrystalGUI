package com.crystalgui.widget.composite.emoji;

import com.crystalgraphics.api.emoji.CgEmojiPack;
import com.crystalgraphics.api.emoji.CgEmojiPacks;
import com.crystalgraphics.api.emoji.CgEmojiTokens;
import com.crystalgraphics.api.font.CgEmojiShortcodes;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.widget.overlay.SuggestionList;
import com.crystalgui.widget.text.UIText;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Discord's emoji shortcodes wherever text is typed: {@code :so} lists 😭 {@code :sob:} and the rest under the caret,
 * Enter or Tab takes the first (or the one the arrows chose), and typing the closing colon of a whole name, {@code :sob:},
 * turns it into the emoji. The names and their order are Discord's ({@link CgEmojiShortcodes}): how well a name matches,
 * times how much the player has used the emoji lately ({@link EmojiMemory}). The loaded packs' emoji
 * ({@link PackShortcodes}) are ranked among Discord's, each with its pack's name, and write their
 * {@code <namespace:name>} token.
 *
 * <p>A text widget owns one over itself, as a {@link Host}, and forwards its keys and its typing:</p>
 *
 * <pre>{@code
 * EmojiShortcodeTyping shortcodes = new EmojiShortcodeTyping(host);
 * // the key listener, before the widget's own keys:   if (shortcodes.handle(key)) { stop the event }
 * // claimsKey:                                       shortcodes.claims(key) || ...
 * // after a typed character lands:                    shortcodes.typed(character);
 * // after a key moved or deleted:                     shortcodes.refresh();
 * // on blur and on a press:                           shortcodes.hide();
 * }</pre>
 *
 * <ul>
 *   <li>A shortcode starts at the start of the text or after anything but a letter, digit, {@code _} or {@code :}, so
 *       {@code 12:30}, {@code a:hover} and {@code ::part} open nothing. After an emoji is fine:
 *       {@code :thumbsup::skin-tone-3:} is a thumbs up in that tone.</li>
 *   <li>The list opens from two letters, as Discord's does, and lists every match.</li>
 *   <li>Only typing converts: a pasted {@code :sob:} stays as written.</li>
 *   <li>An emoji the list or a closing colon writes counts towards the picker's Frequently Used.</li>
 *   <li>A name both Discord and a pack have converts to Discord's; the pack's is in the list.</li>
 *   <li>The picker's search lists in the same order.</li>
 *   <li>The player's skin tone applies to what the list offers and a closing colon writes, as Discord's. A tone named
 *       wins: {@code :thumbsup_tone5:}, or {@code :thumbsup::skin-tone-5:}.</li>
 *   <li>Pack emoji are offered only where the widget draws them ({@link Host#drawsPackEmoji}).</li>
 * </ul>
 */
public final class EmojiShortcodeTyping {

    /** What a widget tells its shortcodes about itself. */
    public interface Host {

        /** The anchor the list hangs from, and its invoker. */
        UIElement element();

        CharSequence text();

        /** The one caret; meaningful only while {@link #typesShortcodes} says yes. */
        int caret();

        /** Whether a shortcode may be typed at {@code offset}: no selection, one caret, and wherever the widget allows. */
        boolean typesShortcodes(int offset);

        /** Replaces {@code [start, end)} with {@code emoji}, the caret after it, as one undo step. */
        void replace(int start, int end, String emoji);

        /** Whether a pack emoji's token draws as its picture here; where not, none is offered. */
        default boolean drawsPackEmoji() {
            return true;
        }

        /** Where the list goes for a shortcode starting at {@code start}, in window space; null hangs it from the element. */
        @Nullable
        default float[] pointFor(int start) {
            return null;
        }
    }

    /** On the list's popover. */
    public static final String LIST_CLASS = "__emoji-shortcodes__";
    /** On each row: the emoji, then its {@code :name:}, then a pack emoji's pack name ({@link #PACK_CLASS}). */
    public static final String ROW_CLASS = "__emoji-shortcode__";
    public static final String PACK_CLASS = "__emoji-shortcode-pack__";
    /** On the heading above the rows, Discord's "Emoji matching :so". */
    public static final String HEADING_CLASS = "__emoji-shortcodes-heading__";

    private static final int SHOWN_FROM = 2;

    private final Host host;
    @Nullable
    private SuggestionList<CgEmojiShortcodes.Match> list;
    @Nullable
    private UIText heading;

    public EmojiShortcodeTyping(Host host) {
        this.host = host;
    }

    /** Whether the open list takes {@code key}. */
    public boolean claims(int key) {
        return list != null && list.claims(key);
    }

    /** Acts on {@code key} if the open list takes it. */
    public boolean handle(int key) {
        return list != null && list.handle(key);
    }

    /** After {@code typed} went in: a closing colon converts a whole name, anything else refreshes the list. */
    public void typed(char typed) {
        if (typed == ':' && convertClosed()) {
            hide();
            return;
        }
        refresh();
    }

    /** The list follows the caret: after a delete, a move or a click. */
    public void refresh() {
        int caret = host.caret();
        int start = start(caret);
        String query = start < 0 ? null : host.text().subSequence(start + 1, caret).toString();
        if (query == null || query.length() < SHOWN_FROM) {
            hide();
            return;
        }
        List<CgEmojiShortcodes.Match> matches = new ArrayList<>();
        // Under its own name, in the player's tone
        for (CgEmojiShortcodes.Match match : search(query, host.drawsPackEmoji())) {
            matches.add(new CgEmojiShortcodes.Match(match.name(), toned(match).emoji()));
        }
        if (matches.isEmpty()) {
            hide();
            return;
        }
        SuggestionList<CgEmojiShortcodes.Match> shown = list();
        heading.setText("Emoji matching :" + query);
        int from = start;
        float[] point = host.pointFor(from);
        shown.at(() -> host.pointFor(from));
        // Under a field: the field's width, as Discord's, never under the sheet's min-width. In an editor: the sheet's
        shown.popover().matchesAnchorWidth(point == null);
        shown.show(matches);
    }

    /** Every emoji {@code query} finds, a pack's among Discord's where {@code packs}, what the player uses higher. */
    static List<CgEmojiShortcodes.Match> search(String query, boolean packs) {
        List<CgEmojiShortcodes.Match> found = new ArrayList<>();
        if (packs) found.addAll(PackShortcodes.matching(query));
        found.addAll(CgEmojiShortcodes.matching(query, 0));
        Map<String, Double> weights = EmojiMemory.searchWeights();
        CgEmojiShortcodes.sort(found, query, match -> weights.getOrDefault(match.emoji(), 1.0));
        return found;
    }

    /** {@code emoji} in the player's skin tone under that variant's name, or as it is where it has none. */
    static CgEmojiShortcodes.Match toned(CgEmojiShortcodes.Match emoji) {
        int tone = EmojiMemory.skinTone();
        // A pack's emoji, a token, has no tones: its name may be one of Discord's
        if (tone == 0 || emoji.emoji().startsWith("<")) return emoji;
        String name = emoji.name() + "_tone" + tone;
        String variant = CgEmojiShortcodes.emoji(name);
        return variant == null ? emoji : new CgEmojiShortcodes.Match(name, variant);
    }

    /** Writes {@code emoji} over {@code [start, end)} and counts it. A tone written after a toned emoji replaces its. */
    private void write(int start, int end, String emoji) {
        CharSequence text = host.text();
        // After the emoji's own tone, which the player's may have put there
        if (isTone(emoji) && start > 2 && isTone(text.subSequence(start - 2, start))
                && !Character.isWhitespace(text.charAt(start - 3))) {
            start -= 2;
        }
        host.replace(start, end, emoji);
        count(emoji);
    }

    /** Whether {@code emoji} is one of the five skin tones alone. */
    private static boolean isTone(CharSequence emoji) {
        if (emoji.length() != 2) return false;
        int point = Character.codePointAt(emoji, 0);
        return point >= 0x1F3FB && point <= 0x1F3FF;
    }

    public void hide() {
        if (list != null) list.hide();
    }

    /** {@code :sob:} just typed, its closing colon before the caret: the name between the two, if Discord has it. */
    private boolean convertClosed() {
        int caret = host.caret();
        if (caret < 1) return false;
        int start = start(caret - 1);
        if (start < 0) return false;
        String name = host.text().subSequence(start + 1, caret - 1).toString();
        String emoji = CgEmojiShortcodes.emoji(name);
        if (emoji != null) emoji = toned(new CgEmojiShortcodes.Match(name, emoji)).emoji();
        else if (host.drawsPackEmoji()) emoji = PackShortcodes.find(name);
        if (emoji == null) return false;
        write(start, caret, emoji);
        return true;
    }

    private void accept(CgEmojiShortcodes.Match match) {
        int caret = host.caret();
        int start = start(caret);
        if (start >= 0) write(start, caret, match.emoji());
    }

    /** A use, for Frequently Used. A skin tone written alone is none. */
    static void count(String emoji) {
        String name = CgEmojiShortcodes.name(emoji);
        if (name == null || !name.startsWith("skin-tone")) EmojiMemory.used(emoji);
    }

    /** The opening colon of the shortcode ending at {@code end}, or -1 when there is none or none may be typed there. */
    private int start(int end) {
        CharSequence text = host.text();
        if (end > text.length() || !host.typesShortcodes(end)) return -1;
        int at = end;
        while (at > 0 && isNameChar(text.charAt(at - 1))) at--;
        if (at == 0 || text.charAt(at - 1) != ':') return -1;
        int colon = at - 1;
        if (colon > 0) {
            int before = Character.codePointBefore(text, colon);
            if (Character.isLetterOrDigit(before) || before == '_' || before == ':') return -1;
        }
        return colon;
    }

    private static boolean isNameChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || c == '+' || c == '-' || c == '~';
    }

    private SuggestionList<CgEmojiShortcodes.Match> list() {
        if (list == null) {
            // AUTO and never taking focus, as TextControl's list: the caret stays where it is, a press away closes it
            Popover popover = new Popover().restoresFocus(false);
            popover.setMode(Popover.Mode.AUTO);
            popover.addClass(LIST_CLASS);
            popover.ignoresPageZoom(true);   // one size, as the picker
            popover.setOffset(1f);   // a pixel clear of the field, never touching it
            // Before the list's scroller, so the heading stays put while the rows scroll
            heading = new UIText("");
            heading.addClass(HEADING_CLASS);
            popover.append(heading);
            list = new SuggestionList<CgEmojiShortcodes.Match>(host.element(), popover, match -> {
                UIElement row = new UIElement();
                row.addClass(ROW_CLASS);
                row.append(new UIText(match.emoji()));
                row.append(new UIText(":" + match.name() + ":"));
                CgEmojiTokens.Token token = CgEmojiTokens.at(match.emoji(), 0);
                CgEmojiPack pack = token == null ? null : CgEmojiPacks.pack(token.emoji().namespace());
                if (pack != null) {
                    UIText from = new UIText(pack.name());
                    from.addClass(PACK_CLASS);
                    row.append(from);
                }
                return row;
            }, this::accept).firstActive(true).tabAccepts(true);
        }
        return list;
    }
}
