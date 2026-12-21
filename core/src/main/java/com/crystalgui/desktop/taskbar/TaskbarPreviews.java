package com.crystalgui.desktop.taskbar;

import com.crystalgui.core.window.WindowState;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgraphics.easing.CgEasing;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.service.AnchoredPlacement;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.FrameScheduler;
import com.crystalgui.ui.box.Box;
import com.crystalgui.style.StyleGroup;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import org.joml.Vector2f;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.widget.control.Button;

import javax.annotation.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import java.util.function.Supplier;

/**
 * The hover behaviour behind {@link WindowPreview} — when it appears, where, and how it gets there.
 *
 * <h3>One panel that MOVES, not one per entry</h3>
 *
 * <p>Windows' taskbar keeps a single preview and slides it along as you run the pointer across the
 * entries, and that is not a saving — it is the behaviour. Two panels cross-fading cannot produce one
 * continuous motion, and a preview that vanished and reappeared for each neighbour would flicker its way
 * across the strip.</p>
 *
 * <h3>The delay is the whole reason it is usable</h3>
 *
 * <p>A hover is not a request. The pointer crosses the strip on its way somewhere else, and a preview on
 * every entry it passes is a panel strobing over the screen. Half a second is Windows' own wait and long
 * enough to separate "went past this" from "asked about this" — the same argument {@code Tooltip}'s delay
 * makes, for the same reason.</p>
 *
 * <p><b>A switch waits too, half as long</b>, as Windows' does. Once a panel is up, it stays on its window
 * while the pointer rests on a neighbour, then travels there; it never goes down in between.</p>
 *
 * <h3>Leaving is a question about two elements, not one</h3>
 *
 * <p>The pointer has to leave the entry <em>and</em> the panel, because the natural way to reach a
 * preview's close button is to move up off the entry and onto the panel. Hiding on the entry's own
 * {@code mouseleave} would make the panel impossible to touch — it would go the instant you set off
 * towards it.</p>
 */
public final class TaskbarPreviews {

    /** Windows' own wait before the first preview. */
    private static final long HOVER_DELAY_NANOS = 500L * 1_000_000L;

    /** The wait before a panel that is already up moves to another entry: shorter than the first, as Windows'. */
    private static final long SWITCH_DELAY_NANOS = 250L * 1_000_000L;

    /**
     * How long a move between entries takes: the slide, the pictures' cross-fade and, in the sheet, the picture's
     * {@code width} transition. Keep the three equal.
     */
    private static final long SWITCH_NANOS = 300L * 1_000_000L;

    /**
     * How long a panel that has just appeared takes no pointer, while it rises. A move is {@link #SWITCH_NANOS}.
     */
    private static final long TRAVEL_NANOS = 150L * 1_000_000L;
    private static final CgEasing SLIDE_CURVE = CgEasings.OUT_QUAD;

    /** The gap between the panel and the bar's top edge, in logical pixels. The rise itself is the sheet's. */
    private static final float GAP = 2f;

    /**
     * How long the pointer may be over neither the entry nor the panel before the preview goes.
     *
     * <p>Without it the panel is unreachable. It sits {@link #GAP} above the entry, so moving up to
     * press its close button means crossing pixels that belong to neither — and the entry's
     * {@code mouseleave} arrives before the panel's {@code mouseenter}, so a preview that dismissed on
     * the first frame with nothing hovered would vanish the instant you set off towards it. Windows
     * leaves the same grace, and for the same reason.</p>
     */
    private static final long LEAVE_GRACE_NANOS = 220L * 1_000_000L;

    private final Taskbar taskbar;
    private final WindowPreview preview = new WindowPreview();
    /** A combined button's windows, side by side, in place of the one preview. @see WindowPreviewRow */
    private final WindowPreviewRow row = new WindowPreviewRow();
    /** The entry the row is up over, or null when it is not. */
    @Nullable
    private Button rowEntry;
    /** Holds the row unhittable while it rises. */
    private Connection rowSettle = Connection.DISCONNECTED;
    /** The windows of the combined entry the pointer rests on, while it has more than one. */
    @Nullable
    private List<WindowFrame> hoveredGroup;

    /** The one panel. */
    WindowPreview panel() {
        return preview;
    }

    /** The entry the pointer is currently resting on, and since when. */
    @Nullable
    private WindowFrame hovered;
    @Nullable
    private Button hoveredEntry;
    private long hoveredSince;

    /** The window the panel is currently showing, or null when it is not up. */
    @Nullable
    private WindowFrame showing;

    private boolean pointerInPanel;

    /** When the pointer left both the entry and the panel, or 0 while it is on one of them. */
    private long leftAt;

    /**
     * A placement waiting on a measurement, and whether it was an arrival or a move.
     *
     * <p>The kind has to be carried. It was a bare "awaiting" flag whose retry always replayed the
     * ARRIVAL, so moving between entries — which always waits at least one frame, because the thumbnail
     * resizes for the new window — came back as a rise from below rather than a slide, and placed itself
     * from the arrival's starting point into the bargain.</p>
     */
    private boolean pendingPlacement;
    private boolean pendingEntering;

    /** Where the panel was when a move began, in the root: what the slide travels from. */
    private float morphLeft;
    private float morphTop;

    /** The panel's slide between entries, while it plays, and the distance it started from. */
    @Nullable
    private Animation slide;
    private float slideDx;
    private float slideDy;
    /** Holds the panel unhittable while it rises. */
    private Connection settle = Connection.DISCONNECTED;

    /**
     * Built with the taskbar and parked in it immediately.
     *
     * <p>The desktop is resolved when it is needed rather than taken here, because a taskbar is
     * constructed before it is attached and its desktop is its parent. Building this lazily instead —
     * on the first entry — put an {@code addInternalChild} inside {@code refresh()}, which runs from
     * {@code onWindowChanged}: a Taffy insert into a parent whose children were still being registered,
     * and the crash {@code UIElement.taffyChildIndex} is named after.</p>
     */
    TaskbarPreviews(Taskbar taskbar) {
        this.taskbar = taskbar;
        previewFade = new Fade(preview);
        rowFade = new Fade(row);

        // PARKED IN THE TASKBAR so it has a tree to be promoted OUT of. Same idiom as DragGhost's: an
        // element must be somewhere before the top layer can take it.
        setPanelShown(false);
        taskbar.append(preview);

        preview.onMouseEnter.attachListener((element, event) -> {
            pointerInPanel = true;
            wake();
        }, false, false);
        preview.onMouseLeave.attachListener((element, event) -> {
            pointerInPanel = false;
            wake();
        }, false, false);
        preview.onActivated.connect(() -> {
            WindowFrame frame = showing;
            Desktop desktop = taskbar.desktop();
            dismiss();
            // POINTER activation, so focus lands without a ring: the user pointed at this.
            if (frame != null && desktop != null) desktop.windowManager().activateByUser(frame);
        });
        preview.onClosed.connect(this::dismiss);

        row.setDisplayed(false);
        taskbar.append(row);
        row.onMouseEnter.attachListener((element, event) -> {
            pointerInPanel = true;
            wake();
        }, false, false);
        row.onMouseLeave.attachListener((element, event) -> {
            pointerInPanel = false;
            wake();
        }, false, false);
        row.onPicked.connect(frame -> {
            Desktop desktop = taskbar.desktop();
            dismiss();
            if (desktop != null) desktop.windowManager().activateByUser(frame);
        });
    }

    /** The window the panel is showing, or null when it is not up. */
    @Nullable
    WindowFrame showingFrame() {
        return showing;
    }

    /**
     * Wires one taskbar entry's hover. Called as each entry is built; {@code frame} is asked on every hover,
     * since a pin's entry has no window until its application runs and none again once it closes.
     */
    void watch(Button entry, Supplier<List<WindowFrame>> windows) {
        entry.onMouseEnter.attachListener((element, event) -> {
            List<WindowFrame> shown = windows.get();
            if (isSuppressed() || shown.isEmpty()) return;
            hovered = shown.size() == 1 ? shown.get(0) : null;
            hoveredGroup = shown.size() > 1 ? shown : null;
            hoveredEntry = entry;
            hoveredSince = UIDocument.timeOf(taskbar);
            wake();
        }, false, false);
        // A PRESS ENDS IT. Clicking an entry activates or minimises the window under the panel, so the
        // panel is describing something that is no longer true the moment the press lands -- and after a
        // minimise it would be describing a window that has just been detached. The pointer is still on
        // the entry afterwards, so no mouseleave is coming to take it down.
        entry.onMouseDown.attachListener((element, event) -> dismiss(), false, false);
        entry.onMouseLeave.attachListener((element, event) -> {
            if (hoveredEntry == entry) {
                hovered = null;
                hoveredGroup = null;
                hoveredEntry = null;
            }
            wake();
        }, false, false);
    }

    /**
     * Stops previews appearing at all — set while a jump list is open on an entry.
     *
     * <h3>A preview and a menu are alternatives, never both</h3>
     *
     * <p>Windows shows one or the other, and opening the menu cancels the preview. Both at once is not
     * merely busy: they occupy the same space above the same entry, so the panel sits over the menu it
     * is supposed to have been replaced by.</p>
     *
     * <p>Dismissing once is not enough, which is why this is held rather than a call. The pointer does
     * not leave the entry when the menu opens, so nothing takes the panel down again — the hover is
     * still live, the delay elapses under the open menu, and it comes straight back.</p>
     *
     * <p>HELD PER REASON: each jump list and a drag hold their own, and previews come back when the last lets go.
     * One flag let the list a right-click light-dismissed lift the hold of the list that same press opened.</p>
     */
    void setSuppressed(Object by, boolean held) {
        boolean was = isSuppressed();
        if (held) suppressedBy.add(by);
        else suppressedBy.remove(by);
        if (!was && isSuppressed()) dismiss();
    }

    boolean isSuppressed() {
        return !suppressedBy.isEmpty();
    }

    private final Set<Object> suppressedBy = Collections.newSetFromMap(new IdentityHashMap<>());

    /** Takes the panel down at once — a click, a closed window, a rebuilt strip. */
    void dismiss() {
        hideRow(true);
        boolean visible = showing != null && !preview.hasClass(PLACING_CLASS);
        hovered = null;
        hoveredGroup = null;
        hoveredEntry = null;
        pointerInPanel = false;
        leftAt = 0L;
        pendingPlacement = false;
        showing = null;
        cancelMotion();
        if (visible) previewFade.start(this::previewGone);
        else previewGone();
    }

    /** The single preview off the screen, once any fade has landed. */
    private void previewGone() {
        preview.setFrame(null);
        UIDocument window = taskbar.document();
        if (window != null) window.demote(preview);
        setPanelShown(false);
        preview.setHitTest(true);
    }

    /**
     * On a panel while it fades out: the sheet's fade, after which it leaves.
     *
     * <p>WinUI closes a menu flyout with an 83ms fade. The length is the sheet's alone: closing writes
     * {@code display: none}, which the sheet's {@code display} transition holds laid out for the fade, and the
     * panel goes once it has no box. Its computed opacity cannot say when: a compositor runs the fade.</p>
     */
    public static final String CLOSING_CLASS = "__closing__";

    /** One panel's fade out, cancelled by showing it again. */
    private final class Fade {
        private final UIElement panel;
        /** Bumped by every start and cancel, so a superseded watch drops itself. */
        private int generation;

        private Fade(UIElement panel) {
            this.panel = panel;
        }

        void start(Runnable gone) {
            int mine = ++generation;
            panel.setHitTest(false);
            panel.addClass(CLOSING_CLASS);
            setDisplay(false);
            UIDocument window = taskbar.document();
            if (window == null) {
                finish(gone);
                return;
            }
            window.scheduler().afterLayout(panel, (delta, self) -> {
                if (generation != mine) { self.disconnect(); return; }
                if (panel.box() != null) return;
                finish(gone);
                { self.disconnect(); return; }
            });
        }

        void cancel() {
            generation++;
            panel.removeClass(CLOSING_CLASS);
            setDisplay(true);
        }

        private void finish(Runnable gone) {
            generation++;
            panel.removeClass(CLOSING_CLASS);
            gone.run();
            setDisplay(true);
        }

        /** Inline, as a popover's: the one value the sheet's {@code display} transition holds for the fade. */
        private void setDisplay(boolean shown) {
            StyleGroup.inlinePipeline(panel.getStyle().getLayoutGroup(),
                    l -> l.display(shown ? TaffyDisplay.FLEX : TaffyDisplay.NONE));
        }
    }

    private final Fade previewFade;
    private final Fade rowFade;

    /**
     * Starts the per-frame check, if it is not already running.
     *
     * <p>A ticker rather than a timer because the whole decision — has the wait elapsed, is the pointer
     * still anywhere that counts — is a per-frame question anyway, and the frame delta is the clock
     * everything else here advances on. It drops itself the moment there is nothing to watch.</p>
     */
    private void wake() {
        UIDocument window = taskbar.document();
        if (window == null) return;
        window.scheduler().everyIfAbsent(taskbar, watch);
    }

    /** Held, so the service can tell it is already live. @see FrameScheduler#everyIfAbsent */
    private final FrameScheduler.StoppingHook watch = this::watchFrame;

    private void watchFrame(float deltaSeconds, Connection self) {
        { if (!(taskbar.document() != null && update())) self.disconnect(); return; }
    }

    /** Asks for a placement on a later frame, once whatever it is waiting on has been measured. */
    private void placeWhenMeasured(boolean entering) {
        pendingPlacement = true;
        pendingEntering = entering;
    }

    /** @return whether there is still anything to watch */
    private boolean update() {
        // NOTHING NEW WHILE HELD, whatever hover was already counting down
        if (isSuppressed()) return false;
        if (pendingPlacement) {
            pendingPlacement = false;
            placeAndPlay(pendingEntering);
            return true;
        }
        if (rowEntry != null) {
            // PLACED ONCE THE PICTURES HAVE SETTLED, as the single preview is: against a box measured
            // before they took their windows' shapes it sat a picture's height too high
            boolean changed = row.sync();
            if (row.windows().isEmpty()) {
                dismiss();
                return false;
            }
            if (!changed && (row.hasClass(PLACING_CLASS) || rowPlacedHeight != heightOf(row))) placeRow();
        }
        UIDocument here = taskbar.document();
        if (hoveredGroup != null && here != null) {
            leftAt = 0L;
            // The same wait when a panel is already up: Windows' does not switch until the pointer rests.
            boolean asked = UIDocument.timeOf(taskbar) - hoveredSince
                    >= (showing != null || rowEntry != null ? SWITCH_DELAY_NANOS : HOVER_DELAY_NANOS);
            if (asked && rowEntry != hoveredEntry) showRow(hoveredEntry, hoveredGroup);
            return true;
        }

        // A PREVIEW OF A WINDOW THAT NO LONGER EXISTS. Closing one from its own preview is the ordinary
        // route here: the entry goes, so no mouseleave will ever arrive to take the panel down with it.
        if (showing != null && showing.state() == WindowState.DESTROYED) {
            dismiss();
            return false;
        }

        UIDocument window = taskbar.document();
        if (hovered != null && window != null) {
            leftAt = 0L;
            boolean elapsed = UIDocument.timeOf(taskbar) - hoveredSince
                    >= (showing != null || rowEntry != null ? SWITCH_DELAY_NANOS : HOVER_DELAY_NANOS);
            preview.syncThumbnail();
            // FROM A ROW TO ONE WINDOW: the row stays until the wait is out, then gives way
            if (rowEntry != null) {
                if (!elapsed) return true;
                hideRow(false);
            }
            if (showing == null && elapsed) {
                show(hovered);
            } else if (showing != null && showing != hovered && elapsed) {
                // The panel waits on the old window until the pointer has rested, as Windows' does, then
                // travels. Where it is now: the slide travels from here.
                Box was = preview.box();
                Box rootBox = window.box();
                if (was == null || rootBox == null) return true;
                // THROUGH THE ROOT'S INVERSE, never by subtracting its origin. A promoted panel is
                // hosted by the top layer rather than by the taskbar, so its `Box.x()` is an offset
                // within THAT -- and a subtraction of two world origins cancels the root's translation
                // and leaves its SCALE, which is the uiScale error AnchoredPlacement records.
                Vector2f origin = Box.originIn(was, rootBox);
                // Where it is drawn: a slide still playing has it short of its place
                morphLeft = origin.x + slideRemaining(slideDx);
                morphTop = origin.y + slideRemaining(slideDy);
                // The pictures cross-fade over the slide, as Windows' do.
                preview.setFrame(hovered, Desktop.animationsEnabled() ? SWITCH_NANOS : 0L);
                showing = hovered;
                placeAndPlay(false);
            }
            return true;
        }

        if (pointerInPanel) {
            leftAt = 0L;
            return true;
        }
        if (showing != null || rowEntry != null) {
            long now = UIDocument.timeOf(taskbar);
            if (leftAt == 0L) {
                leftAt = now;
                return true;
            }
            if (now - leftAt < LEAVE_GRACE_NANOS) return true;
            dismiss();
            return false;
        }
        leftAt = 0L;
        return false;
    }

    /** Shows a combined entry's row now, without the hover's wait: what clicking it does. */
    void showNow(Button entry) {
        List<WindowFrame> windows = taskbar.windowsOf(entry);
        if (windows.size() < 2) return;
        hoveredEntry = entry;
        hoveredGroup = windows;
        hovered = null;
        showRow(entry, windows);
        wake();
    }

    private void showRow(Button entry, List<WindowFrame> windows) {
        // ONE PANEL AT A TIME: the single preview gives way
        if (showing != null) {
            showing = null;
            cancelMotion();
            preview.setFrame(null);
            taskbar.document().demote(preview);
            setPanelShown(false);
        }
        rowFade.cancel();
        rowEntry = entry;
        row.setWindows(windows);
        row.setDisplayed(true);
        taskbar.document().promote(row);
        // Invisible until it has a size to be placed by, and unhittable until it has risen, as the single preview is
        row.addClass(PLACING_CLASS);
        row.setHitTest(false);
    }

    /** {@code entry}'s extent along the bar and the bar's across it: a panel sits on the bar's edge, as Windows' do. */
    @Nullable
    private AnchoredPlacement.Rect onTheBar(Button entry, UIDocument window) {
        AnchoredPlacement.Rect own = AnchoredPlacement.anchorRectInRoot(entry, window);
        AnchoredPlacement.Rect bar = AnchoredPlacement.anchorRectInRoot(taskbar, window);
        if (own == null || bar == null) return own;
        return new AnchoredPlacement.Rect(own.x(), bar.y(), own.width(), bar.height());
    }

    /** Centred over its entry and rising into place, as the single preview does. */
    private void placeRow() {
        UIDocument window = taskbar.document();
        Button entry = rowEntry;
        Box self = row.box();
        if (window == null || entry == null || self == null || self.width() <= 0f || self.height() <= 0f) return;
        Box root = window.box();
        AnchoredPlacement.Rect anchor = onTheBar(entry, window);
        if (root == null || anchor == null) return;
        var target = AnchoredPlacement.resolve(anchor, self.width(), self.height(),
                root.width(), root.height(), AnchoredPlacement.Side.TOP, GAP);
        float centred = anchor.x() + (anchor.width() - self.width()) / 2f;
        target.x = Math.max(0f, Math.min(centred, Math.max(0f, root.width() - self.width())));
        boolean entering = row.hasClass(PLACING_CLASS);
        row.removeClass(PLACING_CLASS);
        rowPlacedHeight = self.height();
        rowSettle.disconnect();
        // PLACED WHERE IT RESTS: the rise is the sheet's, started by dropping the placing class above. It takes no
        // pointer until it has arrived.
        placeAt(row, target.x, target.y);
        if (entering) rowSettle = window.scheduler().after(row, TRAVEL_NANOS / 1e9, () -> row.setHitTest(true));
        else row.setHitTest(true);
    }

    /** {@code element}'s position, inline, where it rests. */
    private static void placeAt(UIElement element, float left, float top) {
        StyleGroup.inlinePipeline(element.getStyle().getLayoutGroup(), l -> l.left(left).top(top));
    }

    /** The row's height when it was last placed: a different one means it has to be placed again. */
    private float rowPlacedHeight = -1f;

    private static float heightOf(UIElement element) {
        Box box = element.box();
        return box == null ? -1f : box.height();
    }

    /** @param fade whether it fades out, as a dismissal does; giving way to the single preview is at once */
    private void hideRow(boolean fade) {
        if (rowEntry == null) return;
        rowEntry = null;
        rowSettle.disconnect();
        if (fade && !row.hasClass(PLACING_CLASS)) rowFade.start(this::rowGone);
        else rowGone();
    }

    private void rowGone() {
        row.setHitTest(true);
        row.clear();
        UIDocument window = taskbar.document();
        if (window != null) window.demote(row);
        row.setDisplayed(false);
    }

    private void show(WindowFrame frame) {
        previewFade.cancel();
        showing = frame;
        preview.setFrame(frame);
        setPanelShown(true);
        taskbar.document().promote(preview);
        // INVISIBLE FOR ONE FRAME, deliberately. The panel has never been laid out, so it has no size --
        // and a preview is placed RELATIVE TO ITS OWN SIZE, being anchored above the entry. Showing it
        // before it has been measured would put a full-size panel at the origin for a frame.
        //
        // A CLASS, not an opacity written from Java: the same idiom Popover and InputDialog reached for,
        // and for the reason the standing row gives -- a resting value written from here outranks every
        // rule that would ever want to restyle it, so the hiding belongs in the sheet and this only says
        // WHEN. Dropping the class hands the property back exactly as withdrawing a candidate did.
        preview.addClass(PLACING_CLASS);
        // UNHITTABLE UNTIL IT HAS SETTLED: an invisible panel under the pointer takes the entry's hover, and
        // the placement then dismisses it for having no entry -- a loop at the hover delay. @see #play
        preview.setHitTest(false);
        placeWhenMeasured(true);
    }

    /**
     * Puts the panel where it belongs, and animates it getting there.
     *
     * @param entering whether this is a first appearance, which rises in from the sheet's placing state where it
     *                 belongs, rather than a move between entries, which starts wherever it already is
     */
    private void placeAndPlay(boolean entering) {
        UIDocument window = taskbar.document();
        Button entry = hoveredEntry;
        if (window == null || entry == null || showing == null) {
            dismiss();
            return;
        }
        // THE THUMBNAIL SETTLES BEFORE THE PANEL IS PLACED. It takes its width from the window's shape
        // and it can only do that once it has been laid out at the height the sheet gives it, so the
        // first frame of a preview is always one where it has just changed. Placing against the
        // measurement taken before that change puts a panel of one width at the centre computed for
        // another -- and the panel is invisible until this succeeds, so waiting costs nothing.
        if (entering && preview.syncThumbnail()) {
            placeWhenMeasured(true);
            return;
        }
        Box self = preview.box();
        if (self == null || self.width() <= 0f || self.height() <= 0f) {
            // Still unmeasured; try again next frame rather than placing against nothing.
            placeWhenMeasured(entering);
            return;
        }

        // Centred on where the panel ends up: on a move the picture's width is still transitioning to the new
        // window's, and the panel is the picture plus its padding.
        float widening = preview.pendingWidthChange();
        if (Float.isNaN(widening)) {
            placeWhenMeasured(entering);
            return;
        }
        float endWidth = self.width() + widening;
        float endHeight = self.height();

        Box root = window.box();
        AnchoredPlacement.Rect anchor = onTheBar(entry, window);
        if (root == null || anchor == null) {
            placeWhenMeasured(entering);
            return;
        }
        var target = AnchoredPlacement.resolve(anchor, endWidth, endHeight,
                root.width(), root.height(), AnchoredPlacement.Side.TOP, GAP);

        // CENTRED OVER THE ENTRY, which resolve does not do and should not: it LEFT-ALIGNS on the cross
        // axis, which is what a dropdown wants -- a menu hangs from its button's left edge. A taskbar
        // preview is a label for the thing beneath it, so it sits over the middle of it, as Windows'
        // does. Re-clamped afterwards, or an entry near either end of a centred strip would push the
        // panel off the screen.
        float centred = anchor.x() + (anchor.width() - endWidth) / 2f;
        float widest = Math.max(0f, root.width() - endWidth);
        target.x = Math.max(0f, Math.min(centred, widest));

        cancelMotion();

        // BOTH ARE POSITION ANIMATIONS, and the entrance only stopped being one after the fact.
        //
        // The rise was a TRANSFORM plus a fade, on the reasoning that a rise is the panel arriving at a
        // position it already has and so must leave AnchoredPlacement's placement unfought. That reason
        // does not hold: nothing else writes this panel's position, which is exactly why the slide is
        // allowed to animate it directly. And the two behaved differently -- a slide onto a minimised
        // window's entry was smooth while the rise onto the same entry snapped partway, with the picture
        // being drawn by identical code either way. Whatever the transform-and-fade path was doing to a
        // texture, the position path does not do, so there is no reason to keep two mechanisms for one
        // kind of motion.
        //
        // A FIRST APPEARANCE IS PLACED WHERE IT RESTS, and rises in from the sheet's placing state as the class
        // drops: WinUI's flyout slide, a transform and a clip with no fade. Opacity is left alone: at anything
        // under 1 an element goes through a layer, which for a panel holding a window's picture is the most
        // expensive frame in the system. The move between entries stays a position animation.
        preview.removeClass(PLACING_CLASS);

        // A move slides; the sheet transitions the picture's width beside it, drawn at its final scale.
        float fromLeft = entering ? target.x : morphLeft;
        float fromTop = entering ? target.y : morphTop;
        placeAt(preview, target.x, target.y);
        // UNHITTABLE WHILE IT MOVES: a panel travelling under a resting pointer churns its hover rules and
        // the leave logic, which can start the grace timer against a pointer that never moved. The close
        // button is out of reach for the move; a control you cannot aim at yet is not a control.
        preview.setHitTest(false);
        float dx = fromLeft - target.x, dy = fromTop - target.y;
        if (entering || Math.abs(dx) < 0.01f && Math.abs(dy) < 0.01f) {
            settle = window.scheduler().after(preview, TRAVEL_NANOS / 1e9, this::motionFinished);
            return;
        }
        // The slide is a translate from where it was drawn to nothing: no layout while it moves
        slideDx = dx;
        slideDy = dy;
        Animation started = preview.animate(Arrays.asList(
                        Keyframe.at(0).set("translate", dx + "px " + dy + "px"),
                        Keyframe.at(1).set("translate", "0px 0px")),
                EffectTiming.of(SWITCH_NANOS / 1e6).easing(SLIDE_CURVE));
        slide = started;
        started.finished().thenRun(() -> {
            if (slide == started) motionFinished();
        });
    }

    /** What is left of a slide still playing along one axis, in pixels; 0 with none. */
    private float slideRemaining(float distance) {
        Animation playing = slide;
        if (playing == null) return 0f;
        Double at = playing.currentTime();
        double progress = at == null ? 1.0 : Math.min(1.0, at / (SWITCH_NANOS / 1e6));
        return distance * (float) (1.0 - SLIDE_CURVE.ease(progress));
    }

    /** Settled: the panel stops moving, so it can be aimed at again. */
    private void motionFinished() {
        slide = null;
        settle.disconnect();
        preview.setHitTest(true);
    }

    private void cancelMotion() {
        settle.disconnect();
        Animation was = slide;
        slide = null;
        if (was != null) was.cancel();
        // A CANCELLED MOTION IS ONE ANOTHER IS REPLACING, and that one turns it off again immediately --
        // but a cancel with nothing following it (a dismiss) must not leave the panel permanently deaf.
        preview.setHitTest(true);
    }

    /**
     * Shows or hides the panel outright.
     *
     * <p>{@code display} rather than opacity: a hidden preview must take no space and, more to the
     * point, must not be HITTABLE — a full-size transparent panel parked over the strip would eat every
     * click meant for the entries underneath it.</p>
     */
    /** On the panel while it is being placed and has no size to be placed against. @see #placeAndPlay */
    public static final String PLACING_CLASS = "__placing__";

    private void setPanelShown(boolean shown) {
        // `setDisplayed`, the engine's own attribute, where the old engine wrote `display` at IMPORTANT.
        // The M6.0 rule: this selector engine has no attribute selectors, so HTML's `[hidden] { display:
        // none }` cannot be written -- the box tree gives a hidden node no box instead, exactly as it
        // gives none to `display: none`, which is what the IMPORTANT write effectively did anyway.
        preview.setDisplayed(shown);
    }

}
