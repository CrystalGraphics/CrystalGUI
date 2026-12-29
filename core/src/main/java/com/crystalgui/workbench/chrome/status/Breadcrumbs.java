package com.crystalgui.workbench.chrome.status;

import com.crystalgui.ui.box.Box;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.text.lang.SymbolInfo;
import com.crystalgui.widget.display.SymbolIcon;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A trail of places — {@code Appearance & Behavior › Appearance}.
 *
 * <p>Every segment but the last is clickable and emits {@link #onSegmentChosen} with its index, so a
 * caller can navigate to an ancestor. The last is where you are, and is drawn plainly: making it a link
 * to itself is a control that does nothing, which reads as broken rather than as consistent.</p>
 *
 * <h3>Slots, not rebuilt children</h3>
 *
 * <p>The segments are pooled and hidden rather than created per update — the same idiom the palette's key
 * boxes and the editor's gutter arrows use, and for the reason the palette learned the hard way: elements
 * created inside an update land in the tree <em>after</em> the layout pass that would have measured them,
 * so the first frame draws them collapsed. Reusing slots removes the ordering question rather than trying
 * to out-run it.</p>
 */
public class Breadcrumbs extends UIElement {

    public static final Name NAME = Name.of("breadcrumbs");

    public static final String SEGMENT_CLASS = "breadcrumb-item";
    /** The glyph before a segment's text. Hidden unless that crumb supplied one. */
    public static final String ICON_CLASS = "breadcrumb-icon";
    /** What {@link Crumb#iconClass()} is swapped under. The icons carry their own palette, so nothing tints it. */
    public static final String FILETYPE_PREFIX = "filetype-";

    /**
     * The other vocabulary a crumb's class can come from: what a DIRECTORY is, rather than what a file is.
     *
     * <p>Two prefixes and not one because a slot is swapped, not rebuilt: swapping {@code noderole-module}
     * in under {@code filetype-} would leave it behind on the next trail, since nothing would then be
     * looking for it to take away. The same reason {@code FilesRenderer} swaps its two separately.</p>
     */
    public static final String NODEROLE_PREFIX = SymbolIcon.NODEROLE_CLASS_PREFIX;
    public static final String SEPARATOR_CLASS = "breadcrumb-separator";

    /** On the last segment — where you are, rather than somewhere you could go. */
    public static final String CURRENT_STATE = "current";

    /** How many levels deep a trail may go before it stops growing slots. */
    public static final int MAX_SEGMENTS = 8;

    /** Emits the index of the segment pressed. The last is never emitted; it is where you already are. */
    public final Signal.Value<Integer> onSegmentChosen = new Signal.Value<>();

    /**
     * One trail entry: its text, and optionally a glyph to put in front of it.
     *
     * <p>The <b>drawable</b> is passed in rather than a file name, so this widget stays a trail of places
     * and does not acquire an opinion about files — a settings path and a package path use the same
     * segments with no icon at all. {@code iconClass} is what colours it: a dozen languages share one
     * {@code code} glyph and still need their own colours, so colour is keyed to the class and never to
     * the icon. The same split {@code graph.css} makes for port types.</p>
     */
    /**
     * @param symbol what this crumb's file DECLARES, when anything knows — a class, an enum, a record.
     *               A declaration's glyph is not a file type: {@code Minecraft.java} is a class, and the
     *               tab above it and the row in the tree both say so. It takes precedence over
     *               {@code icon}, which stays the answer for a directory, a package, or a file that
     *               declares nothing.
     */
    public record Crumb(String text, @Nullable CgUiImage icon, @Nullable String iconClass,
                        @Nullable SymbolInfo symbol, boolean running) {
        public Crumb(String text, @Nullable CgUiImage icon, @Nullable String iconClass) {
            this(text, icon, iconClass, null, false);
        }

        public static Crumb of(String text) {
            return new Crumb(text, null, null, null, false);
        }

        /** Whether anything at all goes in front of the text. */
        boolean hasGlyph() {
            return icon != null || symbol != null;
        }
    }

    private final List<SymbolIcon> icons = new ArrayList<>();
    private final List<UIText> segments = new ArrayList<>();
    private final List<UIElement> separators = new ArrayList<>();
    private List<String> trail = new ArrayList<>();
    private List<Crumb> shown = List.of();
    /** Stands for the levels {@link #fit} left out. */
    private final UIText left = new UIText("…");
    /** The first level on show: the ones before it are left out. */
    private int from;
    /** How wide the trail is from each level on; empty until it has been laid out whole. */
    private float[] widths = {};

    public Breadcrumbs() {
        super(NAME);
        left.addClass(SEGMENT_CLASS);
        left.setHitTest(false);
        left.setDisplayed(false);
        append(left);
        for (int i = 0; i < MAX_SEGMENTS; i++) {
            if (i > 0) {
                // A SHAPE, not the character "›". That was U+203A hard-coded here, which is wrong twice
                // over: a glyph in Java is a look the cascade cannot reach, and it depends on the font
                // having the codepoint -- the bundled Minecraft.otf has no U+2026 and UIText
                // carries a whole fallback path because of it. `shape("chevron-right")` is what the
                // configurator's own arrows already use, and it scales and colours from the sheet.
                UIElement separator = new UIElement();
                separator.addClass(SEPARATOR_CLASS);
                separator.setHitTest(false);
                separators.add(separator);
                append(separator);
            }
            // BUILT HERE, never in setTrail. An element created during an update lands after that
            // frame's layout pass -- the trap the palette's key chips and the editor's gutter arrows each
            // shipped once. A slot that is sometimes empty is cheaper than one that is sometimes late.
            // A SYMBOL ICON, for the reason ProjectFileTree's rows are: a `.java` crumb is a
            // DECLARATION and the rest of the trail is not. The same widget the tree, the tab strip and
            // the completion popup all build, so a class glyph cannot mean one thing in a tab and
            // another in the status bar -- which is exactly what it did, a coffee cup here against the
            // tab's class mark. A crumb with no symbol calls showNothing() and keeps the file-type
            // overlay, so a directory or a package is unchanged.
            SymbolIcon icon = new SymbolIcon();
            icon.addClass(ICON_CLASS);
            icon.setHitTest(false);      // the press belongs to the segment beside it
            // EMPTY AND HIDDEN UNTIL A TRAIL ARRIVES. SymbolIcon's constructor ends in
            // `show(null, ...)`, which draws the UNKNOWN glyph -- so an untouched bar would open with a
            // row of question marks where the previous plain element drew nothing at all.
            icon.showNothing();
            icon.setDisplayed(false);
            icons.add(icon);
            append(icon);

            UIText segment = new UIText("");
            segment.addClass(SEGMENT_CLASS);
            final int index = i;
            // READ PER EVENT is unnecessary here -- a slot's index never changes, unlike a pooled list
            // row whose index moves as the view scrolls. Capturing it is correct precisely because these
            // slots are positional rather than recycled across different contents.
            segment.onMouseDown.connect(event -> {
                if (index >= trail.size() - 1) return;   // the last segment is not a link
                event.stopPropagation();
                onSegmentChosen.emit(index);
            });
            segments.add(segment);
            append(segment);
        }
        setCrumbs(List.of());
    }

    /** Replaces the trail with plain text segments. @see #setCrumbs */
    public Breadcrumbs setTrail(List<String> newTrail) {
        List<Crumb> crumbs = new ArrayList<>(newTrail.size());
        for (String text : newTrail) crumbs.add(Crumb.of(text));
        return setCrumbs(crumbs);
    }

    /** Replaces the trail. Longer than {@link #MAX_SEGMENTS} is truncated from the front, keeping the end. */
    public Breadcrumbs setCrumbs(List<Crumb> newTrail) {
        List<Crumb> shown = new ArrayList<>(newTrail);
        while (shown.size() > MAX_SEGMENTS) shown.remove(0);
        if (!shown.equals(this.shown)) {
            this.shown = shown;
            from = 0;
            widths = new float[0];
        }
        List<String> texts = new ArrayList<>(shown.size());
        for (Crumb crumb : shown) texts.add(crumb.text());
        this.trail = texts;

        for (int i = 0; i < MAX_SEGMENTS; i++) {
            UIText segment = segments.get(i);
            SymbolIcon icon = icons.get(i);
            boolean visible = i < shown.size() && i >= from;
            segment.setDisplayed(visible);
            if (!visible) {
                icon.setDisplayed(false);
                segment.setState(CURRENT_STATE, false);
                continue;
            }
            Crumb crumb = shown.get(i);
            segment.setText(crumb.text());
            // The last one is where you are: not a link, and styled to say so.
            segment.setState(CURRENT_STATE, i == shown.size() - 1);

            icon.setDisplayed(crumb.hasGlyph());
            String iconClass = crumb.iconClass() == null ? "" : crumb.iconClass();
            boolean file = iconClass.startsWith(FILETYPE_PREFIX);
            // WHAT IT DECLARES BEATS WHAT IT IS NAMED.
            if (crumb.symbol() != null) icon.show(crumb.symbol().kind(), crumb.symbol().modifiers());
            else icon.showPicture(file ? crumb.icon() : null);
            icon.setRunning(crumb.running());
            // EMPTY, never null, and never skipped: null is how the cascade spells "nobody set this", so
            // leaving it writes the PREVIOUS trail's icon into this slot. A folder's is its overlay, which its
            // role's rule replaces.
            //
            // DEFAULT origin, so `.filetype-java { overlay: icon(...) }` in a theme can still beat it
            // -- written INLINE this would be the one part of a trail a stylesheet cannot touch. The
            // same reasoning ProjectFileTree records for a row's icon.
            CgUiImage painted = crumb.symbol() != null || file || crumb.icon() == null
                    ? CgUiImage.NONE : crumb.icon();
            StyleGroup.defaultPipeline(icon.getStyle().getGeneralGroup(),
                    g -> g.overlay(painted));
            // SWAPPED, never added: a slot is a different file every time the trail moves, so adding
            // `filetype-java` without removing `filetype-md` leaves both on the element and the cascade
            // resolves whichever happens to win -- which reads as a random colour.
            //
            // BOTH VOCABULARIES, each under its own prefix. A crumb carries one class -- a file type or a
            // node role -- and whichever it is, the other prefix has to be cleared or the previous
            // trail's leaves a stale rule matching this slot.
            icon.swapPrefixedClass(FILETYPE_PREFIX,
                    iconClass.startsWith(FILETYPE_PREFIX) ? iconClass : "");
            icon.swapPrefixedClass(NODEROLE_PREFIX,
                    iconClass.startsWith(NODEROLE_PREFIX) ? iconClass : "");
        }
        for (int i = 0; i < separators.size(); i++) {
            separators.get(i).setDisplayed(i + 1 < shown.size() && i >= from);
        }
        left.setDisplayed(from > 0);
        return this;
    }

    /**
     * Leaves out levels from the start until the rest is at most {@code room} wide: the file you are in is the last to
     * go. Call after layout, each frame:
     *
     * <pre>{@code
     * document.scheduler().afterLayout(crumbs, seconds -> crumbs.fit(header.box().width()));
     * }</pre>
     */
    public void fit(float room) {
        if (from == 0) measure();
        if (widths.length == 0) return;
        int first = 0;
        while (first < widths.length - 1 && widths[first] + (first > 0 ? LEFT_WIDTH : 0f) > room) first++;
        if (first == from) return;
        from = first;
        document().scheduler().nextFrame(this, () -> setCrumbs(shown));
    }

    /** About what the "…" and its gap take. */
    private static final float LEFT_WIDTH = 24f;

    private void measure() {
        Box last = shown.isEmpty() ? null : segments.get(shown.size() - 1).box();
        if (last == null) return;
        float end = last.x() + last.width();
        float[] now = new float[shown.size()];
        for (int i = 0; i < now.length; i++) {
            Box start = icons.get(i).isDisplayed() ? icons.get(i).box() : segments.get(i).box();
            if (start == null) return;
            now[i] = end - start.x();
        }
        widths = now;
    }

    public List<String> trail() {
        return new ArrayList<>(trail);
    }
}
