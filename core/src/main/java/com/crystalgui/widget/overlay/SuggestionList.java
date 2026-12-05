package com.crystalgui.widget.overlay;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgui.ui.dom.ChildList;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.scroll.ScrollerView;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A list of suggestions under a text field, driven from the field's keys while the caret stays in it: Up and Down
 * choose, Enter (and Tab, where asked) takes the choice, Escape closes. A press on a row takes it too.
 *
 * <pre>{@code
 * SuggestionList<String> list = new SuggestionList<>(field, new Popover(), name -> new UIText(name), this::accept);
 * list.popover().addClass("my-suggestions");
 * field.claimKeys((key, typed, modifiers) -> list.claims(key));
 * field.onKeyDown.attachListener((element, event) -> {
 *     if (list.handle(event.getKeyCode())) { event.stopPropagation(); event.preventDefault(); }
 * }, false, true);
 *
 * list.show(matchesFor(field.getText()));      // after each keystroke; an empty list closes it
 * }</pre>
 *
 * <p>Groups draw a divider between them, never above the first or after the last:</p>
 *
 * <pre>{@code
 * list.show(List.of(bundled, installed));
 * }</pre>
 *
 * <ul>
 *   <li>The popover is the caller's, so its mode, focus restore and classes are too: an auto popover closes on a
 *       press outside, a manual one only when told.</li>
 *   <li>Rows are kept by item, so a keystroke that narrows the list rebuilds none it still shows; items must be
 *       distinct.</li>
 *   <li>A press in the list, on its scrollbar too, never takes focus from the field.</li>
 *   <li>The active row carries {@link #ACTIVE_CLASS}; with {@link #firstActive} the first row starts active, so Enter
 *       takes it at once.</li>
 * </ul>
 */
public final class SuggestionList<T> {

    /** On the row the arrows have chosen. */
    public static final String ACTIVE_CLASS = "__active__";

    /** On the divider between two groups. */
    public static final String SEPARATOR_CLASS = "__suggestion-separator__";

    /** On the popover's scroller, which shrinks when the popover is fitted to the room beside its field. */
    public static final String SCROLLER_CLASS = "__suggestion-scroller__";

    /** On the column the rows are in, inside the popover's scroller: where a sheet spaces them. */
    public static final String ROWS_CLASS = "__suggestion-rows__";

    private record Divider(int afterGroup) {
    }

    private final UIElement anchor;
    @Nullable
    private Supplier<float[]> point;
    private final Popover popover;
    private final Function<T, UIElement> rowFor;
    private final Consumer<T> accept;
    private final ScrollerView scroller;
    private final ChildList.Keyed<Object, UIElement> rows;
    private final List<T> listed = new ArrayList<>();
    private int active = -1;
    private boolean firstActive;
    private boolean tabAccepts;

    /**
     * @param anchor  what the list opens under and is invoked by: a text field, or an editor with {@link #at}
     * @param popover appended by the caller where it wants it, or attached beside the anchor when first shown
     * @param rowFor  makes the row for an item; the list adds the press that takes it
     * @param accept  takes an item: called by Enter, Tab where asked, and a press on its row. The list closes first
     */
    public SuggestionList(UIElement anchor, Popover popover, Function<T, UIElement> rowFor, Consumer<T> accept) {
        this.anchor = anchor;
        this.popover = popover;
        this.rowFor = rowFor;
        this.accept = accept;
        // THE LIST SCROLLS, however long the offer: a machine's installed families run to hundreds.
        scroller = new ScrollerView();
        scroller.addClass(SCROLLER_CLASS);
        // THE CARET STAYS IN THE FIELD, whose blur closes the list: a scroller takes focus on a press, its bars included
        scroller.setFocusPolicy(FocusPolicy.NONE);
        // NEVER OVER ITS FIELD: a list taller than the room either side shrinks to the roomier one and scrolls.
        popover.fitsRoom(true);
        popover.setRetainsFocus(true);   // and a press on its scenery
        UIElement container = new UIElement();
        container.addClass(ROWS_CLASS);
        scroller.append(container);
        popover.append(scroller);
        rows = new ChildList.Keyed<>(container, this::row);
        // A WHEEL OVER THE LIST NEVER SCROLLS WHAT IS UNDER IT. The scroller's overscroll-behavior keeps one at a long
        // list's end, but a list too short to scroll passes it on, as CSS has it: the popover takes what is left.
        popover.onMouseScroll.attachListener((element, event) -> {
            event.preventDefault();
            event.stopPropagation();
        }, false, true);
    }

    /** The first row starts active, so Enter takes it without an arrow first. */
    public SuggestionList<T> firstActive(boolean firstActive) {
        this.firstActive = firstActive;
        return this;
    }

    /** Tab takes the active row too, as Enter does. */
    public SuggestionList<T> tabAccepts(boolean tabAccepts) {
        this.tabAccepts = tabAccepts;
        return this;
    }

    /**
     * Opens at a point instead of under the anchor, such as under the word being completed in an editor, and follows it:
     * {@code point} gives {@code {x, y}} in the document's pixels. A null supplier, or one with nothing to give when the
     * list opens, goes back to the anchor. Read when the list opens.
     *
     * <pre>{@code
     * list.at(() -> host.pointFor(start)).show(matches);
     * }</pre>
     */
    public SuggestionList<T> at(@Nullable Supplier<float[]> point) {
        this.point = point;
        return this;
    }

    public Popover popover() {
        return popover;
    }

    /** What is listed, in order, dividers left out. */
    public List<T> items() {
        return List.copyOf(listed);
    }

    /** The row the arrows have chosen, or null. */
    @Nullable
    public T active() {
        return active >= 0 && active < listed.size() ? listed.get(active) : null;
    }

    public boolean isOpen() {
        return popover.isOpen();
    }

    public void hide() {
        popover.hide();
        toTop();
    }

    /** Lists {@code items}, opening under the field; nothing to list closes it. */
    public void show(List<T> items) {
        showGroups(List.of(items));
    }

    /** Lists each group in turn, a divider between two that both have items. */
    public void showGroups(List<? extends List<T>> groups) {
        listed.clear();
        List<Object> keys = new ArrayList<>();
        for (int g = 0; g < groups.size(); g++) {
            if (groups.get(g).isEmpty()) continue;
            if (!listed.isEmpty()) keys.add(new Divider(g));
            keys.addAll(groups.get(g));
            listed.addAll(groups.get(g));
        }
        rows.show(keys);
        active = -1;
        setActive(firstActive && !listed.isEmpty() ? 0 : -1);
        if (listed.isEmpty()) {
            popover.hide();
        } else if (!popover.isOpen() && anchor.document() != null) {
            // EVERY OPEN STARTS AT THE TOP, never where the last list was left
            toTop();
            if (point == null || point.get() == null) {
                popover.showFor(anchor, anchor);
            } else {
                popover.attachIfNeeded(anchor);
                popover.showAt(point, anchor);
            }
        }
    }

    /** Whether the list takes {@code key} from the field now: the arrows and Enter while it lists, Escape while open. */
    public boolean claims(int key) {
        boolean open = popover.isOpen() && !listed.isEmpty();
        return switch (key) {
            case CgKeyCodes.KEY_DOWN, CgKeyCodes.KEY_UP -> open;
            case CgKeyCodes.KEY_ESCAPE -> popover.isOpen();
            case CgKeyCodes.KEY_RETURN, CgKeyCodes.KEY_NUMPADENTER -> open && active >= 0;
            case CgKeyCodes.KEY_TAB -> tabAccepts && open && active >= 0;
            default -> false;
        };
    }

    /** Acts on {@code key} if {@link #claims} takes it; false, doing nothing, when it does not. */
    public boolean handle(int key) {
        if (!claims(key)) return false;
        switch (key) {
            case CgKeyCodes.KEY_DOWN -> setActive((active + 1) % listed.size());
            case CgKeyCodes.KEY_UP -> setActive(active <= 0 ? listed.size() - 1 : active - 1);
            case CgKeyCodes.KEY_ESCAPE -> popover.hide();
            default -> take(listed.get(active));
        }
        return true;
    }

    private void take(T item) {
        popover.hide();
        accept.accept(item);
    }

    @SuppressWarnings("unchecked")
    private UIElement row(Object key) {
        if (key instanceof Divider) {
            UIElement divider = new UIElement();
            divider.addClass(SEPARATOR_CLASS);
            return divider;
        }
        T item = (T) key;
        UIElement row = rowFor.apply(item);
        row.setHitTest(true);
        row.onMouseDown.attachListener((element, event) -> {
            take(item);
            event.preventDefault();
        }, false, true);
        return row;
    }

    /** Jumps, never eases: the box first, so a smooth scroll-behavior has nothing left to animate. */
    private void toTop() {
        if (scroller.box() != null) scroller.box().setScroll(0f, 0f);
        scroller.setScroll(0f, 0f);
    }

    private void setActive(int index) {
        T was = active();
        active = index;
        T now = active();
        if (was != null && rows.get(was) != null) rows.get(was).removeClass(ACTIVE_CLASS);
        UIElement row = now == null ? null : rows.get(now);
        if (row == null) return;
        row.addClass(ACTIVE_CLASS);
        // THE ARROWS KEEP THE CHOICE IN VIEW, as any list scrolls to its focused row.
        if (row.box() != null) row.box().scrollIntoView();
    }
}
