package com.crystalgui.ui.service;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.ui.dom.UserSelects;
import com.crystalgui.core.command.ClipboardCommands;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.data.ClipboardActions;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.core.data.PageLink;
import com.crystalgui.core.data.ReadOnlyVec2f;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.html.element.HtmlTag;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.table.TableDisplay;
import com.crystalgui.style.property.visual.UserSelect;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.box.TextHit;
import com.crystalgui.ui.box.TextLine;
import com.crystalgui.ui.data.UiDataKeys;
import com.crystalgui.ui.dom.TextBlock;
import com.crystalgui.ui.dom.PageHtml;
import com.crystalgui.ui.dom.TextPlace;
import com.crystalgui.ui.dom.TextReader;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.CopyEvent;
import com.crystalgui.ui.event.KeyboardEvent;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.widget.overlay.Menu;
import com.crystalgui.widget.surface.EdgePan;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import dev.vfyjxf.taffy.style.TaffyFloat;
import dev.vfyjxf.taffy.style.TaffyPosition;
import org.joml.Vector2f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.LinkedHashSet;

/**
 * The one text selection of a document, as a browser has it: from one {@link TextPlace} to another. A press puts a
 * caret, a second takes the word and a third the paragraph; a drag goes on in the same units; Shift extends; Ctrl+C
 * copies.
 *
 * <pre>{@code
 * // Text is selectable where CSS says: a page's is; an app's is with .lore { user-select: text; }
 * document.selection().text();               // what Ctrl+C takes
 * document.selection().selectAll(panel);     // an element and what it holds
 * document.selection().set(from, to);
 * document.selection().clear();
 * document.selection().onChanged.connect(this::showQuoteButton);
 * // What is copied can be changed, or refused, by a listener on the page
 * page.events.getGroup(CopyEvent.class).connect(event -> event.setText(event.text() + "\n\nFrom the wiki"));
 * }</pre>
 *
 * <ul>
 *   <li>{@code user-select: contain} keeps a selection that starts in an element inside it; {@code all} takes the
 *       element whole; a press on {@code none} leaves the selection as it is.</li>
 *   <li>A press something else drags with (a scrollbar, a slider) selects nothing.</li>
 * </ul>
 */
public final class TextSelection {

    /** Either end moved, or there is no selection any more. */
    public final Signal.Action onChanged = new Signal.Action();

    private static final ContextMenu MENU = ContextMenu.builder()
            .item(ClipboardCommands.COPY).item(ClipboardCommands.SELECT_ALL);
    private static final ContextMenu PICTURE_MENU = ContextMenu.builder()
            .item(ClipboardCommands.COPY_IMAGE)
            .separator()
            .item(ClipboardCommands.COPY).item(ClipboardCommands.SELECT_ALL);
    private static final ContextMenu LINK_MENU = ContextMenu.builder()
            .item(ClipboardCommands.OPEN_LINK).item(ClipboardCommands.COPY_LINK)
            .separator()
            .item(ClipboardCommands.COPY).item(ClipboardCommands.SELECT_ALL);

    /** How far a press may wander and still be a click. */
    private static final float STILL_PX = 2f;

    private enum Unit { CHARACTER, WORD, PARAGRAPH }

    /** How far one {@link #modify} takes the far end, as CSSOM's {@code Selection.modify} names them. */
    public enum Granularity { CHARACTER, WORD, LINE, LINE_BOUNDARY, PARAGRAPH, DOCUMENT }

    /** The column a run of moves up and down keeps to, and NaN between runs. */
    private float column = Float.NaN;

    private final UIDocument document;
    @Nullable
    private TextPlace anchor, focus;
    /** What the press that began it took, which a drag never gives back: a word without its spaces. */
    private TextPlace[] pressed;
    private Unit unit = Unit.CHARACTER;
    /** How each end stood when it was set, to follow it through a change of the page. */
    private End anchorWas, focusWas;
    private boolean changing;
    /** What currently draws a part of it. */
    private final Set<SelectableText> shown = new LinkedHashSet<>();
    private Set<UIElement> pictures = new HashSet<>();
    /** The ends of what {@link #shown} draws, in order, or null where all of it must be marked again. */
    private TextPlace drawnStart, drawnEnd;

    public TextSelection(UIDocument document) {
        this.document = document;
        ClipboardCommands.register();
        document.keymap().bind("Mod+C", ClipboardCommands.COPY);
        document.addDataProvider(key -> key == UiDataKeys.CLIPBOARD && anchor != null ? clipboard : null);
        document.addDataProvider(key -> key == UiDataKeys.LINK ? menuLink : null);
        document.addDataProvider(key -> key == UiDataKeys.PICTURE_ADDRESS ? menuPicture : null);
        ContextMenu.attach(document, Commands.process(), this::menuFor);
        document.addStructureListener(where -> pageChanged());
        // What is drawn is kept, and the focus moving turns it grey or back
        document.focus().onDidChangeFocus.connect(focused -> coloursChanged());
        document.events.getGroup(KeyboardEvent.Down.class).attachListener((element, event) -> {
            if (!event.isDefaultPrevented() && key(event.getKeyCode(), event.getModifiers())) event.preventDefault();
        }, false, true);
    }

    /** The link the open menu is about. */
    @Nullable
    private PageLink menuLink;
    /** The address of the picture the open menu is about. */
    @Nullable
    private String menuPicture;

    /** The menu of a right press over selectable text, or a page; null elsewhere, and on a field, which has its own. */
    @Nullable
    private ContextMenu menuFor(UIElement target) {
        // A listener on the document is told the shadow host, and the menu is about what is under the pointer
        ReadOnlyVec2f pointer = document.input().pointer();
        Box hit = pointer == null || document.box() == null ? null : document.box().hitTest(pointer.x(), pointer.y());
        UIElement under = hit == null ? target : hit.node();
        if (UserSelects.used(under) == UserSelect.NONE) return null;
        menuLink = null;
        menuPicture = null;
        for (UIElement at = under; at != null; at = at.composedParent()) {
            if (at.consumesTextInput()) return null;
            if (menuLink == null && at instanceof DataProvider data) menuLink = (PageLink) data.getData(UiDataKeys.LINK);
            if (menuPicture == null && at instanceof DataProvider data) menuPicture = (String) data.getData(UiDataKeys.PICTURE_ADDRESS);
        }
        UIElement page = scopeOf(under);
        if (!(under instanceof TextPlace.Text) && page == document) return null;
        // So Select All means the page under the pointer
        if (anchor == null || !anchor.node().isConnected() || scopeOf(anchor.node()) != page) {
            TextPlace here = TextPlace.of(under, 0);
            set(here, here);
        }
        if (menuLink != null) return LINK_MENU;
        return menuPicture != null ? PICTURE_MENU : MENU;
    }

    /** Shift with the arrows, Home and End, and Ctrl+A, once nothing under the focus has taken them. */
    private boolean key(int key, int held) {
        // A selection is the keys' only while the focus is nowhere, or around or inside the text it is in
        UIElement focused = document.focus().focused();
        if (anchor == null || !anchor.node().isConnected() || focused != null && !holds(focused, anchor.node())
                && !holds(scopeOf(anchor.node()), focused)) {
            return false;
        }
        boolean ctrl = CgModifiers.hasCtrl(held);
        if (ctrl && !CgModifiers.hasShift(held) && key == CgKeyCodes.KEY_A) {
            selectPage();
            return true;
        }
        if (!CgModifiers.hasShift(held) || CgModifiers.hasAlt(held)) return false;
        switch (key) {
            case CgKeyCodes.KEY_LEFT -> modify(false, ctrl ? Granularity.WORD : Granularity.CHARACTER);
            case CgKeyCodes.KEY_RIGHT -> modify(true, ctrl ? Granularity.WORD : Granularity.CHARACTER);
            case CgKeyCodes.KEY_UP -> modify(false, ctrl ? Granularity.PARAGRAPH : Granularity.LINE);
            case CgKeyCodes.KEY_DOWN -> modify(true, ctrl ? Granularity.PARAGRAPH : Granularity.LINE);
            case CgKeyCodes.KEY_HOME -> modify(false, ctrl ? Granularity.DOCUMENT : Granularity.LINE_BOUNDARY);
            case CgKeyCodes.KEY_END -> modify(true, ctrl ? Granularity.DOCUMENT : Granularity.LINE_BOUNDARY);
            default -> {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether the focus has moved away from what is selected, which is then drawn grey: it is neither around the text
     * nor inside what bounds it. A press that gave the focus to nothing has not moved it, and nor has a menu.
     *
     * <pre>{@code
     * String token = document.selection().isUnfocused() ? "--selection-inactive-bg" : "--text-selection-bg";
     * }</pre>
     */
    public boolean isUnfocused() {
        UIElement focused = document.focus().focused();
        if (focused == null || anchor == null || !anchor.node().isConnected()) return false;
        for (UIElement at = focused; at != null; at = at.composedParent()) {
            if (at instanceof Menu) return false;
        }
        UIElement bounds = scopeOf(anchor.node());
        return !holds(focused, anchor.node()) && (bounds == document || !holds(bounds, focused));
    }

    private static boolean holds(UIElement outer, UIElement inner) {
        for (UIElement at = inner; at != null; at = at.composedParent()) {
            if (at == outer) return true;
        }
        return false;
    }

    /**
     * Moves the far end of the selection, as Shift with a key does; nothing with nothing selected.
     *
     * <pre>{@code
     * document.selection().modify(true, TextSelection.Granularity.WORD);   // Ctrl+Shift+Right
     * }</pre>
     */
    public void modify(boolean forward, Granularity by) {
        // Shrunk to a caret, it stays one: Chrome moves a range alone where text can't be edited
        if (text().isEmpty()) return;
        SelectionMoves moves = new SelectionMoves(scopeOf(anchor.node()));
        float kept = column;
        boolean upDown = by == Granularity.LINE || by == Granularity.PARAGRAPH;
        if (upDown && Float.isNaN(kept)) kept = moves.across(focus);
        TextPlace to = switch (by) {
            case CHARACTER -> moves.character(focus, forward);
            case WORD -> moves.word(focus, forward);
            case LINE -> moves.vertical(focus, forward, kept);
            case LINE_BOUNDARY -> moves.lineEdge(focus, forward);
            case PARAGRAPH -> moves.paragraph(focus, forward, kept);
            case DOCUMENT -> moves.edge(forward);
        };
        if (to == null) return;
        set(anchor, to);
        if (upDown) column = kept;
        Box box = to.node().box();
        if (box != null) box.scrollIntoView();
    }

    /** Selects all of the page the selection is in: what keeps it, or the document. */
    public void selectPage() {
        if (anchor != null && anchor.node().isConnected()) selectAll(scopeOf(anchor.node()));
    }

    /** A press, once it is dispatched: what drags with it has said so by now. */
    void press(MouseEvent.Down event) {
        if (event.getButtonId() != CgMouseCodes.LEFT_BUTTON || event.isDefaultPrevented()
                || document.input().mode(Drag.class) != null) {
            return;
        }
        float x = event.getPosition().x(), y = event.getPosition().y();
        Box hit = document.box() == null ? null : document.box().hitTest(x, y);
        // A listener may have removed what was pressed, and no layout has run since to take its box away
        if (hit == null || hit.node().document() == null || control(hit.node())) return;
        if (UserSelects.used(hit.node()) == UserSelect.NONE) {
            // An app's empty space drops the selection. A `none` of an element's own keeps it, and so does a menu
            if (UserSelects.editable(hit.node()) != UserSelect.NONE && !inTopLayer(hit.node())) clear();
            return;
        }
        UIElement within = scopeOf(hit.node());
        TextPlace at = placeAt(within, x, y);
        if (at == null) {
            clear();
            return;
        }
        int held = document.input().modifiers();
        if (!begin(hit.node(), at, event.getDetail(), CgModifiers.hasShift(held), CgModifiers.hasAlt(held))) return;
        UIElement source = hit.node();
        boolean[] moved = {false};
        // Until it has moved a little it's a click, which whatever the text is in may be waiting for
        Drag drag = Drag.start(source, x, y, CgMouseCodes.LEFT_BUTTON, null, STILL_PX, (toX, toY, startX, startY, dx, dy) -> {
            Box box = source.box();
            moved[0] |= Math.abs(dx) + Math.abs(dy) > STILL_PX;
            // A word or a paragraph stays as taken until the pointer leaves where it was pressed
            if (box == null || unit != Unit.CHARACTER && !moved[0]) return;
            // A drag answers in the source's own space
            Vector2f to = Transform2D.apply(box.localToWorld(), toX, toY);
            TextPlace there = placeAt(within, to.x(), to.y());
            if (there != null) extend(there);
        });
        document.scheduler().every(source, (delta, self) -> {
            if (document.input().mode(Drag.class) != drag) self.disconnect();
            else if (moved[0]) scrollAtEdges(source, within, delta * 30f);
        });
    }

    /** Held near the edge of what scrolls, or past it, a drag scrolls it and takes what comes into view. */
    private void scrollAtEdges(UIElement source, UIElement within, float share) {
        ReadOnlyVec2f pointer = document.input().pointer();
        if (pointer == null) return;
        for (Box box = source.box(); box != null; box = box.placedIn()) {
            if (!box.isScrollContainer() || !box.allowsUserScrolling()) continue;
            Vector2f local = box.node().toLocal(pointer.x(), pointer.y());
            float[] step = EdgePan.step(local.x, local.y, box.width(), box.height(), EdgePan.BAND);
            float left = Math.max(box.minScrollLeft(), Math.min(box.scrollLeft() - step[0] * share, box.maxScrollLeft()));
            float top = Math.max(0f, Math.min(box.scrollTop() - step[1] * share, box.maxScrollTop()));
            if (left == box.scrollLeft() && top == box.scrollTop()) continue;
            box.setScroll(left, top);
            TextPlace there = placeAt(within, pointer.x(), pointer.y());
            if (there != null) extend(there);
            return;
        }
    }

    /**
     * What a press on {@code on} does, {@code at} being the text nearest it: {@code clicks} of them in a row,
     * {@code shift} extending what there is. False where a browser starts nothing there, and a drag from it selects
     * nothing.
     */
    public boolean begin(UIElement on, TextPlace at, int clicks, boolean shift, boolean alt) {
        UserSelect used = UserSelects.used(at.node());
        // A press on a link is the link's, to follow or to drag; Alt selects its words
        // A link or a picture is dragged, not selected across
        if (used == UserSelect.NONE || !alt && (link(on) != null || picture(on))) return false;
        if (shift && anchor != null) {
            unit = Unit.CHARACTER;
            pressed = new TextPlace[] {anchor, anchor};
            extend(at);
            return true;
        }
        unit = clicks >= 3 ? Unit.PARAGRAPH : clicks == 2 ? Unit.WORD : Unit.CHARACTER;
        TextPlace[] taken = unit(at, true);
        pressed = unit(at, false);
        set(taken[0], taken[1]);
        return true;
    }

    /** A drag to {@code at}, after {@link #begin}: in the units it began with, never less than it began with. */
    public void extend(TextPlace at) {
        // What is taken whole stays as taken, as in Chrome
        if (pressed == null || all(pressed[0].node()) != null) return;
        TextPlace[] there = unit(at, false);
        if (there[0].compareTo(pressed[0]) >= 0) {
            set(pressed[0], there[1].compareTo(pressed[1]) >= 0 ? there[1] : pressed[1]);
        } else {
            set(pressed[1], there[0]);
        }
    }

    /** The two ends of what a press at {@code at} takes in the current unit. */
    private TextPlace[] unit(TextPlace at, boolean spaces) {
        UIElement whole = all(at.node());
        if (whole != null) {
            return new TextPlace[] {TextPlace.of(whole, 0), TextPlace.of(whole, whole.composedChildren().size())};
        }
        if (unit == Unit.WORD) return TextBlock.of(at).word(at, spaces);
        if (unit == Unit.PARAGRAPH) return TextBlock.of(at).paragraph(at);
        return new TextPlace[] {at, at};
    }

    /** Selects from {@code from}, where it began, to {@code to}, either before the other. */
    public void set(TextPlace from, TextPlace to) {
        boolean moved = !from.equals(anchor) || !to.equals(focus);
        anchor = from;
        focus = to;
        anchorWas = End.of(from);
        focusWas = End.of(to);
        column = Float.NaN;
        show();
        if (moved) onChanged.emit();
    }

    /**
     * The page was edited under it: once the edit is over, its ends move as a DOM range's do. Told by the document;
     * nothing else needs to call it.
     */
    public void pageChanged() {
        if (anchor == null || changing) return;
        changing = true;
        document.scheduler().nextFrame(document, () -> {
            changing = false;
            if (anchor == null) return;
            TextPlace from = anchorWas.now(anchor), to = focusWas.now(focus);
            // A drag in progress goes on from where the press now is
            if (pressed != null && !(from.equals(anchor) && to.equals(focus))) pressed = new TextPlace[] {from, from};
            drawnStart = null;
            set(from, to);
        });
    }

    /** An end's text and its ancestors, each with its index in the one above. */
    private record End(String text, List<UIElement> path, List<Integer> indices) {

        static End of(TextPlace at) {
            List<UIElement> path = new ArrayList<>();
            List<Integer> indices = new ArrayList<>();
            for (UIElement node = at.node(); node != null; node = node.composedParent()) {
                UIElement above = node.composedParent();
                path.add(node);
                indices.add(above == null ? 0 : above.composedChildren().indexOf(node));
            }
            return new End(at.node() instanceof TextPlace.Text words ? words.readText() : null, path, indices);
        }

        TextPlace now(TextPlace at) {
            // Taken out: it moves to where what was taken stood, in the first ancestor still here
            for (int i = 0; i < path.size(); i++) {
                if (!path.get(i).isConnected()) continue;
                if (i == 0) break;
                UIElement still = path.get(i);
                return TextPlace.of(still, Math.min(indices.get(i - 1), still.composedChildren().size()));
            }
            if (!(at.node() instanceof TextPlace.Text words)) {
                return TextPlace.of(at.node(), Math.min(at.offset(), at.node().composedChildren().size()));
            }
            return TextPlace.of(at.node(), moved(at.offset(), text, words.readText()));
        }

        /** Where an offset into {@code was} is in {@code now}, taking what changed to be one stretch of it. */
        private static int moved(int offset, String was, String now) {
            if (was == null || was.equals(now)) return Math.min(offset, now.length());
            int most = Math.min(was.length(), now.length()), head = 0, tail = 0;
            while (head < most && was.charAt(head) == now.charAt(head)) head++;
            while (tail < most - head && was.charAt(was.length() - 1 - tail) == now.charAt(now.length() - 1 - tail)) tail++;
            if (offset <= head) return offset;
            return offset >= was.length() - tail ? offset + now.length() - was.length() : head;
        }
    }

    /** Selects all {@code element} holds. */
    public void selectAll(UIElement element) {
        set(TextPlace.of(element, 0), TextPlace.of(element, element.composedChildren().size()));
    }

    public void clear() {
        boolean had = anchor != null;
        anchor = focus = null;
        pressed = null;
        show();
        if (had) onChanged.emit();
    }

    public boolean isEmpty() {
        return anchor == null || anchor.equals(focus) || !anchor.node().isConnected() || !focus.node().isConnected();
    }

    /** Where it began, and where it was taken to; null with none. */
    @Nullable
    public TextPlace anchor() {
        return anchor;
    }

    @Nullable
    public TextPlace focus() {
        return focus;
    }

    /** Whether any of it is in {@code element}. */
    public boolean isIn(SelectableText element) {
        return shown.contains(element);
    }

    /** What a browser would copy of it. */
    public String text() {
        if (isEmpty()) return "";
        boolean forward = anchor.compareTo(focus) <= 0;
        return TextReader.read(forward ? anchor : focus, forward ? focus : anchor);
    }

    // ── Where it is drawn ────────────────────────────────────────────────────

    /** Whether {@code element} is a picture the selection runs over, drawn under a tint. */
    public boolean tints(UIElement element) {
        return pictures.contains(element);
    }

    private boolean recolouring;

    /** A highlight rule or the focus changed: what shows any of the selection is drawn again, once the pass is over. */
    public void coloursChanged() {
        if (shown.isEmpty() && pictures.isEmpty() || recolouring) return;
        recolouring = true;
        document.scheduler().nextFrame(document, () -> {
            recolouring = false;
            for (SelectableText each : shown) {
                if (each instanceof UIElement element) element.repaint();
            }
            for (UIElement each : pictures) each.repaint();
        });
    }

    /**
     * Has each text draw what is selected of it. A drag moves one end, so only what is between where that end was and
     * where it is now is marked again; anything else marks it all.
     */
    private void show() {
        if (!isEmpty()) {
            boolean forward = anchor.compareTo(focus) <= 0;
            TextPlace start = forward ? anchor : focus, end = forward ? focus : anchor;
            TextPlace wasStart = drawnStart, wasEnd = drawnEnd;
            drawnStart = start;
            drawnEnd = end;
            if (start.equals(wasStart) && inText(wasEnd) && inText(end)) {
                if (!end.equals(wasEnd)) moveEnd(start, wasEnd, end);
                return;
            }
            if (end.equals(wasEnd) && inText(wasStart) && inText(start)) {
                moveStart(wasStart, start, end);
                return;
            }
        } else {
            drawnStart = drawnEnd = null;
        }
        showAll();
    }

    private static boolean inText(@Nullable TextPlace place) {
        return place != null && place.node() instanceof SelectableText;
    }

    private void moveEnd(TextPlace start, TextPlace was, TextPlace now) {
        boolean shrinking = now.compareTo(was) < 0;
        mark(TextPlace.of((shrinking ? now : was).node(), 0), shrinking ? was : now, (node, to) ->
                shrinking && node != now.node() ? null
                        // Shrinking, the walk runs on to where the end was
                        : new int[] {node == start.node() ? start.offset() : 0, node == now.node() ? now.offset() : to}, shrinking);
    }

    private void moveStart(TextPlace was, TextPlace now, TextPlace end) {
        boolean shrinking = now.compareTo(was) > 0;
        TextPlace first = shrinking ? was : now, last = shrinking ? now : was;
        mark(TextPlace.of(first.node(), 0), TextPlace.of(last.node(), Integer.MAX_VALUE), (node, to) ->
                shrinking && node != now.node() ? null
                        : new int[] {node == now.node() ? now.offset() : 0, node == end.node() ? end.offset() : to}, shrinking);
    }

    /** What a text of a moved stretch now shows, or null for none of it; {@code to} is where the walk ends in it. */
    private interface Range {
        @Nullable
        int[] of(UIElement node, int to);
    }

    private void mark(TextPlace from, TextPlace to, Range range, boolean shrinking) {
        TextReader.texts(from, to, new TextReader.Part() {
            @Override
            public void take(UIElement node, int ignored, int end) {
                if (!(node instanceof SelectableText text) || UserSelects.used(node) == UserSelect.NONE) return;
                int[] now = range.of(node, end);
                if (now == null) {
                    text.showSelection(0, 0);
                    shown.remove(text);
                } else {
                    text.showSelection(now[0], now[1]);
                    shown.add(text);
                }
            }

            @Override
            public void picture(UIElement node) {
                if (UserSelects.used(node) == UserSelect.NONE) return;
                if (shrinking ? pictures.remove(node) : pictures.add(node)) node.repaint();
            }
        });
    }

    private void showAll() {
        List<SelectableText> before = new ArrayList<>(shown);
        shown.clear();
        Set<UIElement> tinted = new HashSet<>();
        if (!isEmpty()) {
            boolean forward = anchor.compareTo(focus) <= 0;
            TextReader.texts(forward ? anchor : focus, forward ? focus : anchor, new TextReader.Part() {
                @Override
                public void take(UIElement node, int from, int to) {
                    if (node instanceof SelectableText text && UserSelects.used(node) != UserSelect.NONE) {
                        text.showSelection(from, to);
                        shown.add(text);
                    }
                }

                @Override
                public void picture(UIElement node) {
                    if (UserSelects.used(node) != UserSelect.NONE) tinted.add(node);
                }
            });
        }
        for (UIElement each : pictures) {
            if (!tinted.contains(each)) each.repaint();
        }
        for (UIElement each : tinted) {
            if (!pictures.contains(each)) each.repaint();
        }
        pictures = tinted;
        for (SelectableText each : before) {
            if (!shown.contains(each)) each.showSelection(0, 0);
        }
    }

    // ── Where a point is ─────────────────────────────────────────────────────

    /**
     * The caret place a browser gives a surface point, as far as {@code within}: found inside the innermost box under
     * it, so empty space takes what is in that box and nothing beside it. Null with none.
     *
     * <ul>
     *   <li>A line box takes its nearest line, or the box in a line.</li>
     *   <li>A block takes its first child ending below the point, else its last; floats and positioned boxes are passed
     *       over.</li>
     *   <li>A flex or grid box takes the child nearest in a straight line.</li>
     *   <li>A box holding none of these is itself the place.</li>
     * </ul>
     */
    @Nullable
    public TextPlace placeAt(UIElement within, float x, float y) {
        Box scope = within.box();
        if (scope == null) return null;
        Box from = scope;
        Box hit = document.box().hitTest(x, y);
        // A drag past what keeps the selection is measured from that
        for (Box at = hit; at != null; at = at.host()) {
            if (at == scope) {
                from = hit;
                break;
            }
        }
        while (from.isInline() && from != scope) from = from.host();
        if (from == scope) return placeIn(from, x, y);
        // Over what can't be taken, the place is beside the whole of it
        while (UserSelects.used(from.node()) == UserSelect.NONE && from.host() != scope
                && UserSelects.used(from.host().node()) == UserSelect.NONE) {
            from = from.host();
        }
        return UserSelects.used(from.node()) == UserSelect.NONE ? beside(from, x, y) : into(from, x, y);
    }

    @Nullable
    private static TextPlace placeIn(Box box, float x, float y) {
        UIElement node = box.node();
        List<TextHit> lines = new ArrayList<>();
        TextLine.of(box, lines::add);
        List<Box> boxes = new ArrayList<>();
        candidates(box, boxes);
        if (TextLine.scrolls(box) || !lines.isEmpty()) return onLines(box, lines, boxes, x, y);
        TaffyDisplay display = node.computedStyle().get(LayoutProperties.DISPLAY);
        boolean flowed = display != TaffyDisplay.FLEX && display != TaffyDisplay.GRID;
        if (boxes.stream().anyMatch(child -> tableDisplay(child) == TableDisplay.CELL)) flowed = keepRow(boxes, x, y);
        // Rows and their groups go down the table however they are laid
        else if (boxes.stream().anyMatch(child -> tableDisplay(child) != TableDisplay.NONE)) flowed = true;
        while (!boxes.isEmpty()) {
            Box best = null;
            float nearest = Float.MAX_VALUE;
            for (Box child : boxes) {
                Vector2f at = child.node().toLocal(x, y);
                if (flowed) {
                    best = child;
                    if (at.y() < child.height()) break;
                    continue;
                }
                float dx = Math.max(0f, Math.max(-at.x(), at.x() - child.width()));
                float dy = Math.max(0f, Math.max(-at.y(), at.y() - child.height()));
                if (dx * dx + dy * dy < nearest) {
                    nearest = dx * dx + dy * dy;
                    best = child;
                }
            }
            TextPlace found = into(best, x, y);
            if (found != null) return found;
            boxes.remove(best);
        }
        return UserSelects.used(node) == UserSelect.NONE ? null : TextPlace.of(node, 0);
    }

    private static TableDisplay tableDisplay(Box box) {
        return box.node().computedStyle().get(StylePropertyRegistry.TABLE_DISPLAY);
    }

    /** A table goes by row and then across: leaves the cells of the first row ending below the point, or of the last. */
    private static boolean keepRow(List<Box> cells, float x, float y) {
        float row = Float.MAX_VALUE, last = -Float.MAX_VALUE;
        for (Box cell : cells) {
            if (cell.node().toLocal(x, y).y() < cell.height()) row = Math.min(row, cell.y());
            last = Math.max(last, cell.y());
        }
        float kept = row == Float.MAX_VALUE ? last : row;
        cells.removeIf(cell -> Math.abs(cell.y() - kept) > 0.5f);
        return false;
    }

    /** A picture or a control is stepped over, to the side of it the point is; anything else is looked into. */
    @Nullable
    private static TextPlace into(Box box, float x, float y) {
        return TextReader.atomicTag(box.node()) ? beside(box, x, y) : placeIn(box, x, y);
    }

    @Nullable
    private static TextPlace beside(Box box, float x, float y) {
        UIElement node = box.node(), parent = node.composedParent();
        if (parent == null) return placeIn(box, x, y);
        int index = parent.composedChildren().indexOf(node);
        return TextPlace.of(parent, node.toLocal(x, y).x() > box.width() / 2f ? index + 1 : index);
    }

    /** What of {@code box} a point in its empty space can go to: the boxes in the flow, through those part of a line. */
    private static void candidates(Box box, List<Box> out) {
        for (Box child : box.children()) {
            UIElement node = child.node();
            if (node.generatedFor() != null) continue;
            if (child.isInline() && !child.isAtomicInLine()) {
                candidates(child, out);
                continue;
            }
            if (node.computedStyle().get(LayoutProperties.POSITION) == TaffyPosition.ABSOLUTE
                    || node.computedStyle().get(LayoutProperties.FLOAT) != TaffyFloat.NONE
                    || UserSelects.used(node) == UserSelect.NONE) {
                continue;
            }
            out.add(child);
        }
    }

    @Nullable
    private static TextPlace onLines(Box box, List<TextHit> lines, List<Box> boxes, float x, float y) {
        Vector2f at = box.node().toLocal(x, y);
        if (TextLine.scrolls(box)) at.add(box.scrollLeft(), box.scrollTop());
        Vector2f in = box.inLines(at.x(), at.y());
        TextPlace place = null;
        float best = Float.MAX_VALUE;
        // A box on the line, such as a button, first: it wins a tie with the line around it
        for (Box child : boxes) {
            Vector2f on = child.node().toLocal(x, y);
            float down = Math.max(0f, Math.max(-on.y(), on.y() - child.height()));
            float across = Math.max(0f, Math.max(-on.x(), on.x() - child.width()));
            if (down * 10000f + across >= best) continue;
            TextPlace found = into(child, x, y);
            if (found == null) continue;
            best = down * 10000f + across;
            place = found;
        }
        for (TextHit line : lines) {
            float away = line.distance(in.x(), in.y());
            if (away >= best) continue;
            TextPlace found = line.placeAt(in.x(), in.y());
            if (found == null || UserSelects.used(found.node()) == UserSelect.NONE) continue;
            best = away;
            place = found;
        }
        return place;
    }

    /**
     * Whether selectable words are under a surface point, {@code hit} being what the pointer is on: where a browser
     * shows its I-beam and a drag takes text.
     *
     * <pre>{@code
     * Box hit = document.box().hitTest(x, y);
     * if (hit != null && document.selection().wordsAt(hit.node(), x, y)) return;   // leave the drag to the selection
     * }</pre>
     */
    public boolean wordsAt(UIElement hit, float x, float y) {
        Box box = hit.box();
        if (box == null) return false;
        boolean text = hit instanceof TextPlace.Text && UserSelects.used(hit) != UserSelect.NONE;
        // An inline box is only under the pointer where its words are
        if (box.isInline()) return text;
        Vector2f at = hit.toLocal(x, y);
        if (TextLine.scrolls(box)) at.add(box.scrollLeft(), box.scrollTop());
        Vector2f in = box.inLines(at.x(), at.y());
        boolean[] lines = {false}, over = {false};
        TextLine.of(box, line -> {
            lines[0] = true;
            if (over[0] || line.distance(in.x(), in.y()) > 0f) return;
            TextPlace place = line.placeAt(in.x(), in.y());
            over[0] = place != null && UserSelects.used(place.node()) != UserSelect.NONE;
        });
        return lines[0] ? over[0] : text;
    }

    private boolean inTopLayer(UIElement node) {
        for (UIElement at = node; at != null; at = at.composedParent()) {
            if (document.isPromoted(at)) return true;
        }
        return false;
    }

    /** The nearest ancestor that keeps a selection in it, or the document. */
    private UIElement scopeOf(UIElement node) {
        for (UIElement at = node; at != null; at = at.composedParent()) {
            if (at.computedStyle().get(StylePropertyRegistry.USER_SELECT) == UserSelect.CONTAIN) return at;
        }
        return document;
    }

    /** The outermost element that {@code node} is taken with, or null. */
    @Nullable
    private static UIElement all(UIElement node) {
        UIElement found = null;
        for (UIElement at = node; at != null && UserSelects.used(at) == UserSelect.ALL; at = at.composedParent()) found = at;
        return found;
    }

    @Nullable
    private static UIElement link(UIElement node) {
        for (UIElement at = node; at != null; at = at.composedParent()) {
            if (at instanceof HtmlTag html && html.html().tag().equals("a") && html.html().has("href")) return at;
        }
        return null;
    }

    private static boolean picture(UIElement node) {
        return node instanceof HtmlTag html && html.html().tag().equals("img");
    }

    /** Whether a press on {@code node} is for a control of a page, and starts no selection. */
    private static boolean control(UIElement node) {
        for (UIElement at = node; at != null; at = at.composedParent()) {
            if (!(at instanceof HtmlTag html)) continue;
            switch (html.html().tag()) {
                case "button", "input", "select", "textarea" -> {
                    return true;
                }
                default -> {
                }
            }
        }
        return false;
    }

    /** Copy alone: selected text is read, never written. */
    private final ClipboardActions clipboard = new ClipboardActions() {
        @Override
        public boolean canCut() {
            return false;
        }

        @Override
        public void cut() {
        }

        @Override
        public boolean canCopy() {
            return !isEmpty();
        }

        @Override
        public void copy() {
            if (isEmpty()) return;
            UIElement first = (anchor.compareTo(focus) <= 0 ? anchor : focus).node();
            boolean forward = anchor.compareTo(focus) <= 0;
            TextPlace from = forward ? anchor : focus, to = forward ? focus : anchor;
            UiClipboard.process().copy(first, text(), () -> PageHtml.of(from, to));
        }

        @Override
        public boolean canPaste() {
            return false;
        }

        @Override
        public void paste() {
        }

        @Override
        public boolean canSelectPage() {
            return anchor != null;
        }

        @Override
        public void selectPage() {
            TextSelection.this.selectPage();
        }
    };
}
