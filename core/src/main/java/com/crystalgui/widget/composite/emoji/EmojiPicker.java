package com.crystalgui.widget.composite.emoji;

import com.crystalgui.ui.event.KeyboardEvent;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.api.font.CgEmojiShortcodes;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.core.property.ObservableList;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.collection.list.ListRenderer;
import com.crystalgui.widget.collection.list.ListView;
import com.crystalgui.widget.composite.SearchField;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.widget.text.UIText;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Every emoji, browsed as in Discord's picker: a search box, a tab per category, and a grid of Discord's emoji in its
 * order, category by category. A press on one types it where the caret is, and closes the picker.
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
 *   <li>Typing in its search box ranks matches as the shortcode list does; Enter takes the first.</li>
 *   <li>Focus moves into the search box, and goes back to the widget when the picker closes.</li>
 *   <li>Only the rows in view exist: about two hundred rows of nine, recycled as the grid scrolls.</li>
 * </ul>
 */
public final class EmojiPicker extends Popover {

    /** On the picker. */
    public static final String PICKER_CLASS = "__emoji-picker__";
    /** On the row of category tabs, and on each tab: its category's first emoji. */
    public static final String TABS_CLASS = "__emoji-picker-tabs__";
    public static final String TAB_CLASS = "__emoji-picker-tab__";
    /** On the grid, each of its rows, a category's heading row ({@link #HEADING_ROW_CLASS} beside the row class) and each cell. */
    public static final String GRID_CLASS = "__emoji-picker-grid__";
    public static final String ROW_CLASS = "__emoji-picker-row__";
    public static final String HEADING_ROW_CLASS = "__emoji-picker-heading-row__";
    public static final String HEADING_CLASS = "__emoji-picker-heading__";
    public static final String CELL_CLASS = "__emoji-picker-cell__";
    /** On the footer naming the emoji under the pointer. */
    public static final String PREVIEW_CLASS = "__emoji-picker-preview__";

    /** Emoji in a grid row. */
    public static final int COLUMNS = 9;

    /** One grid row's height: a heading's and a row of emoji's alike, so the grid can recycle either as the other. */
    private static final float ROW_HEIGHT = 40f;

    /** Discord's labels for its category ids. */
    private static final Map<String, String> LABELS = Map.of(
            "people", "People", "nature", "Nature", "food", "Food", "activity", "Activities",
            "travel", "Travel", "objects", "Objects", "symbols", "Symbols", "flags", "Flags");

    /** A grid row: a category's heading, or up to {@link #COLUMNS} emoji. */
    private record Row(@Nullable String heading, List<CgEmojiShortcodes.Match> cells) {
    }

    private final EmojiShortcodeTyping.Host host;
    private final SearchField search = new SearchField();
    private final ObservableList<Row> rows = new ObservableList<>();
    private final ListView<Row> grid = new ListView<>(rows);
    private final UIText preview = new UIText("");
    /** The grid row each category's heading is at, while no search narrows it. */
    private final List<Integer> headingRows = new ArrayList<>();
    /** The query the grid shows, so the search box's late signal for an unchanged query leaves the scroll alone. */
    @Nullable
    private String shownQuery;
    /** The browsing rows, built once: the categories never change. */
    @Nullable
    private List<Row> browsing;

    public EmojiPicker(EmojiShortcodeTyping.Host host) {
        this.host = host;
        addClass(PICKER_CLASS);
        setMode(Mode.AUTO);
        setOffset(1f);
        fitsRoom(true);

        search.setPlaceholder("Find the perfect emoji");
        search.field().setEmojiShortcodes(false);
        search.onQueryChanged.connect(this::refilter);
        search.field().onSubmit.connect(query -> {
            Row first = rows.size() == 0 ? null : firstEmojiRow();
            if (first != null) pick(first.cells().get(0));
        });
        appendStructural(search);

        UIElement tabs = new UIElement();
        tabs.addClass(TABS_CLASS);
        List<CgEmojiShortcodes.Category> categories = CgEmojiShortcodes.categories();
        for (int i = 0; i < categories.size(); i++) {
            CgEmojiShortcodes.Category category = categories.get(i);
            if (category.emoji().isEmpty()) continue;
            int index = i;
            UIText tab = new UIText(category.emoji().get(0).emoji());
            tab.addClass(TAB_CLASS);
            tab.setHitTest(true);
            tab.onMouseDown.attachListener((element, event) -> {
                if (event.getButtonId() != CgMouseCodes.LEFT_BUTTON) return;
                event.preventDefault();
                showCategory(index);
            }, false, true);
            tabs.append(tab);
        }
        appendStructural(tabs);

        grid.addClass(GRID_CLASS);
        grid.setItemHeight(ROW_HEIGHT);
        grid.setRenderer(new RowRenderer());
        appendStructural(grid);

        preview.addClass(PREVIEW_CLASS);
        appendStructural(preview);

        // ESCAPE CLOSES IT HERE, before it bubbles on: attached beside an editor, the editor's own keys took it first
        events.getGroup(KeyboardEvent.Down.class).attachListener((element, event) -> {
            if (event.getKeyCode() != CgKeyCodes.KEY_ESCAPE || !isOpen()) return;
            hide();
            event.preventDefault();
            event.stopPropagation();
        }, false, true);
    }

    /** Opens under the widget, or under its caret where the widget says so, with focus in the search box and every emoji listed. */
    public void openPicker() {
        if (isOpen()) return;
        UIElement anchor = host.element();
        if (anchor.document() == null) return;
        search.field().setText("");
        refilter();
        float[] point = host.pointFor(host.caret());
        // OPENED FOR THE WIDGET, so a popover the widget is in stays open under it. A press back in the widget is
        // spared by light dismiss for that reason, so the widget closes its picker itself, as Discord's does.
        if (point == null) {
            showFor(anchor, anchor);
        } else {
            attachIfNeeded(anchor);
            showAt(point[0], point[1], anchor);
        }
        jumpTo(0f);
        anchor.document().focus().requestFocus(search.field());
    }

    /** Types {@code emoji} at the widget's caret and closes. */
    void pick(CgEmojiShortcodes.Match emoji) {
        int caret = host.caret();
        hide();
        host.replace(caret, caret, emoji.emoji());
    }

    /** Scrolls the grid to category {@code index}'s heading, clearing a search first. */
    void showCategory(int index) {
        if (!search.field().getText().isEmpty()) {
            search.field().setText("");
            refilter();
        }
        // ITS HEADING AT THE TOP, AT ONCE, as Discord's tabs jump: scrollToIndex scrolls only as far as it must
        if (index >= 0 && index < headingRows.size()) jumpTo(headingRows.get(index) * ROW_HEIGHT);
    }

    /** Jumps, never eases: the box first, so a smooth scroll-behavior has nothing left to animate. */
    private void jumpTo(float top) {
        if (grid.box() != null) grid.box().setScroll(0f, top);
        grid.setScroll(0f, top);
    }

    /** The emoji listed, in order: what a search found, or every category's. For tests and keyboard work. */
    public List<CgEmojiShortcodes.Match> listed() {
        List<CgEmojiShortcodes.Match> out = new ArrayList<>();
        for (Row row : rows) out.addAll(row.cells());
        return out;
    }

    private void refilter() {
        String query = search.field().getText().trim();
        if (query.startsWith(":")) query = query.substring(1);
        if (query.endsWith(":")) query = query.substring(0, query.length() - 1);
        if (query.equals(shownQuery)) return;
        shownQuery = query;
        if (query.isEmpty()) {
            rows.setAll(browsing());
        } else {
            List<Row> found = new ArrayList<>();
            chunk(CgEmojiShortcodes.matching(query, 0), found);
            rows.setAll(found);
        }
        preview.setText("");
    }

    private List<Row> browsing() {
        if (browsing == null) {
            List<Row> built = new ArrayList<>();
            for (CgEmojiShortcodes.Category category : CgEmojiShortcodes.categories()) {
                headingRows.add(built.size());
                built.add(new Row(LABELS.getOrDefault(category.name(), category.name()), List.of()));
                chunk(category.emoji(), built);
            }
            browsing = List.copyOf(built);
        }
        return browsing;
    }

    private static void chunk(List<CgEmojiShortcodes.Match> emoji, List<Row> into) {
        for (int at = 0; at < emoji.size(); at += COLUMNS) {
            into.add(new Row(null, emoji.subList(at, Math.min(at + COLUMNS, emoji.size()))));
        }
    }

    @Nullable
    private Row firstEmojiRow() {
        for (Row row : rows) {
            if (!row.cells().isEmpty()) return row;
        }
        return null;
    }

    /** A grid row's element: its heading and its cells, each cell remembering the emoji it shows now. */
    private static final class RowElement extends UIElement {
        final CgEmojiShortcodes.Match[] shown = new CgEmojiShortcodes.Match[COLUMNS];
    }

    private final class RowRenderer implements ListRenderer<Row> {

        @Override
        public UIElement createTemplate() {
            RowElement row = new RowElement();
            row.addClass(ROW_CLASS);
            UIText heading = new UIText("");
            heading.addClass(HEADING_CLASS);
            row.append(heading);
            for (int column = 0; column < COLUMNS; column++) {
                int at = column;
                UIText cell = new UIText("");
                cell.addClass(CELL_CLASS);
                cell.setHitTest(true);
                // ONCE, reading the row's current emoji at press time: a template shows a different row each bind
                cell.onMouseDown.attachListener((element, event) -> {
                    if (event.getButtonId() != CgMouseCodes.LEFT_BUTTON || row.shown[at] == null) return;
                    event.preventDefault();
                    pick(row.shown[at]);
                }, false, true);
                cell.onMouseEnter.attachListener((element, event) -> {
                    if (row.shown[at] != null) preview.setText(":" + row.shown[at].name() + ":");
                }, false, true);
                row.append(cell);
            }
            return row;
        }

        @Override
        public void bind(Row item, int index, UIElement template) {
            RowElement row = (RowElement) template;
            List<UIElement> parts = row.children();
            boolean heading = item.heading() != null;
            if (heading) row.addClass(HEADING_ROW_CLASS);
            else row.removeClass(HEADING_ROW_CLASS);
            ((UIText) parts.get(0)).setText(heading ? item.heading() : "");
            for (int column = 0; column < COLUMNS; column++) {
                CgEmojiShortcodes.Match emoji = column < item.cells().size() ? item.cells().get(column) : null;
                row.shown[column] = emoji;
                ((UIText) parts.get(column + 1)).setText(emoji == null ? "" : emoji.emoji());
            }
        }

        @Override
        public void unbind(UIElement template) {
            java.util.Arrays.fill(((RowElement) template).shown, null);
        }
    }
}
