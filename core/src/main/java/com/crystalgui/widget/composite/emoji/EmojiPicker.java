package com.crystalgui.widget.composite.emoji;

import com.crystalgraphics.api.emoji.CgEmojiTokens;
import com.crystalgraphics.api.emoji.CgEmojiPack;
import com.crystalgraphics.api.emoji.CgEmojiPacks;
import com.crystalgraphics.api.font.CgEmojiShortcodes;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.core.collection.list.ItemSizeStrategy;
import com.crystalgui.core.property.ObservableList;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.data.UiDataKeys;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.KeyboardEvent;
import com.crystalgui.ui.service.AnchoredPlacement;
import com.crystalgui.widget.collection.list.ListRenderer;
import com.crystalgui.widget.collection.list.ListView;
import com.crystalgui.widget.composite.SearchField;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.widget.overlay.Menu;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.text.UIText;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Every emoji, browsed as in Discord's picker: a search box and skin tone button on top, a rail of categories on the
 * left, a grid under collapsible headings, and a footer naming the one under the pointer. Favourites comes first, then
 * Frequently Used, then a section for each loaded emoji pack, headed by its icon and name, then Discord's emoji in its
 * order. A press on an emoji types it where the caret is, and closes the picker.
 *
 * <p>A text widget owns one over itself and opens it from {@code Mod+E}, its right-click menu's <b>Emoji…</b> or a button.
 * Its {@link EmojiShortcodeTyping.Host} says where the emoji goes:</p>
 *
 * <pre>{@code
 * EmojiPicker picker = new EmojiPicker(host);
 * picker.openPicker();                       // under the field, or at host.pointFor(caret) in an editor
 * }</pre>
 *
 * <ul>
 *   <li>The rail marks the category in view; a press jumps to one, unfolding it. A heading press folds its category.</li>
 *   <li>The heading of the category in view stays at the top of the grid.</li>
 *   <li>Typing in the search box ranks matches as the shortcode list does; Enter takes the first.</li>
 *   <li>Typing anywhere else in the picker moves to the search box and types there.</li>
 *   <li>The emoji under the pointer names itself in the empty search box, as in the footer.</li>
 *   <li>A right press on an emoji offers Favourite Emoji and Copy Emoji.</li>
 *   <li>Favourites, what is frequently used and the skin tone are the player's, and kept ({@link EmojiMemory}).
 *       Favourites and Frequently Used are left out while empty. A pack's emoji have no tones.</li>
 *   <li>Packs are left out where the widget does not draw them ({@code Host.drawsPackEmoji}), and follow what loads
 *       while the picker is open.</li>
 *   <li>It is one size at any application zoom, as the shortcode list is.</li>
 *   <li>Focus moves into the search box, and goes back to the widget when the picker closes.</li>
 *   <li>Only the rows in view exist, recycled as the grid scrolls.</li>
 * </ul>
 *
 * <h3>What generating costs</h3>
 * <p>Every colour layer of the shipped emoji font: 22,827 distinct glyphs, for 4,009 emoji. Generation alone, no
 * atlas packing or upload, on the workers' own code; 8 logical cores with about 3 busy elsewhere (2026-12).</p>
 * <table>
 *   <caption>The whole emoji font</caption>
 *   <tr><th></th><th>1 thread</th><th>Several threads</th><th>Mean per glyph</th></tr>
 *   <tr><td>bitmap, 24 to 70 px</td><td>0.15 s</td><td>0.05 to 0.1 s on 6</td><td>7 µs</td></tr>
 *   <tr><td>distance field (MTSDF, {@code pxRange} 24)</td><td>195 s</td><td>55 s on 5</td><td>8.5 ms</td></tr>
 * </table>
 * <ul>
 *   <li>A distance field costs about 1,000 times a bitmap, and the slowest takes close to a second alone: make
 *       fields only for text whose size changes.</li>
 *   <li>A bitmap's cost on screen is mostly committing it to the atlas, which these figures leave out.</li>
 * </ul>
 */
public final class EmojiPicker extends Popover implements DataProvider {

    /** On the picker. */
    public static final String PICKER_CLASS = "__emoji-picker__";
    /** On the top bar, holding the search box and {@link #TONE_CLASS}. */
    public static final String HEADER_CLASS = "__emoji-picker-header__";
    /** On the skin tone button, on the popover of tones it opens and on each tone in it. */
    public static final String TONE_CLASS = "__emoji-picker-tone__";
    public static final String TONES_CLASS = "__emoji-picker-tones__";
    public static final String TONE_CHOICE_CLASS = "__emoji-picker-tone-choice__";
    /** On everything under the header: the rail, then {@link #MAIN_CLASS}. */
    public static final String BODY_CLASS = "__emoji-picker-body__";
    public static final String MAIN_CLASS = "__emoji-picker-main__";
    /**
     * On the category rail, each category's button, the button's mark at the rail's left edge and its icon.
     * {@link #SELECTED_CLASS} is on the category in view; each button also carries {@code __category-<id>__}.
     */
    public static final String RAIL_CLASS = "__emoji-picker-rail__";
    public static final String TAB_CLASS = "__emoji-picker-tab__";
    public static final String TAB_MARK_CLASS = "__emoji-picker-tab-mark__";
    public static final String ICON_CLASS = "__emoji-picker-icon__";
    public static final String SELECTED_CLASS = "__selected__";
    /** On the area holding the grid and the heading pinned over its top. */
    public static final String SCROLL_CLASS = "__emoji-picker-scroll__";
    public static final String PINNED_CLASS = "__emoji-picker-pinned__";
    /** On the grid, each of its rows, a heading row ({@link #HEADING_ROW_CLASS} beside the row class) and each cell. */
    public static final String GRID_CLASS = "__emoji-picker-grid__";
    public static final String ROW_CLASS = "__emoji-picker-row__";
    public static final String HEADING_ROW_CLASS = "__emoji-picker-heading-row__";
    /** On a heading, in the grid or pinned: its icon, its name ({@link #HEADING_CLASS}) and its chevron. */
    public static final String HEADING_BAR_CLASS = "__emoji-picker-heading-bar__";
    public static final String HEADING_CLASS = "__emoji-picker-heading__";
    public static final String CHEVRON_CLASS = "__emoji-picker-chevron__";
    /** On a heading whose category is folded. */
    public static final String FOLDED_CLASS = "__folded__";
    public static final String CELL_CLASS = "__emoji-picker-cell__";
    /** On the rail's line between the packs' buttons and Discord's categories'. */
    public static final String SEPARATOR_CLASS = "__emoji-picker-separator__";
    /** On the icon box holding a pack's icon: a square the picture's size, which the sheet rounds. */
    public static final String PACK_FRAME_CLASS = "__emoji-picker-pack-frame__";
    /** On a rail button's tooltip, which is the document's child rather than the picker's. */
    public static final String TIP_CLASS = "__emoji-picker-tip__";
    /** On a pack's icon, in its rail button and heading. */
    public static final String PACK_ICON_CLASS = "__emoji-picker-pack-icon__";
    /** On the footer's "from" line and the pack's name in it, shown for a pack's emoji. */
    public static final String PREVIEW_FROM_CLASS = "__emoji-picker-preview-from__";
    public static final String PREVIEW_PACK_CLASS = "__emoji-picker-preview-pack__";
    /** On the footer, the emoji under the pointer and its {@code :name:}. */
    public static final String PREVIEW_CLASS = "__emoji-picker-preview__";
    public static final String PREVIEW_EMOJI_CLASS = "__emoji-picker-preview-emoji__";
    public static final String PREVIEW_NAME_CLASS = "__emoji-picker-preview-name__";
    /** On the footer's column of name and "from" line. */
    public static final String PREVIEW_TEXT_CLASS = "__emoji-picker-preview-text__";
    /** On an emoji's right-click menu. */
    public static final String MENU_CLASS = "__emoji-picker-menu__";

    private static final ContextMenu CELL_MENU = ContextMenu.builder()
            .styled(MENU_CLASS)
            .item(EmojiCommands.FAVOURITE)
            .item(EmojiCommands.COPY);

    /** The search box's hint, while no emoji is under the pointer. */
    private static final String PLACEHOLDER = "Find the perfect emoji";

    /** Emoji in a grid row. */
    public static final int COLUMNS = 9;

    /** The grid's two row heights, Discord's a quarter larger. Here as well as in the sheet because the grid scrolls by them. */
    private static final float HEADING_HEIGHT = 40f, EMOJI_HEIGHT = 60f;

    /** Discord's labels for its category ids. */
    private static final Map<String, String> LABELS = Map.of(
            "people", "People", "nature", "Nature", "food", "Food", "activity", "Activities",
            "travel", "Travel", "objects", "Objects", "symbols", "Symbols", "flags", "Flags");

    /**
     * A category: the player's own, a pack's with its icon's token, or one of Discord's ({@code unicode}). {@code id}
     * styles its icon.
     */
    private record Section(String id, String label, @Nullable String icon, List<CgEmojiShortcodes.Match> emoji,
                           boolean unicode) {
    }

    /** A grid row: a category's heading ({@code category} set, no cells), or up to {@link #COLUMNS} emoji. */
    private record Row(int category, List<CgEmojiShortcodes.Match> cells) {
        boolean heading() {
            return category >= 0;
        }
    }

    private final EmojiShortcodeTyping.Host host;
    private final List<Section> sections = new ArrayList<>();
    /** What the sections were made from: the packs, and the player's two lists. */
    private int packs = -1;
    private int favouritesRevision = -1;
    private List<CgEmojiShortcodes.Match> favourites = List.of(), frequent = List.of();
    /** The emoji the open right-click menu is for. */
    @Nullable
    private String menuFor;
    private final UIElement rail = part(RAIL_CLASS);
    private final UIElement separator = part(SEPARATOR_CLASS);
    private final SearchField search = new SearchField();
    private final ObservableList<Row> rows = new ObservableList<>();
    private final ListView<Row> grid = new ListView<>(rows);
    private final UIText toneButton = new UIText("");
    private final List<Tooltip> tips = new ArrayList<>();
    private final List<UIElement> tabs = new ArrayList<>();
    private final HeadingBar pinned = new HeadingBar();
    private final UIElement footer = new UIElement();
    private final UIText previewEmoji = new UIText("");
    private final UIText previewName = new UIText("");
    private final UIElement previewFrom = new UIElement();
    private final UIText previewPack = new UIText("");
    private final UIElement previewPackFrame = part(ICON_CLASS);
    private final UIText previewPackIcon = new UIText("");
    /** The ids of the folded categories. */
    private final Set<String> folded = new HashSet<>();
    /** The grid row each category's heading is at, while no search narrows it. */
    private int[] headingRows = new int[0];
    /** Each row's top, and the end of the last: {@code rows.size() + 1} long. */
    private float[] tops = {0f};
    /** The query the grid shows, so the search box's late signal for an unchanged query leaves the scroll alone. */
    @Nullable
    private String shownQuery;
    @Nullable
    private Popover tones;
    /** What the pinned heading and the rail show now, so a frame that moved nothing writes nothing. */
    private int shownCategory = -1;
    private float pinnedTop = Float.NaN;

    public EmojiPicker(EmojiShortcodeTyping.Host host) {
        this.host = host;
        addClass(PICKER_CLASS);
        setMode(Mode.AUTO);
        setOffset(1f);
        fitsRoom(true);
        ignoresPageZoom(true);   // one size, or at 150% it does not fit the window

        UIElement header = part(HEADER_CLASS);
        search.setPlaceholder(PLACEHOLDER);
        search.field().setPlaceholderShownUnfocused(true);
        search.field().setEmojiShortcodes(false);
        search.onQueryChanged.connect(this::refilter);
        search.field().onSubmit.connect(query -> {
            for (Row row : rows) {
                if (row.cells().isEmpty()) continue;
                pick(toned(row.cells().get(0)));
                return;
            }
        });
        header.append(search);
        toneButton.addClass(TONE_CLASS);
        toneButton.setText(handIn(EmojiMemory.skinTone()));
        press(toneButton, this::toggleTones);
        header.append(toneButton);
        appendStructural(header);

        UIElement body = part(BODY_CLASS);
        body.append(rail);

        UIElement main = part(MAIN_CLASS);
        UIElement scroll = part(SCROLL_CLASS);
        grid.addClass(GRID_CLASS);
        grid.setSizeStrategy(new RowSizes());
        grid.setRenderer(new RowRenderer());
        scroll.append(grid);
        pinned.addClass(PINNED_CLASS);
        press(pinned, () -> {
            int category = shownCategory;
            toggleCategory(category);
            if (category >= 0) jumpTo(tops[headingRows[category]]);
        });
        scroll.append(pinned);
        main.append(scroll);

        footer.addClass(PREVIEW_CLASS);
        previewEmoji.addClass(PREVIEW_EMOJI_CLASS);
        previewName.addClass(PREVIEW_NAME_CLASS);
        UIElement said = new UIElement();
        said.addClass(PREVIEW_TEXT_CLASS);
        previewFrom.addClass(PREVIEW_FROM_CLASS);
        previewPack.addClass(PREVIEW_PACK_CLASS);
        previewFrom.append(new UIText("from"));
        previewFrom.append(previewPack);
        said.append(previewName);
        said.append(previewFrom);
        previewPackIcon.addClass(PACK_ICON_CLASS);
        previewPackFrame.addClass(PACK_FRAME_CLASS);
        previewPackFrame.append(previewPackIcon);
        footer.append(previewEmoji);
        footer.append(said);
        footer.append(previewPackFrame);
        main.append(footer);
        body.append(main);
        appendStructural(body);

        EmojiCommands.register();

        // ESCAPE CLOSES IT HERE, before it bubbles on: attached beside an editor, the editor's own keys took it first
        events.getGroup(KeyboardEvent.Down.class).attachListener((element, event) -> {
            // An emoji's menu closes itself, and only itself
            if (event.getKeyCode() != CgKeyCodes.KEY_ESCAPE || !isOpen() || inMenu((UIElement) event.getTarget())) return;
            if (tones != null && tones.isOpen()) tones.hide();
            else hide();
            event.preventDefault();
            event.stopPropagation();
        }, false, true);
        // A press on the picker's own scenery leaves the caret in the search box
        setRetainsFocus(true);
        events.getGroup(KeyboardEvent.Down.class).attachListener((element, event) -> typeIntoSearch(event), false, true);
    }

    private static boolean inMenu(@Nullable UIElement at) {
        for (; at != null; at = at.composedParent()) {
            if (at instanceof Menu) return true;
        }
        return false;
    }

    /** A character typed while something else in the picker holds focus goes to the search box, with focus. */
    private void typeIntoSearch(KeyboardEvent.Down event) {
        if (CgModifiers.hasCtrl(event.getModifiers()) || CgModifiers.hasAlt(event.getModifiers())) return;
        char typed = event.getCharacter();
        if (typed == '\0' || Character.isISOControl(typed)) return;
        UIDocument document = document();
        if (document == null || document.focus().focused() == search.field()) return;
        document.focus().requestFocus(search.field());
        search.field().insertChar(typed);
        event.preventDefault();   // or Space also presses what had focus
        event.stopPropagation();
    }

    /** Opens under the widget, or under its caret where the widget says so, with focus in the search box and every emoji listed. */
    public void openPicker() {
        if (isOpen()) return;
        UIElement anchor = host.element();
        if (anchor.document() == null) return;
        search.field().setText("");
        search.setPlaceholder(PLACEHOLDER);
        folded.clear();
        readSections();
        shownQuery = null;
        refilter();
        toneButton.setText(handIn(EmojiMemory.skinTone()));
        menuFor = null;
        int caret = host.caret();
        // OPENED FOR THE WIDGET, so a popover the widget is in stays open under it. A press back in the widget is
        // spared by light dismiss for that reason, so the widget closes its picker itself, as Discord's does.
        if (host.pointFor(caret) == null) {
            showFor(anchor, anchor);
        } else {
            attachIfNeeded(anchor);
            showAt(() -> host.pointFor(caret), anchor);
        }
        jumpTo(0f);
        anchor.document().focus().requestFocus(search.field());
    }

    @Override
    protected void connected() {
        super.connected();
        UIDocument document = document();
        if (document != null) document.animation().afterLayout(this, delta -> {
            if (isOpen()) follow();
            return true;
        });
    }

    /** The categories and their rail buttons, from what the player remembers and the packs now loaded. */
    private void readSections() {
        int now = host.drawsPackEmoji() ? CgEmojiPacks.generation() : 0;
        favouritesRevision = EmojiMemory.favouritesRevision();
        List<CgEmojiShortcodes.Match> liked = drawable(EmojiMemory.favourites(), EmojiMemory.FAVOURITES_MAX);
        List<CgEmojiShortcodes.Match> often = drawable(EmojiMemory.frequentlyUsed(), EmojiMemory.FREQUENT);
        if (now == packs && liked.equals(favourites) && often.equals(frequent)) return;
        packs = now;
        favourites = liked;
        frequent = often;
        sections.clear();
        if (!favourites.isEmpty()) sections.add(new Section("favourites", "Favourites", null, favourites, false));
        if (!frequent.isEmpty()) sections.add(new Section("frequent", "Frequently Used", null, frequent, false));
        if (host.drawsPackEmoji()) {
            for (PackShortcodes.Section pack : PackShortcodes.sections()) {
                sections.add(new Section("pack-" + pack.pack().namespace(), pack.pack().name(),
                        pack.pack().icon().token(), pack.emoji(), false));
            }
        }
        for (CgEmojiShortcodes.Category category : CgEmojiShortcodes.categories()) {
            String id = category.name();
            sections.add(new Section(id, LABELS.getOrDefault(id, id), null, category.emoji(), true));
        }
        headingRows = new int[sections.size()];
        for (Tooltip tip : tips) tip.detach();
        tips.clear();
        for (UIElement tab : tabs) rail.remove(tab);
        tabs.clear();
        if (separator.parentElement() == rail) rail.remove(separator);
        for (int i = 0; i < sections.size(); i++) {
            int index = i;
            UIElement tab = part(TAB_CLASS);
            tab.addClass(categoryClass(i));
            UIElement mark = part(TAB_MARK_CLASS);
            mark.setHitTest(false);
            mark.append(new UIElement());
            UIElement icon = part(ICON_CLASS);
            icon.setHitTest(false);
            if (sections.get(i).icon() != null) {
                UIText picture = new UIText(sections.get(i).icon());
                picture.addClass(PACK_ICON_CLASS);
                icon.append(picture);
                icon.addClass(PACK_FRAME_CLASS);
            }
            tab.append(mark);
            tab.append(icon);
            press(tab, () -> showCategory(index));
            tabs.add(tab);
            // Before the first of Discord's categories, where anything comes before it
            if (i > 0 && sections.get(i).unicode() && !sections.get(i - 1).unicode()) rail.append(separator);
            rail.append(tab);
            Tooltip tip = Tooltip.attach(tab, sections.get(i).label())
                    .setSide(AnchoredPlacement.Side.RIGHT).setArrow(true).setGap(6f).ignoresPageZoom(true);
            tip.addClass(TIP_CLASS);
            tips.add(tip);
        }
    }

    /** The first {@code limit} of {@code remembered} this widget can draw: a pack's only while it is loaded. */
    private List<CgEmojiShortcodes.Match> drawable(List<String> remembered, int limit) {
        List<CgEmojiShortcodes.Match> out = new ArrayList<>();
        for (String emoji : remembered) {
            if (out.size() >= limit) break;
            if (emoji.startsWith("<")) {
                CgEmojiShortcodes.Match packed = host.drawsPackEmoji() ? PackShortcodes.of(emoji) : null;
                if (packed != null) out.add(packed);
            } else {
                String name = CgEmojiShortcodes.name(emoji);
                if (name != null) out.add(new CgEmojiShortcodes.Match(name, emoji));
            }
        }
        return out;
    }

    /** The sections again after a favourite or a pack changed, the category in view staying where it is. */
    private void refresh() {
        boolean browsing = shownQuery == null || shownQuery.isEmpty();
        String id = browsing && shownCategory >= 0 && shownCategory < sections.size()
                ? sections.get(shownCategory).id() : null;
        float into = id == null || grid.box() == null ? 0f : grid.box().scrollTop() - tops[headingRows[shownCategory]];
        readSections();
        rebuild();
        for (int i = 0; id != null && i < sections.size(); i++) {
            if (sections.get(i).id().equals(id)) jumpTo(tops[headingRows[i]] + into);
        }
    }

    @Override
    public Object getData(DataKey<?> key) {
        return key == UiDataKeys.EMOJI ? menuFor : null;
    }

    /** The emoji of the cell of {@code row} that {@code at} is in, or null off every cell. */
    @Nullable
    private static String emojiAt(RowElement row, UIElement at) {
        for (UIElement node = at; node != null && node != row; node = node.composedParent()) {
            for (int i = 0; i < COLUMNS; i++) {
                if (row.cells[i] == node) return row.shown[i] == null ? null : row.shown[i].emoji();
            }
        }
        return null;
    }

    /** Types {@code emoji} at the widget's caret and closes. */
    void pick(CgEmojiShortcodes.Match emoji) {
        int caret = host.caret();
        hide();
        host.replace(caret, caret, emoji.emoji());
        EmojiShortcodeTyping.count(emoji.emoji());
    }

    /** Scrolls the grid to category {@code index}'s heading, unfolding it and clearing a search first. */
    void showCategory(int index) {
        if (index < 0 || index >= sections.size()) return;
        if (!search.field().getText().isEmpty()) {
            search.field().setText("");
            refilter();
        }
        if (folded.remove(sections.get(index).id())) rebuild();
        // ITS HEADING AT THE TOP, AT ONCE, as Discord's jumps: scrollToIndex scrolls only as far as it must
        jumpTo(tops[headingRows[index]]);
    }

    /** Folds category {@code index}, or unfolds it. */
    void toggleCategory(int index) {
        if (index < 0 || index >= sections.size()) return;
        String id = sections.get(index).id();
        if (!folded.remove(id)) folded.add(id);
        rebuild();
    }

    /** The skin tone every picker types from now on: 0 for none, 1 (light) to 5 (dark). */
    void setTone(int chosen) {
        EmojiMemory.setSkinTone(chosen);
        toneButton.setText(handIn(EmojiMemory.skinTone()));
        rebuild();
    }

    /** The emoji listed, in order and in their default tone: what a search found, or every unfolded category's. */
    public List<CgEmojiShortcodes.Match> listed() {
        List<CgEmojiShortcodes.Match> out = new ArrayList<>();
        for (Row row : rows) out.addAll(row.cells());
        return out;
    }

    /** {@code emoji} in the chosen tone, or as it is where Discord has no such variant. */
    private static CgEmojiShortcodes.Match toned(CgEmojiShortcodes.Match emoji) {
        int tone = EmojiMemory.skinTone();
        // A pack's emoji, a token, has no tones: its name may be one of Discord's
        if (tone == 0 || emoji.emoji().startsWith("<")) return emoji;
        String name = emoji.name() + "_tone" + tone;
        String variant = CgEmojiShortcodes.emoji(name);
        return variant == null ? emoji : new CgEmojiShortcodes.Match(name, variant);
    }

    private static String handIn(int tone) {
        String hand = CgEmojiShortcodes.emoji(tone == 0 ? "clap" : "clap_tone" + tone);
        return hand == null ? "" : hand;
    }

    private String categoryClass(int index) {
        return "__category-" + sections.get(index).id() + "__";
    }

    private static UIElement part(String className) {
        UIElement element = new UIElement();
        element.addClass(className);
        return element;
    }

    /** A left press runs {@code action} and takes nothing else: focus stays in the search box. */
    private static void press(UIElement element, Runnable action) {
        element.setHitTest(true);
        element.onMouseDown.attachListener((target, event) -> {
            if (event.getButtonId() != CgMouseCodes.LEFT_BUTTON) return;
            event.preventDefault();
            action.run();
        }, false, true);
    }

    private void toggleTones() {
        if (tones == null) {
            tones = new Popover().restoresFocus(false);
            tones.setRetainsFocus(true);
            tones.events.getGroup(KeyboardEvent.Down.class)
                    .attachListener((element, event) -> typeIntoSearch(event), false, true);
            tones.setMode(Mode.AUTO);
            tones.addClass(TONES_CLASS);
            tones.setOffset(4f);
            for (int i = 0; i <= 5; i++) {
                int choice = i;
                UIText hand = new UIText(handIn(i));
                hand.addClass(TONE_CHOICE_CLASS);
                press(hand, () -> {
                    tones.hide();
                    setTone(choice);
                });
                tones.append(hand);
            }
        }
        if (tones.isOpen()) tones.hide();
        else tones.showFor(toneButton, toneButton);
    }

    /** Jumps, never eases: the box first, so a smooth scroll-behavior has nothing left to animate. */
    private void jumpTo(float top) {
        if (grid.box() != null) grid.box().setScroll(0f, top);
        grid.setScroll(0f, top);
    }

    private void refilter() {
        String query = search.field().getText().trim();
        if (query.startsWith(":")) query = query.substring(1);
        if (query.endsWith(":")) query = query.substring(0, query.length() - 1);
        if (query.equals(shownQuery)) return;
        shownQuery = query;
        rebuild();
        jumpTo(0f);
    }

    /** The rows for the query shown and the categories folded, and what hangs off them. */
    private void rebuild() {
        boolean browsing = shownQuery == null || shownQuery.isEmpty();
        List<Row> built = new ArrayList<>();
        if (browsing) {
            for (int i = 0; i < sections.size(); i++) {
                headingRows[i] = built.size();
                built.add(new Row(i, List.of()));
                if (!folded.contains(sections.get(i).id())) chunk(sections.get(i).emoji(), built);
            }
        } else {
            List<CgEmojiShortcodes.Match> found = new ArrayList<>();
            if (host.drawsPackEmoji()) found.addAll(PackShortcodes.matching(shownQuery));
            found.addAll(CgEmojiShortcodes.matching(shownQuery, 0));
            chunk(found, built);
        }
        // BEFORE the model changes: the grid asks for sizes as soon as it hears
        tops = new float[built.size() + 1];
        for (int i = 0; i < built.size(); i++) {
            tops[i + 1] = tops[i] + (built.get(i).heading() ? HEADING_HEIGHT : EMOJI_HEIGHT);
        }
        rows.setAll(built);

        shownCategory = -1;
        pinnedTop = Float.NaN;
        pinned.setDisplayed(browsing);
        CgEmojiShortcodes.Match first = null;
        for (Row row : built) {
            if (row.cells().isEmpty()) continue;
            first = toned(row.cells().get(0));
            break;
        }
        preview(first);
    }

    private static void chunk(List<CgEmojiShortcodes.Match> emoji, List<Row> into) {
        for (int at = 0; at < emoji.size(); at += COLUMNS) {
            into.add(new Row(-1, emoji.subList(at, Math.min(at + COLUMNS, emoji.size()))));
        }
    }

    private void preview(@Nullable CgEmojiShortcodes.Match emoji) {
        footer.setDisplayed(emoji != null);
        previewEmoji.setText(emoji == null ? "" : emoji.emoji());
        previewName.setText(emoji == null ? "" : ":" + emoji.name() + ":");
        CgEmojiTokens.Token token = emoji == null ? null : CgEmojiTokens.at(emoji.emoji(), 0);
        CgEmojiPack pack = token == null ? null : CgEmojiPacks.pack(token.emoji().namespace());
        previewFrom.setDisplayed(pack != null);
        previewPackFrame.setDisplayed(pack != null);
        if (pack != null) {
            previewPack.setText(pack.name());
            previewPackIcon.setText(pack.icon().token());
        }
    }

    /** The pinned heading and the rail's mark, from where the grid is scrolled to. */
    private void follow() {
        // A pack dropped in or taken away, or a favourite changed, while open
        if (host.drawsPackEmoji() && CgEmojiPacks.generation() != packs
                || EmojiMemory.favouritesRevision() != favouritesRevision) {
            refresh();
        }
        if (grid.box() == null || shownQuery == null || !shownQuery.isEmpty()) return;
        float top = grid.box().scrollTop();
        int current = 0;
        while (current + 1 < sections.size() && tops[headingRows[current + 1]] <= top + 0.5f) current++;
        if (current != shownCategory) {
            shownCategory = current;
            pinned.show(current);
            for (int i = 0; i < tabs.size(); i++) {
                if (i == current) tabs.get(i).addClass(SELECTED_CLASS);
                else tabs.get(i).removeClass(SELECTED_CLASS);
            }
            reveal(tabs.get(current));
        }
        // The next heading pushes the pinned one out, as a sticky heading's does
        float next = current + 1 < sections.size() ? tops[headingRows[current + 1]] - top : Float.MAX_VALUE;
        float offset = Math.min(0f, next - HEADING_HEIGHT);
        if (offset != pinnedTop) {
            pinnedTop = offset;
            pinned.layout(l -> l.top(offset));
        }
    }

    /** Scrolls the rail, which a squeezed picker leaves too short for every category, so {@code tab} shows. */
    private static void reveal(UIElement tab) {
        UIElement rail = tab.parentElement();
        Box view = rail == null ? null : rail.box(), box = tab.box();
        if (view == null || box == null) return;
        float top = box.y(), bottom = top + box.height(), scrolled = view.scrollTop();
        if (top < scrolled) rail.scrollTo(view.scrollLeft(), top);
        else if (bottom > scrolled + view.height()) rail.scrollTo(view.scrollLeft(), bottom - view.height());
    }

    /** A category's heading: its rail icon, its name and a chevron saying whether it is folded. */
    private final class HeadingBar extends UIElement {
        private final UIElement icon = part(ICON_CLASS);
        private final UIText name = new UIText("");
        private final UIElement chevron = part(CHEVRON_CLASS);
        private final UIText picture = new UIText("");
        /** The class naming the category shown, which a rebuild of the sections would not give back by index. */
        @Nullable
        private String categoryName;

        HeadingBar() {
            addClass(HEADING_BAR_CLASS);
            name.addClass(HEADING_CLASS);
            picture.addClass(PACK_ICON_CLASS);
            icon.append(picture);
            append(icon);
            append(name);
            append(chevron);
        }

        void show(int shown) {
            if (categoryName != null) removeClass(categoryName);
            categoryName = categoryClass(shown);
            addClass(categoryName);
            Section section = sections.get(shown);
            name.setText(section.label());
            picture.setText(section.icon() == null ? "" : section.icon());
            picture.setDisplayed(section.icon() != null);
            icon.toggleClass(PACK_FRAME_CLASS, section.icon() != null);
            if (folded.contains(section.id())) addClass(FOLDED_CLASS);
            else removeClass(FOLDED_CLASS);
        }
    }

    /** Rows of two heights, from {@link #tops}. */
    private final class RowSizes implements ItemSizeStrategy {
        @Override
        public float sizeOf(int index) {
            return index >= 0 && index + 1 < tops.length ? tops[index + 1] - tops[index] : EMOJI_HEIGHT;
        }

        @Override
        public float totalSize(int count) {
            return offsetOf(count);
        }

        @Override
        public float offsetOf(int index) {
            return tops[Math.max(0, Math.min(tops.length - 1, index))];
        }

        @Override
        public int indexAt(float offset, int count) {
            int found = Arrays.binarySearch(tops, offset);
            int index = found >= 0 ? found : -found - 2;
            return Math.max(0, Math.min(count - 1, index));
        }
    }

    /** A grid row's element: its heading and its cells, remembering what they show now. */
    private final class RowElement extends UIElement {
        final HeadingBar heading = new HeadingBar();
        final UIText[] cells = new UIText[COLUMNS];
        final CgEmojiShortcodes.Match[] shown = new CgEmojiShortcodes.Match[COLUMNS];
        int category = -1;
    }

    private final class RowRenderer implements ListRenderer<Row> {

        @Override
        public UIElement createTemplate() {
            RowElement row = new RowElement();
            row.addClass(ROW_CLASS);
            // ONCE, reading the row's current contents at press time: a template shows a different row each bind
            press(row.heading, () -> toggleCategory(row.category));
            row.append(row.heading);
            for (int column = 0; column < COLUMNS; column++) {
                int at = column;
                UIText cell = new UIText("");
                cell.addClass(CELL_CLASS);
                press(cell, () -> {
                    if (row.shown[at] != null) pick(row.shown[at]);
                });
                cell.onMouseEnter.attachListener((element, event) -> {
                    if (row.shown[at] == null) return;
                    preview(row.shown[at]);
                    search.setPlaceholder(":" + row.shown[at].name() + ":");
                }, false, true);
                cell.onMouseLeave.attachListener((element, event) -> search.setPlaceholder(PLACEHOLDER), false, true);
                row.cells[column] = cell;
                row.append(cell);
            }
            // ON THE ROW, inside the grid's shadow tree: from outside it, a press is only ever the grid's
            ContextMenu.attach(row, Commands.process(), target -> {
                menuFor = emojiAt(row, target);
                return menuFor == null ? null : CELL_MENU;
            });
            return row;
        }

        @Override
        public void bind(Row item, int index, UIElement template) {
            RowElement row = (RowElement) template;
            row.category = item.category();
            if (item.heading()) {
                row.addClass(HEADING_ROW_CLASS);
                row.heading.show(item.category());
            } else {
                row.removeClass(HEADING_ROW_CLASS);
            }
            for (int column = 0; column < COLUMNS; column++) {
                CgEmojiShortcodes.Match emoji = column < item.cells().size() ? toned(item.cells().get(column)) : null;
                row.shown[column] = emoji;
                row.cells[column].setText(emoji == null ? "" : emoji.emoji());
                // A short row's spare cells keep their space but are no entry: no hover, no press
                row.cells[column].setHitTest(emoji != null);
            }
        }

        @Override
        public void unbind(UIElement template) {
            Arrays.fill(((RowElement) template).shown, null);
        }
    }
}
