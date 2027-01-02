package com.crystalgui.ui.service;

import com.crystalgui.core.data.Transform2D;
import com.crystalgui.ui.box.Scrollbars;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.cursor.Cursor;
import com.crystalgui.core.cursor.CursorPicture;
import com.crystalgui.core.cursor.CursorService;
import com.crystalgraphics.platform.service.CgCursorService;
import com.crystalgui.style.property.visual.cursor.CursorImages;
import com.crystalgraphics.platform.input.CgInput;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.platform.input.CgSystemInput.Keyboard;
import com.crystalgraphics.platform.input.CgSystemInput.Mouse;
import com.crystalgui.core.data.ReadOnlyVec2f;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UISlot;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.CompositionEvent;
import com.crystalgui.ui.event.KeyboardEvent;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.event.PropagationPhase;
import com.crystalgui.ui.event.UIEvent;
import com.crystalgui.ui.input.ButtonState;
import com.crystalgui.ui.input.keymap.KeyEventType;
import com.crystalgui.ui.input.keymap.KeyStroke;
import com.crystalgui.ui.input.keymap.KeymapResolver;
import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.render.CgUiPaintContext;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleConsumer;
import java.util.function.Function;
import java.util.function.LongSupplier;
import javax.annotation.Nullable;
import org.joml.Vector2f;

/**
 * The input service: the raw platform sink, the hit test, and the dispatch — over the COMPOSED tree,
 * with retargeting, DOM propagation semantics, a pointer capture, and a mode stack consulted before
 * any of it.
 *
 * <h3>What it is not</h3>
 *
 * <p>It is not the old {@code UIInputHandler}, which was the sink, the hover cache, the focus owner,
 * the tab ring, the modal trap, the keymap ladder and the drag controller in 962 lines. Focus is
 * {@link Focus}; a live interaction is a {@link InputMode}; a keymap is the {@link Chords} seam a host
 * installs. What is left here is genuinely one job: turn platform events into tree events.</p>
 *
 * <h3>The frame model, kept</h3>
 *
 * <p>Clicks and keys dispatch immediately; hover, enter/leave, move and scroll are synthesized once
 * per frame from {@link #beginFrame()}/{@link #endFrame()}. {@code beginFrame} only INVALIDATES the
 * hover — it must never read it, because a mouse-move that arrived before the frame already
 * invalidated it, so reading here is an eager recompute against the NEW position wearing the old
 * one's name. That was the original stuck-hover bug, and the baseline is a plain field.</p>
 *
 * <h3>Coordinates</h3>
 *
 * <p>Everything here is in SURFACE pixels, which is the space the box tree's world matrices are
 * composed in (each box's zoom over the surface's device pixels) — so a hit test needs no conversion and cannot
 * disagree with what was drawn. That is the old engine's "{@code getRootTransform()} is the only
 * definition of {@code uiScale}" invariant, moved to the one place both readers already read.</p>
 */
public final class Input implements CgSystemInput.Mouse, CgSystemInput.Keyboard {

    /**
     * A keymap, as the input service sees it. The keymap itself lives outside the engine — it walks
     * scopes, holds sheets and resolves chords — and a host installs it here.
     *
     * @return whether a binding fired, in which case the keystroke is spent
     */
    public interface Chords {
        boolean resolve(@Nullable UIElement from, int key, int modifiers, boolean pressed, boolean repeat, long millis);

        /**
         * The wheel, resolved the same way and for the same reason: the widget under the pointer
         * gets first refusal on its own wheel, and only what nothing wanted becomes a shortcut —
         * which is what lets a scroller keep plain and Shift+wheel while Mod+wheel zooms, with no
         * widget hard-coding either and both remappable.
         */
        default boolean wheel(@Nullable UIElement from, float notches, int modifiers) {
            return false;
        }

        /** The presses {@link #resolve} would consume from {@code from} now, without firing any. */
        default Set<KeyStroke> claimedStrokes(@Nullable UIElement from) {
            return Set.of();
        }
    }

    /**
     * {@code detail} on a click synthesized from the keyboard — <b>zero</b>, the DOM's own signal
     * that no pointer caused it. A real press can never be 0, and a widget whose press means "the
     * pointer went down here" rather than "activate me" needs to be able to tell.
     */
    public static final int KEYBOARD_DETAIL = 0;

    private static final int BUTTONS = 8;

    private final UIDocument document;
    private final List<InputMode> modes = new ArrayList<>();
    private final ButtonState[] buttons = new ButtonState[BUTTONS];
    private final Vector2f position = new Vector2f();
    private final ReadOnlyVec2f pointer = new ReadOnlyVec2f(position);

    private boolean hoverValid;
    private @Nullable UIElement hover;
    private @Nullable UIElement lastFrameHover;
    /** @see #releaseEndedDrag */
    private boolean releaseEndedDrag;
    /** @see #forgetPress */
    private int forgottenButton = -1;

    /** What a drag begun here carries when that may leave the document; any thread reads it. */
    @Nullable
    private volatile Object portableDrag;
    @Nullable
    private ForeignDrag foreignDrag;

    /**
     * The payload of the drag now running in this document, when it is {@linkplain TransferData#portable portable}, else
     * null. Any thread: the shell reads it to offer the drag to the document under the pointer.
     */
    @Nullable
    public Object portableDrag() {
        return portableDrag;
    }

    /** Set and cleared by the drag. */
    void portableDrag(@Nullable Object payload) {
        portableDrag = payload;
    }

    /** The look of the drag now running, once it is past its threshold; any thread reads it. */
    @Nullable
    private volatile DragPreview dragPreview;

    /**
     * What the running drag looks like, or null before it activates and after it ends, and for a drag with no preview. Any
     * thread: the shell draws it while this document is a window's client.
     */
    @Nullable
    public DragPreview dragPreview() {
        return dragPreview;
    }

    void dragPreview(@Nullable DragPreview preview) {
        dragPreview = preview;
    }

    /** Makes a document's {@link DragPresenter}. Set once by the widget layer, which owns the element that draws. */
    public static volatile Function<UIDocument, DragPresenter> presenterFactory = document -> null;

    @Nullable
    private DragPresenter presenter;

    /** This document's own drawer of a drag's preview, made on first use; null when no factory is installed. */
    @Nullable
    public DragPresenter presenter() {
        if (presenter == null) presenter = presenterFactory.apply(document);
        return presenter;
    }

    private volatile boolean ghostHandedOver;

    /** Whether the shell draws the running drag's ghost itself, because the pointer left this document's windows. */
    public boolean ghostHandedOver() {
        return ghostHandedOver;
    }

    /** Any thread: the shell sets it while it draws the ghost, so the drag hides its own, which is cut off at the edge. */
    public void handOverGhost(boolean handedOver) {
        ghostHandedOver = handedOver;
    }

    /** A drag from another document, as this document's elements see it. The document's thread. */
    public ForeignDrag foreignDrag() {
        if (foreignDrag == null) foreignDrag = new ForeignDrag(this, document);
        return foreignDrag;
    }

    private @Nullable UIElement pressTarget;
    /** What is {@code :active}: the press target and all it is inside, as they were at the press. */
    private final List<UIElement> active = new ArrayList<>();
    private @Nullable UIElement keyboardPressTarget;
    private @Nullable UIElement capture;
    private float scrollDelta;
    /** Where a wheel nothing took goes: back to the host, as a key left is. */
    private @Nullable DoubleConsumer wheelLeft;

    /** Idle wheel time that ends a latched gesture, in ms — Firefox's {@code mousewheel.transaction.timeout}. */
    public static final long WHEEL_LATCH_TIMEOUT_MS = 1500L;

    /** Wheel-idle time after which a pointer move ends the latch — Firefox's {@code ignoremovedelay}. */
    public static final long WHEEL_LATCH_MOVE_DELAY_MS = 100L;

    private @Nullable UIElement wheelLatch;

    /** False from a button press until the pointer next moves. @see #pointerMovedSincePress */
    private boolean movedSincePress = true;
    private long lastWheelMillis;

    /**
     * The input's clock, in ms: the wheel latch's and a drag's speed. Not the event's: a 1.7.10 host stamps a wheel with
     * -1 so multi-click timing cannot drift.
     */
    private LongSupplier clock = System::currentTimeMillis;

    private @Nullable Chords chords;

    /**
     * The keymap every document has, built on first use — see {@link #chords()}.
     *
     * <p>Lazy so a tree nobody presses a chord in never builds a resolver, and per document because a
     * {@code Commands} is.</p>
     */
    private @Nullable Chords defaultChords;

    /**
     * The keymap in force: whatever a host installed, else the document's own.
     *
     * <p><b>A seam a host has to remember is a seam that stays empty.</b> Nothing ever called
     * {@link #setChords}, so {@code chords} was permanently null and no chord resolved anywhere — every
     * keyboard shortcut in the application was inert, and the failure was silent in the worst way,
     * because an unresolved chord falls through to ordinary dispatch and then to Tab traversal. So
     * {@code Ctrl+Tab} did not "do nothing": it cycled focus between windows, which looks like a
     * deliberate and slightly wrong feature rather than a missing one.</p>
     *
     * <p>The document already owns the {@code Commands} the keymap resolves against, so there is
     * nothing for a host to supply that is not already here. {@code setChords} stays as the override —
     * a host presenting shortcuts its own way, or a test asserting on them.</p>
     */
    private @Nullable Chords chords() {
        if (chords != null) return chords;
        if (defaultChords == null) {
            KeymapResolver resolver = new KeymapResolver(document.getCommands());
            defaultChords = new Chords() {
                @Override
                public boolean resolve(@Nullable UIElement from, int key, int modifiers,
                                       boolean pressed, boolean repeat, long millis) {
                    return resolver.resolve(from, new KeyStroke(key, modifiers),
                            pressed ? KeyEventType.PRESS : KeyEventType.RELEASE, millis, repeat);
                }

                @Override
                public boolean wheel(@Nullable UIElement from, float notches, int modifiers) {
                    return resolver.resolve(from, KeyStroke.ofWheel(notches, modifiers),
                            KeyEventType.PRESS, System.currentTimeMillis());
                }

                @Override
                public Set<KeyStroke> claimedStrokes(@Nullable UIElement from) {
                    return resolver.claimedStrokes(from);
                }
            };
        }
        return defaultChords;
    }

    /** Beats the CSS answer while a gesture owns the pointer. @see #setCursorOverride */
    private @Nullable Cursor cursorOverride;

    private volatile Cursor lastCursor = Cursor.DEFAULT;

    /** The picture shown in place of {@link #lastCursor}'s, or null. */
    private volatile @Nullable CgCursorService.Image lastCursorImage;

    /** Whether {@link #currentCursor} reaches the pointer's own cursor; off for a document another one shows. */
    private volatile boolean presentsCursor = true;

    /**
     * Whether this document sets the platform's cursor itself, which it does until told otherwise. A document that
     * another shows (an application's, in its window) turns it off and answers {@link #currentCursor} instead, so the
     * document that owns the pointer decides what it looks like.
     *
     * <pre>{@code
     * applicationDocument.input().presentsCursor(false);    // the shell asks currentCursor() over its portal
     * }</pre>
     */
    public Input presentsCursor(boolean presents) {
        this.presentsCursor = presents;
        return this;
    }

    /** Art a live gesture put at the pointer, which outranks what the tree answers. @see #pointerArt */
    private @Nullable CursorDecoration decoration;

    /**
     * Whether the default sink has been resolved, and to what.
     *
     * <p>Three states rather than two, because "no host installed one" and "there is no platform" are
     * different: the first wants the default, the second wants silence. {@code UNRESOLVED} until the
     * pointer first needs a cursor, so a tree nobody points at never asks.</p>
     */


    public Input(UIDocument document) {
        this.document = document;
    }

    // ── The mode stack ───────────────────────────────────────────────────────

    /** Pushes a live interaction above everything on the tree. The last pushed is asked first. */
    public void pushMode(InputMode mode) {
        modes.add(mode);
    }

    /** Ends a mode wherever it sits in the stack, and tells it so. A no-op if it is not there. */
    public void popMode(InputMode mode) {
        if (modes.remove(mode)) mode.ended();
    }

    /** Whether this mode is live. */
    public boolean hasMode(InputMode mode) {
        return modes.contains(mode);
    }

    /**
     * The innermost live mode of {@code type}, or null.
     *
     * <p>What "is a drag running, and which one" is asked with. {@link #hasMode} takes an INSTANCE and
     * answers a different question — whether <em>this</em> mode is still live, which is what a mode
     * asks about itself. A caller that only has a class has no instance to pass.</p>
     */
    @Nullable
    public <M extends InputMode> M mode(Class<M> type) {
        for (int i = modes.size() - 1; i >= 0; i--) {
            InputMode mode = modes.get(i);
            if (type.isInstance(mode)) return type.cast(mode);
        }
        return null;
    }

    /** The live modes, innermost first — what is asked, in the order it is asked. */
    public List<InputMode> modes() {
        List<InputMode> topFirst = new ArrayList<>(modes);
        Collections.reverse(topFirst);
        return topFirst;
    }

    // ── Seams a host installs ────────────────────────────────────────────────

    /** The presses the keymap would take from the focused element now. @see KeyClaims */
    public Set<KeyStroke> claimedStrokes() {
        Chords keymap = chords();
        return keymap == null ? Set.of() : keymap.claimedStrokes(scopeFor(document.focus().focused()));
    }

    public Input setChords(@Nullable Chords chords) {
        this.chords = chords;
        return this;
    }

    /**
     * Forces a cursor for as long as it is set, over whatever the cascade resolves.
     *
     * <pre>{@code
     * input.setCursorOverride(Cursor.GRABBING);   // a drag begins
     * input.setCursorOverride(null);                // and ends
     * }</pre>
     *
     * <p>For a live gesture, and nothing else: a marquee is not over any one element, and a resize drag
     * must keep its arrow after the pointer has left the handle. Null restores the CSS answer — a
     * gesture that forgets to clear it leaves the whole window pointing the wrong way.</p>
     */
    public Input setCursorOverride(@Nullable Cursor cursor) {
        this.cursorOverride = cursor;
        return this;
    }


    // ── Frame ────────────────────────────────────────────────────────────────

    /**
     * Invalidates the hover, so this frame's hit test runs against this frame's layout — a reflow
     * under a stationary pointer must not leave hover stale until the next real move.
     */
    public void beginFrame() {
        hoverValid = false;
    }

    /**
     * What the last frame's enter and leave events went to, or null. For a hook that runs before layout, which must
     * not ask {@link #hoverTarget}: that would answer from the frame before and keep the answer for this one.
     */
    @Nullable
    public UIElement dispatchedHover() {
        return lastFrameHover;
    }

    /**
     * The hover diff, the boundary events, the move and the wheel — once, from this frame's layout.
     *
     * @return whether the hovered element changed, which leaves {@code :hover} and anything an enter or leave
     *         listener wrote unstyled until the cascade runs again
     */
    public boolean endFrame() {
        UIElement current = hoverTarget();
        UIElement last = lastFrameHover;
        boolean changed = last != current;
        if (last == current) {
            if (current != null) send(current, new MouseEvent.Move(current, pointer));
        } else {
            UIElement common = commonComposedAncestor(last, current);
            updateHoverChain(last, current, common);
            leaveChain(last, common);
            enterChain(current, common);
        }
        if (scrollDelta != 0f) {
            MouseEvent.Scroll scroll = new MouseEvent.Scroll(current, pointer, scrollDelta);
            send(current, scroll);
            // AFTER dispatch, like a keystroke, and scoped from the POINTER rather than from focus:
            // a wheel is a pointing gesture, so zooming the editor you are hovering -- not the one
            // that happens to hold the caret -- is what every editor does.
            Chords wheelChords = chords();
            boolean taken = scroll.isDefaultPrevented();
            if (!taken && wheelChords != null) taken = wheelChords.wheel(scopeFor(current), scrollDelta, modifiers());
            if (!taken && wheelLeft != null) wheelLeft.accept(scrollDelta);
            scrollDelta = 0f;
        }
        presentCursor(current);
        lastFrameHover = current;
        return changed;
    }

    /**
     * Resolves the CSS {@code cursor} for whatever the pointer is over and pushes it once: the nearest
     * {@link CursorSource} that answers, else the cascade's.
     *
     * <p>Driven from the hover rather than from the property's change listener: the cursor is a
     * function of WHERE THE POINTER IS, so reacting to the property fires for nodes nowhere near it
     * and still misses the pointer moving onto one whose value never changed. Resolution runs every
     * frame and only the sink call is skipped — a stationary pointer can still need a different
     * cursor because the node under it changed.</p>
     *
     * <p>The walk is what makes a gesture's cursor impossible to leave behind. A canvas answers for points
     * inside itself and is simply not asked about a pointer that has moved on, where a canvas PUSHING a
     * cursor is never told it should stop.</p>
     */
    private void presentCursor(@Nullable UIElement hovered) {
        Cursor resolved = cursorOverride;
        CgCursorService.Image picture = null;
        if (resolved == null) {
            for (UIElement at = hovered; at != null && resolved == null; at = at.composedParent()) {
                if (!(at instanceof CursorSource source)) continue;
                resolved = source.cursorAt(position.x, position.y);
                if (resolved != null) picture = source.cursorImageAt(position.x, position.y);
            }
        }
        if (resolved == null) {
            resolved = resolveCursor(hovered);
            picture = declaredPicture(hovered);
        }
        // A picture is built once, so the same one is the same object
        if (resolved == lastCursor && picture == lastCursorImage) return;
        lastCursor = resolved;
        lastCursorImage = picture;
        // Inert until CrystalGraphics has a cursor adapter, which is correct for a headless tree.
        if (presentsCursor) CursorService.setCursor(resolved, picture);
    }

    /**
     * The first of {@code cursor}'s pictures that can be shown. While one is loading the keyword shows, rather than a
     * later picture that would be swapped for it.
     */
    @Nullable
    private static CgCursorService.Image declaredPicture(@Nullable UIElement hovered) {
        if (hovered == null) return null;
        CursorImages images = hovered.computedStyle().get(StylePropertyRegistry.CURSOR_IMAGE);
        if (images == null) return null;
        for (CursorPicture each : images.pictures()) {
            if (!each.failed()) return each.image();
        }
        return null;
    }

    /**
     * The spec's {@code auto} rule: {@code text} over an editable node or selectable text, {@code default} otherwise.
     * {@code cursor} is inheritable, so the cascade has already answered what a nested node shows.
     */
    private Cursor resolveCursor(@Nullable UIElement hovered) {
        if (hovered == null) return Cursor.DEFAULT;
        Cursor declared = hovered.computedStyle().get(StylePropertyRegistry.CURSOR);
        if (declared == null) return Cursor.DEFAULT;
        if (!declared.needsResolution()) return declared;
        // OVER EDITABLE CONTENT, and a SLOT is not a control -- it is a placeholder for one.
        //
        // The old engine asked the hit node and nothing else, and that was right because a composite made
        // its parts unhittable, so a press in a text control landed on the CONTROL. This engine puts a
        // caller's content in a slot, and the slot is what the pointer lands on, so asking the hit node
        // answered `default` over every line of text in the application.
        //
        // Walking all the way up is the obvious repair and over-reaches: an editor's scrollbars and its
        // fold chevrons are inside it too, and the I-beam then follows the pointer onto a scrollbar,
        // which nothing does. A slot is the only node that genuinely stands for something else, so it is
        // the only one whose question is passed on -- everything else answers for itself, exactly as it
        // did before.
        //
        // The tell for the original bug was that the I-beam appeared on press and held while dragging: a
        // press takes pointer capture, and capture substitutes the hit for the capturing element, which
        // is the control. So the resolution was correct exactly when it was asked about the right node.
        UIElement at = hovered;
        while (at instanceof UISlot) at = at.composedParent();
        if (at != null && at.consumesTextInput()) return Cursor.TEXT;
        // As a browser: over text that can be selected too
        return at != null && overWords(at) ? Cursor.TEXT : Cursor.DEFAULT;
    }

    @Nullable
    private UIElement wordsAsked;
    private float wordsX, wordsY, wordsWidth, wordsHeight;
    private boolean wordsUnder;
    private final Vector2f wordsLocal = new Vector2f();

    /** {@link TextSelection#wordsAt} where the pointer is, kept until it or the box moves: this runs every frame. */
    private boolean overWords(UIElement hit) {
        Box box = hit.box();
        if (box == null) return false;
        Vector2f at = Transform2D.apply(box.worldToLocal(), position.x, position.y, wordsLocal)
                .add(box.scrollLeft(), box.scrollTop());
        if (hit == wordsAsked && at.x == wordsX && at.y == wordsY && box.width() == wordsWidth && box.height() == wordsHeight) {
            return wordsUnder;
        }
        wordsAsked = hit;
        wordsX = at.x;
        wordsY = at.y;
        wordsWidth = box.width();
        wordsHeight = box.height();
        return wordsUnder = document.selection().wordsAt(hit, position.x, position.y);
    }

    /** The picture presented in place of {@link #currentCursor}'s, or null. */
    @Nullable
    public CgCursorService.Image currentCursorImage() {
        return lastCursorImage;
    }

    /** The cursor currently presented. Resolved, so never {@link Cursor#AUTO}. */
    public Cursor currentCursor() {
        return lastCursor;
    }

    /**
     * Draws {@code decoration} at the pointer until it is replaced or cleared. @see CursorDecoration
     *
     * <p>For art a real cursor cannot express — anything that has to follow an angle, since a cursor is
     * a native picture and can only be quantised. Keep a real cursor set underneath it.</p>
     *
     * <p>One at a time, and setting is idempotent, so a gesture may call this every frame with the
     * instance it holds and pass {@code null} when it ends. The returned handle is for the other shape —
     * set once, released later — and clears only if this decoration is still the one set, so a consumer
     * letting go cannot take a later one with it.</p>
     *
     * @return a handle that clears it
     */
    public Disposable setCursorDecoration(@Nullable CursorDecoration decoration) {
        this.decoration = decoration;
        return () -> {
            if (this.decoration == decoration) this.decoration = null;
        };
    }

    /**
     * The art set by {@link #setCursorDecoration}, ignoring what the tree would answer.
     *
     * <p>For the gesture case alone. What is actually drawn is {@link #pointerArt}.</p>
     */
    @Nullable
    public CursorDecoration cursorDecoration() {
        return decoration;
    }

    /**
     * The art drawn at the pointer right now: what a live gesture set, else the nearest
     * {@link CursorSource} that answers for this point.
     *
     * <p>The same walk {@link #presentCursor} makes, for the same reason — art a canvas answers for is art
     * it is never asked about once the pointer has left it.</p>
     */
    @Nullable
    public CursorDecoration pointerArt() {
        if (decoration != null) return decoration;
        for (UIElement at = hoverTarget(); at != null; at = at.composedParent()) {
            if (!(at instanceof CursorSource source)) continue;
            CursorDecoration asked = source.artAt(position.x, position.y);
            if (asked != null) return asked;
        }
        return null;
    }

    /**
     * Draws whatever is at the pointer — a gesture's art, or what the tree answers for this point.
     *
     * <p>Called by {@code UIDocument.paint} AFTER the tree, which is what puts it above everything,
     * outside every scissor and outside layer retention — art follows the pointer, and no box moved to
     * say so.</p>
     */
    public void paintCursorDecoration(CgUiPaintContext ctx) {
        CursorDecoration held = pointerArt();
        if (held != null) held.paint(ctx, position.x, position.y);
    }

    // ── The pointer ──────────────────────────────────────────────────────────

    /** The pointer, in surface pixels. A live view — do not retain it across frames. */
    public ReadOnlyVec2f pointer() {
        return pointer;
    }

    @Nullable
    private UIElement pointerFollower;
    @Nullable
    private UIElement pointerFollowerWithin;

    /**
     * Declares that {@code element} moves one for one with the pointer until {@link #stopFollowingPointer}: what a
     * compositor may move ahead of this document, by the pointer's travel since a frame was recorded, while the
     * document is busy. A window drag declares its window; a gesture that does not move its element exactly with the
     * pointer -- a resize, a drag that eases or snaps as it goes -- declares nothing.
     *
     * <pre>{@code
     * document.input().followPointer(window);        // the drag begins
     * document.input().stopFollowingPointer(window); // it ends, either way
     * }</pre>
     */
    public void followPointer(UIElement element) {
        followPointer(element, null);
    }

    /**
     * {@link #followPointer(UIElement)} for an element the drag keeps inside {@code within}'s box: the compositor stops
     * it at the same edges.
     */
    public void followPointer(UIElement element, @Nullable UIElement within) {
        UIElement previous = pointerFollower;
        pointerFollower = element;
        pointerFollowerWithin = within;
        restack(previous);
        restack(element);
    }

    /** Ends what {@link #followPointer} began, if {@code element} is still what follows. */
    public void stopFollowingPointer(UIElement element) {
        if (pointerFollower != element) return;
        pointerFollower = null;
        pointerFollowerWithin = null;
        restack(element);
    }

    /** A follower records under a node of its own and stacks as a context: asked again now, not at the next restyle. */
    private static void restack(@Nullable UIElement element) {
        Box box = element == null ? null : element.box();
        if (box != null) box.reclassify();
    }

    /** What follows the pointer one for one now, or null. @see #followPointer */
    @Nullable
    public UIElement pointerFollower() {
        return pointerFollower;
    }

    /** What {@link #pointerFollower} is kept inside, or null when nothing bounds it. */
    @Nullable
    public UIElement pointerFollowerWithin() {
        return pointerFollowerWithin;
    }

    /**
     * Whether the pointer has moved since the last button press.
     *
     * <pre>{@code
     * if (!window.input().pointerMovedSincePress()) return;   // entered by a rebuild under a still pointer
     * }</pre>
     *
     * <p>What tells an {@code Enter} the hand caused from one a click caused: a press that rebuilds the element
     * under a pointer that has not moved gives it a fresh enter, and a browser shows no tooltip for that until the
     * pointer moves off and back.</p>
     */
    public boolean pointerMovedSincePress() {
        return movedSincePress;
    }

    // ── The wheel latch ──────────────────────────────────────────────────────

    /**
     * The scroll view the current wheel gesture belongs to, or null between gestures.
     *
     * <pre>{@code
     * UIElement latched = window.input().wheelLatch();
     * if (latched == this) claimEvenAtTheEnd();                   // the gesture is ours: nothing chains past us
     * else if (moved) window.input().latchWheel(this);            // the first view that moves takes the gesture
     * }</pre>
     *
     * <p>How browsers keep one spin of the wheel on one scroller: Firefox's wheel transaction, Chromium's scroll
     * latching. Without it the notch after an inner list reached its end scrolled the page around it, mid-spin.
     * The gesture ends after {@link #WHEEL_LATCH_TIMEOUT_MS} without a wheel event, or when the pointer moves once
     * the wheel has been still for {@link #WHEEL_LATCH_MOVE_DELAY_MS}; the next spin chains as before.</p>
     */
    @Nullable
    public UIElement wheelLatch() {
        UIElement latched = wheelLatch;
        if (latched == null) return null;
        if (latched.document() == null || clock.getAsLong() - lastWheelMillis > WHEEL_LATCH_TIMEOUT_MS) {
            wheelLatch = null;
            return null;
        }
        return latched;
    }

    /** Gives the current wheel gesture to {@code scroller}. @see #wheelLatch */
    public void latchWheel(@Nullable UIElement scroller) {
        wheelLatch = scroller;
    }

    /** Where the input reads the time from, in ms: the wheel latch and a drag's speed. For a test that steps it. */
    public void useClock(LongSupplier millis) {
        this.clock = millis;
    }

    /** The input's time now, in ms. @see #useClock */
    public long millis() {
        return clock.getAsLong();
    }

    /**
     * Whether the button release being dispatched ended a drag that travelled — a drop, not a click.
     *
     * <pre>{@code
     * public boolean pointerUp(float x, float y, int button, int modifiers) {
     *     if (window.input().releaseEndedDrag()) return false;   // the press was a drag's
     *     selection.selectOnly(pending);
     *     return true;
     * }
     * }</pre>
     *
     * <ul>
     *   <li>Ask this, never whether a drag is running: a drag ends on its own release, before that release
     *       reaches a tool or an element, so {@code mode(Drag.class)} is null for every reader of it.</li>
     *   <li>A press that never passed the drag's threshold is a click, and answers false.</li>
     *   <li>Holds until the next pointer event.</li>
     * </ul>
     */
    public boolean releaseEndedDrag() {
        return releaseEndedDrag;
    }

    /** Marks the release being dispatched as the end of a drag that travelled. Called by the drag. */
    public void markReleaseEndedDrag() {
        releaseEndedDrag = true;
    }

    /** A cancelled drag's: its button is still down, and letting go of it is no click on what was pressed. */
    void forgetPress(int button) {
        pressTarget = null;
        forgottenButton = button;
    }

    /**
     * Says this frame's hit is no longer trustworthy — what {@link #beginFrame} does every frame, and
     * what anything that changes hit-testing WITHIN a frame (a modal opening) must do for itself.
     */
    public void invalidateHover() {
        hoverValid = false;
    }

    /** What the pointer is over: the capture target while captured, the real hit otherwise. */
    @Nullable
    public UIElement hoverTarget() {
        if (!hoverValid) {
            hover = resolveHit(position.x, position.y);
            hoverValid = true;
        }
        return hover;
    }

    /**
     * Routes every pointer event to {@code node} regardless of what is underneath — Pointer Events
     * L3's {@code setPointerCapture}, and the primitive a drag is built on.
     *
     * <p>Boundary events fall out for free: the hover resolves to the capture target for the whole
     * capture, so the per-frame diff sees no change and nothing enters or leaves. Fails silently
     * with no button down, per spec — a capture nothing can release would wedge input.</p>
     */
    public void setPointerCapture(UIElement node) {
        if (node == null || node.document() != document || !anyButtonDown()) return;
        capture = node;
        hoverValid = false;
    }

    public void releasePointerCapture() {
        if (capture == null) return;
        capture = null;
        hoverValid = false;
    }

    @Nullable
    public UIElement pointerCaptureTarget() {
        return capture;
    }

    private @Nullable UIElement resolveHit(float x, float y) {
        UIElement captured = capture;
        if (captured != null) {
            if (captured.document() == document) return captured;
            capture = null;
        }
        Focus focus = document.focus();
        Box box = document.boxes().hitTest(x, y, b -> focus.isInert(b.node()));
        return box == null ? null : box.node().refineHit(x, y);
    }

    /**
     * The modal that a click here would land under, or null.
     *
     * <p><b>Inertness makes a hit FALL THROUGH, and for modality that is the wrong answer.</b> Skipping
     * an inert subtree is right for {@code pointer-events: none} -- the pointer passes over a node, it
     * does not punch a hole in the document -- so a press on a blocked window resolved to whatever sat
     * behind it, which on a desktop is the window LAYER, whose own listener treats a press as "the user
     * clicked bare background" and deactivates. So clicking a blocked window's caption did not merely
     * fail to raise it: it took the active window away entirely, leaving a desktop reporting nothing
     * active with a dialog plainly on screen. The only way back in was to click the dialog.</p>
     *
     * <p>A modal has to SWALLOW the press instead. It is asked of the RAW hit -- the geometry, with no
     * inertness filter -- because the question is "what did the user aim at", and then of that node's
     * own scope, never the globally topmost modal: with per-window modality that would flash a window
     * the user is not looking at while the one they clicked stayed silent.</p>
     *
     * <p>Null while a pointer is captured: a drag routes every event to its capture target by
     * definition, and a drag cannot have started inside something inert.</p>
     */
    private @Nullable UIElement modalAbsorbing() {
        if (capture != null) return null;
        Box under = document.boxes().hitTest(position.x, position.y);
        return document.focus().blockingModal(under == null ? null : under.node());
    }

    private boolean anyButtonDown() {
        for (ButtonState state : buttons) {
            if (state != null && state.isPressed()) return true;
        }
        return false;
    }

    // ── Dispatch ─────────────────────────────────────────────────────────────

    /**
     * The three phases over the COMPOSED path, with the event's target RETARGETED per listener:
     * a listener outside a shadow tree is told the host, never the part — the spec's algorithm, and
     * the reason a composite can be encapsulated without every consumer knowing it is one.
     *
     * <p>Propagation is the DOM's: {@code stopPropagation} ends the WALK and the remaining
     * listeners on the same node still run; only {@code stopImmediatePropagation} ends those. The
     * old engine conflated them, which is why a listener attached to a widget's own group after its
     * constructor could never run.</p>
     */
    public void send(@Nullable UIElement target, UIEvent event) {
        if (target == null) return;
        if (!CLAIMS_CHECK || checkingKey || !(event instanceof KeyboardEvent.Down down)
                || target != document.focus().focused()) {
            dispatch(target, event);
            return;
        }
        // A press sent straight to the focus skips the keymap, so only an undeclared consumption is a finding.
        boolean declared = KeyClaims.of(document).claims(down.getKeyCode(), down.getCharacter(), down.getModifiers());
        dispatch(target, event);
        if (!declared && (down.isPropagationStopped() || down.isDefaultPrevented())) {
            reportClaim(down.getKeyCode(), down.getModifiers(), target, false, true);
        }
    }

    private void dispatch(UIElement target, UIEvent event) {
        List<UIElement> path = composedPath(target);   // root first, path.get(last) == target

        event.setPhase(PropagationPhase.CAPTURE);
        for (int i = 0; i < path.size() - 1 && !event.isPropagationStopped(); i++) {
            emit(path.get(i), target, event);
        }
        if (event.isPropagationStopped()) return;

        event.setPhase(PropagationPhase.TARGET);
        emit(target, target, event);
        if (!event.isBubbles() || event.isPropagationStopped()) return;

        event.setPhase(PropagationPhase.BUBBLE);
        for (int i = path.size() - 2; i >= 0 && !event.isPropagationStopped(); i--) {
            emit(path.get(i), target, event);
        }
    }

    private static void emit(UIElement listener, UIElement target, UIEvent event) {
        event.retarget(UIElement.retarget(target, listener));
        listener.events.emitToGroupDom(event);
        // A scroll is the default of each element on the way out, innermost first, after its own listeners
        if (event instanceof MouseEvent.Scroll scroll && event.getPhase() != PropagationPhase.CAPTURE
                && !event.isDefaultPrevented()) {
            listener.wheelScroll(scroll);
        }
    }

    /** The composed path from the document down to {@code target}, inclusive. */
    private static List<UIElement> composedPath(UIElement target) {
        List<UIElement> path = new ArrayList<>();
        for (UIElement at = target; at != null; at = at.composedParent()) path.add(at);
        Collections.reverse(path);
        return path;
    }

    @Nullable
    private static UIElement commonComposedAncestor(@Nullable UIElement a, @Nullable UIElement b) {
        if (a == null || b == null) return null;
        for (UIElement up = a; up != null; up = up.composedParent()) {
            for (UIElement down = b; down != null; down = down.composedParent()) {
                if (up == down) return up;
            }
        }
        return null;
    }

    private static void updateHoverChain(@Nullable UIElement from, @Nullable UIElement to, @Nullable UIElement common) {
        for (UIElement at = from; at != null && at != common; at = at.composedParent()) at.setHovered(false);
        for (UIElement at = to; at != null && at != common; at = at.composedParent()) at.setHovered(true);
    }

    /**
     * Fires {@code Leave} on EVERY node being left, innermost first — the pair does not bubble, and
     * the DOM still fires one per node in the chain. Firing only on the exact target means a
     * container with children never hears about the pointer at all.
     */
    private void leaveChain(@Nullable UIElement from, @Nullable UIElement common) {
        if (from == null) return;
        send(from, new MouseEvent.Move(from, pointer));
        for (UIElement at = from; at != null && at != common; at = at.composedParent()) {
            send(at, new MouseEvent.Leave(at, pointer));
        }
    }

    /** The counterpart, outermost first: an ancestor learns the pointer arrived before its child. */
    private void enterChain(@Nullable UIElement to, @Nullable UIElement common) {
        if (to == null) return;
        send(to, new MouseEvent.Move(to, pointer));
        List<UIElement> entered = new ArrayList<>();
        for (UIElement at = to; at != null && at != common; at = at.composedParent()) entered.add(at);
        for (int i = entered.size() - 1; i >= 0; i--) {
            UIElement at = entered.get(i);
            send(at, new MouseEvent.Enter(at, pointer));
        }
    }

    /**
     * Where a wheel goes that the frame's dispatch left: no listener prevented its default (a scroller scrolling does)
     * and no shortcut took it. Given the notches, positive down; null drops them. Document thread.
     *
     * <pre>{@code
     * document.input().onWheelLeft(unhandledWheels::add);    // a host gives them back to the game
     * }</pre>
     */
    public void onWheelLeft(@Nullable DoubleConsumer sink) {
        this.wheelLeft = sink;
    }

    // ── The platform sink ────────────────────────────────────────────────────

    @Override
    public boolean consumeMouseEvent(Mouse.Event event) {
        try (UIDocument.Running ignored = document.makeCurrent()) {
            return mouseEvent(event);
        }
    }

    private boolean mouseEvent(Mouse.Event event) {
        if (event.button() >= 0 && event.button() < BUTTONS) polledButtons[event.button()] = event.state();
        if (event.button() >= 0 && event.state()) document.userActivate();
        releaseEndedDrag = false;
        if (event.button() >= 0 && event.button() == forgottenButton) {
            releaseEndedDrag = !event.state();
            forgottenButton = -1;
        }
        boolean moved = event.x() != position.x || event.y() != position.y;
        if (moved) hoverValid = false;
        if (moved) movedSincePress = true;
        if (event.button() >= 0 && event.state()) movedSincePress = false;
        position.set(event.x(), event.y());
        scrollDelta += event.wheelDelta();
        if (event.wheelDelta() != 0f) {
            // READ BEFORE STAMPING, or a spin after a long pause would find a fresh stamp and keep the old latch.
            wheelLatch();
            lastWheelMillis = clock.getAsLong();
        } else if (moved && wheelLatch != null && clock.getAsLong() - lastWheelMillis > WHEEL_LATCH_MOVE_DELAY_MS) {
            wheelLatch = null;
        }

        for (InputMode mode : modes()) {
            if (mode.pointerMoved(position.x, position.y)) break;
        }
        if (event.button() == -1) return false;

        // THE POPOVER STACK AS IT STOOD BEFORE ANYONE SAW THE PRESS. @see #button
        int shownBefore = event.state() ? document.dismiss().showSeq() : 0;
        List<UIElement> pressedWithin = event.state()
                ? document.dismiss().pressedWithin(hoverTarget()) : List.of();
        for (InputMode mode : modes()) {
            if (mode.pointerButton(event.button(), event.state(), position.x, position.y)) {
                // A CONSUMED PRESS STILL DISMISSES.
                //
                // Light dismiss lives in the dispatch path below, which a claimed press never reaches --
                // so on a surface whose tool consumes every left press, an open menu could not be closed
                // by clicking the thing it was about. Who HANDLES a press and whether a press happened
                // are different questions, and only the second one concerns the popover stack.
                if (event.state()) document.dismiss().lightDismiss(pressedWithin, shownBefore);
                return true;
            }
        }
        return button(event);
    }

    private boolean button(Mouse.Event event) {
        UIElement absorbedBy = modalAbsorbing();
        if (absorbedBy != null) {
            // SWALLOWED, and only a press is worth reporting -- a release has no gesture in it.
            if (event.state()) {
                document.focus().blockedScopeOf(absorbedBy).pressBlocked(absorbedBy);
                absorbedBy.refusedPress();
            }
            return true;
        }
        UIElement target = hoverTarget();
        int ordinal = event.button();
        ButtonState state = buttonState(ordinal);
        if (state != null) {
            if (event.state() && target != pressTarget) state.resetDetail();
            state.setState(event.state(), event.millis(), event.x(), event.y());
        }
        int detail = state == null ? 1 : state.getDetail();

        if (event.state()) {
            pressTarget = target;
            // THE POPOVER STACK AS IT STOOD BEFORE DISPATCH, read now and acted on after.
            //
            // A popover opened FROM a mouse-down handler must not be closed by the very press that
            // opened it -- it would appear never to open at all -- so light dismiss judges against the
            // stack as it was when the press landed, not as it is once the press has been delivered.
            int shownBefore = document.dismiss().showSeq();
            // AND WHAT THE PRESS IS INSIDE, read at the same moment and for the same reason: the press
            // can detach the node it landed on. @see Dismiss#pressedWithin
            List<UIElement> pressedWithin = document.dismiss().pressedWithin(target);
            if (ordinal == 0) activate(target);
            document.focus().pressed(target, ordinal, false);
            MouseEvent.Down down = new MouseEvent.Down(target, pointer, ordinal, detail);
            send(target, down);
            // A press's default action, as selecting is in a browser: whatever stopped it on the way, not what prevented it
            // A press on a scrollbar drags it, and selects no text
            if (down.isDefaultPrevented() || !Scrollbars.press(target, position.x, position.y, ordinal)) {
                document.selection().press(down);
            }
            // AFTER the dispatch, which is the spec's order and browsers': dismissing first tears down
            // the tree under an undelivered event, so the press would never reach what it landed on.
            // On press rather than the spec's press/release pair -- that pairing exists for
            // text-selection drags, which this engine has no equivalent of.
            document.dismiss().lightDismiss(pressedWithin, shownBefore);
        } else {
            boolean wasPressTarget = target == pressTarget;
            if (ordinal == 0) deactivate();
            send(target, new MouseEvent.Up(target, pointer, ordinal, detail, wasPressTarget));
            // Implicit release AFTER the up is delivered -- the spec's ordering, and what lets a drag
            // end anywhere on screen rather than only over its source.
            if (!anyButtonDown()) releasePointerCapture();
        }
        return false;
    }

    /**
     * Takes the press away with no release, and so no click, as a browser's {@code pointercancel}: the window lost
     * focus, or what showed this document went. A drag in progress is cancelled.
     *
     * <pre>{@code
     * document.input().cancelPointer();
     * }</pre>
     */
    public void cancelPointer() {
        try (UIDocument.Running ignored = document.makeCurrent()) {
            Drag drag = mode(Drag.class);
            if (drag != null) drag.cancel();
            deactivate();
            pressTarget = null;
            releasePointerCapture();
            Arrays.fill(buttons, null);
            Arrays.fill(polledButtons, false);
        }
    }

    /**
     * A press that went to a surface shown inside {@code slot}: focus and whatever listens round it act as for any
     * press there, menus outside it close, and nothing is held.
     */
    public void pressedInside(UIElement slot, int button) {
        try (UIDocument.Running ignored = document.makeCurrent()) {
            int shownBefore = document.dismiss().showSeq();
            List<UIElement> pressedWithin = document.dismiss().pressedWithin(slot);
            document.focus().pressed(slot, button, false);
            send(slot, new MouseEvent.Down(slot, pointer, button, 1));
            document.dismiss().lightDismiss(pressedWithin, shownBefore);
        }
    }

    /** {@code :active} is on what is pressed and on every element round it, as in a browser. */
    private void activate(@Nullable UIElement target) {
        deactivate();
        for (UIElement at = target; at != null; at = at.composedParent()) {
            at.setPressed(true);
            active.add(at);
        }
    }

    private void deactivate() {
        for (UIElement at : active) at.setPressed(false);
        active.clear();
    }

    /**
     * Whether the last press began on {@code element} or inside it: what tells a click on a container's contents from a
     * release that only ended there.
     *
     * <pre>{@code
     * card.onMouseUp.connect(event -> {
     *     if (document().input().pressBeganIn(card)) open();
     * });
     * }</pre>
     */
    public boolean pressBeganIn(UIElement element) {
        for (UIElement at = pressTarget; at != null; at = at.composedParent()) if (at == element) return true;
        return false;
    }

    /**
     * Whether a mouse button is held right now.
     *
     * <p>What a gesture starting from a mouse-down handler needs in order to know which button it is
     * ABOUT: the press has already been dispatched by then, so the only record of it is here.</p>
     */
    public boolean isButtonDown(int button) {
        ButtonState state = buttonState(button);
        return state != null && state.isPressed();
    }

    private @Nullable ButtonState buttonState(int button) {
        if (button < 0 || button >= BUTTONS) return null;
        if (buttons[button] == null) buttons[button] = new ButtonState();
        return buttons[button];
    }

    /**
     * An input method's run in progress, sent to the focus owner as a {@link CompositionEvent}.
     *
     * <pre>{@code
     * // a host whose toolkit reports composition (Minecraft 26.3's PreeditEvent)
     * boolean shown = document.input().consumeComposition(preedit.fullText(), preedit.caretPosition());
     * }</pre>
     *
     * @param text the whole run so far; empty when the composition ended
     * @return whether a node showed it -- when false, a host may draw the run itself
     */
    public boolean consumeComposition(String text, int caret) {
        try (UIDocument.Running ignored = document.makeCurrent()) {
            return composition(text, caret);
        }
    }

    private boolean composition(String text, int caret) {
        UIElement focused = document.focus().focused();
        if (focused == null) return false;
        CompositionEvent event = new CompositionEvent(focused, text, caret);
        send(focused, event);
        return event.isPropagationStopped() || event.isDefaultPrevented();
    }

    /** The focus owner's {@link UIElement#textInputArea()}, or null with nothing focused. */
    @Nullable
    public float[] textInputArea() {
        UIElement focused = document.focus().focused();
        return focused == null ? null : focused.textInputArea();
    }

    @Override
    public boolean consumeKeyboardEvent(Keyboard.Event event) {
        try (UIDocument.Running ignored = document.makeCurrent()) {
            return keyboardEvent(event);
        }
    }

    /** {@code -Dcrystalgui.input.claimsCheck=true}: report presses where {@link KeyClaims} and dispatch disagree. */
    private static final boolean CLAIMS_CHECK = Boolean.getBoolean("crystalgui.input.claimsCheck");

    /** Each disagreement once: key, modifiers, the focused class and both answers. */
    private static final Set<String> CLAIMS_REPORTED = ConcurrentHashMap.newKeySet();

    /** Set while {@link #keyboardEvent} checks a press, so {@link #send} does not check it again. */
    private boolean checkingKey;

    private boolean keyboardEvent(Keyboard.Event event) {
        if (event.key() >= 0 && event.key() < KEYS) heldKeys[event.key()] = event.pressed();
        if (event.pressed()) document.userActivate();
        // A shortcut is not keyboard navigation: Ctrl+C after a click leaves the next scripted focus unringed.
        if (event.pressed() && !isChord(modifiers())) document.focus().keyPressed();
        if (!CLAIMS_CHECK || !event.pressed()) return decideKey(event);
        // Asked before dispatch: a claim reads live state, which the press itself changes.
        boolean claimed = KeyClaims.of(document).claims(event.key(), event.character(), modifiers());
        UIElement focused = document.focus().focused();
        checkingKey = true;
        boolean consumed;
        try {
            consumed = decideKey(event);
        } finally {
            checkingKey = false;
        }
        if (claimed != consumed) reportClaim(event.key(), modifiers(), focused, claimed, consumed);
        return consumed;
    }

    /** {@code focused} is the focus the declaration was taken against; the report adds where dispatch left it. */
    private void reportClaim(int key, int modifiers, @Nullable UIElement focused, boolean declared, boolean consumed) {
        UIElement after = document.focus().focused();
        String report = "key " + key + " mods " + modifiers + " on " + path(focused)
                + (after != focused ? " (then " + path(after) + ")" : "")
                + ": declared " + declared + ", dispatch " + consumed;
        if (CLAIMS_REPORTED.add(report)) CrystalGuiCore.LOGGER.warn("[key-claims] {}", report);
    }

    private static String path(@Nullable UIElement element) {
        if (element == null) return "nothing";
        StringBuilder out = new StringBuilder();
        for (int depth = 0; element != null && depth < 4; element = element.composedParent(), depth++) {
            out.append(depth == 0 ? "" : " < ").append(element.getClass().getSimpleName());
        }
        return out.toString();
    }

    private boolean decideKey(Keyboard.Event event) {
        int modifiers = modifiers();
        for (InputMode mode : modes()) {
            boolean taken = event.pressed()
                    ? mode.keyPressed(event.key(), modifiers, event.repeat())
                    : mode.keyReleased(event.key(), modifiers);
            if (taken) return true;
        }

        UIElement focused = document.focus().focused();
        // I6: A MODIFIED CHORD GOES TO THE KEYMAP FIRST unless the target claims it.
        //
        // The old order was the reverse -- dispatch, then the keymap on whatever nothing consumed --
        // which is right for an unmodified key (a control owns its own typing) and is what forced
        // every text widget to keep a YIELD LIST: `TextEditor` had to know that Tab must be given up
        // when a modifier is held, `SearchReplaceBar` had the same gap, and a `return true` on a chord
        // a widget did not want was indistinguishable from that widget handling it. Asking the widget
        // to CLAIM what it wants inverts that: the list is of what a widget takes, which it knows.
        boolean chorded = event.pressed() && isChord(modifiers)
                && (focused == null || !focused.claimsChord(event.key(), modifiers));
        Chords keymap = chords();
        if (chorded && keymap != null
                && keymap.resolve(scopeFor(focused), event.key(), modifiers, true, event.repeat(), event.millis())) {
            return true;
        }

        // With nothing focused a key goes to the document, as the DOM's goes to the body: a screen's own keys (a
        // container's number keys) work before anything is clicked
        UIElement target = focused != null ? focused : document;
        if (event.pressed()) {
            KeyboardEvent.Down down = new KeyboardEvent.Down(target, event.key(), event.character(),
                    event.repeat(), modifiers, event.millis());
            send(target, down);
            boolean consumed = down.isPropagationStopped() || down.isDefaultPrevented();
            // THE ACCESSOR, NOT THE FIELD. `chords` is null until a host installs one, and `chords()`
            // is what falls back to the document's own command registry -- so reading the field here
            // skipped the keymap entirely for every UNMODIFIED key on every host that never called
            // `setChords`, while the modified-chord path above (which uses the accessor) worked.
            //
            // What that looked like: `Space` is bound to `graph.createNode`, and with the keymap
            // skipped it fell through to `activation` instead, which synthesized a press on the focused
            // node. The graph is focusable so its commands can resolve, so Space started a canvas PAN
            // and the create menu never opened -- two symptoms that read as a broken binding and a
            // broken gesture rather than as one lookup asking the wrong thing.
            if (!consumed && keymap != null
                    && keymap.resolve(scopeFor(focused), event.key(), modifiers, true, event.repeat(), event.millis())) {
                return true;
            }
            // ONE KEYSTROKE DOES ONE THING: traversal and activation are gated on the same answer.
            if (!consumed) consumed = document.focus().moveTabFocus(event.key(), modifiers);
            if (!consumed) activation(event, focused);
            // ESCAPE IS A CASCADE, and this is its last rung.
            //
            // AFTER dispatch and only on a key nothing consumed, which is the same rule the keymap
            // follows and for the same reason: a control gets first refusal on its own keystrokes, so
            // a search box clears its query before the dialog around it closes. The mode stack above
            // has already had it -- a live drag eats Escape before any of this -- and `Dismiss` walks
            // the close-watcher stack from the top, so a dropdown opened inside a modal closes first
            // and only a second Escape reaches the modal.
            if (!consumed && event.key() == CgKeyCodes.KEY_ESCAPE) {
                consumed = document.dismiss().escape(scopeFor(focused));
            }
            // AND THE HOST IS TOLD. The platform acts on what is left over -- a GuiScreen closes on an
            // Escape nobody wanted -- so reporting a consumed key as untouched closes the screen under
            // whatever just handled it.
            return consumed;
        }
        KeyboardEvent.Up up = new KeyboardEvent.Up(target, event.key(), event.character(),
                event.repeat(), modifiers, event.millis());
        send(target, up);
        // The accessor here too -- a release must reach the same keymap the press did, or a
        // hold-to-open gesture never hears that its key came up. @see #consumeKeyboardEvent
        if (keymap != null) keymap.resolve(scopeFor(focused), event.key(), modifiers, false, false, event.millis());
        activation(event, focused);
        return false;
    }

    /**
     * Where the keymap starts walking: the focused node, or the DOCUMENT when nothing holds focus.
     *
     * <p>Not a detail. The old handler returned before ever reaching the keymap on a null focus,
     * which made every application-wide binding — the command palette, save, quit — dead until the
     * user happened to click something focusable first. A browser hands the keystroke to the
     * document; so do we.</p>
     */
    private UIElement scopeFor(@Nullable UIElement from) {
        return from != null ? from : document;
    }

    /** A chord is a MODIFIED keystroke; Shift alone is a character, not a chord. */
    private static boolean isChord(int modifiers) {
        return CgModifiers.hasCtrl(modifiers)
                || CgModifiers.hasAlt(modifiers);
    }

    // ── Held keys and buttons ────────────────────────────────────────────────

    private static final int[] MODIFIER_KEYS = {
            CgKeyCodes.KEY_LSHIFT, CgKeyCodes.KEY_RSHIFT, CgKeyCodes.KEY_LCONTROL, CgKeyCodes.KEY_RCONTROL,
            CgKeyCodes.KEY_LMENU, CgKeyCodes.KEY_RMENU, CgKeyCodes.KEY_LMETA, CgKeyCodes.KEY_RMETA};
    private static final int KEYS = 512;

    /** As the dispatched events and the frame's {@link #reconcile} left them. */
    private final boolean[] heldKeys = new boolean[KEYS];
    /**
     * The buttons a poll reads ({@link #isButtonDownNow}): reconciled with the platform, so a release the window never
     * delivered ends a repeat. A gesture asks {@link #isButtonDown}, the press it was dispatched, which no frame resets.
     */
    private final boolean[] polledButtons = new boolean[BUTTONS];
    /** Whether {@link #modifiers} and {@link #isKeyDown} answer from the events rather than the platform. */
    private boolean heldFromEvents;

    /**
     * Answers key and button state from the events this service dispatched rather than from the platform: for a
     * document that runs off the client thread, where the platform's state is the window's now, not the event's.
     */
    public void answerFromEvents() {
        heldFromEvents = true;
    }

    /**
     * The modifier bits held as of the event being handled ({@code CgModifiers}). A raw {@code Keyboard.Event}
     * carries none; with no toolkit (a headless test) nothing is held.
     */
    public int modifiers() {
        if (foreignDrag != null && foreignDrag.held() >= 0) return foreignDrag.held();
        if (!heldFromEvents) return CgInput.modifiers();
        int held = CgModifiers.NONE;
        if (heldKeys[CgKeyCodes.KEY_LSHIFT] || heldKeys[CgKeyCodes.KEY_RSHIFT]) held |= CgModifiers.SHIFT;
        if (heldKeys[CgKeyCodes.KEY_LCONTROL] || heldKeys[CgKeyCodes.KEY_RCONTROL]) held |= CgModifiers.CTRL;
        if (heldKeys[CgKeyCodes.KEY_LMENU] || heldKeys[CgKeyCodes.KEY_RMENU]) held |= CgModifiers.ALT;
        if (heldKeys[CgKeyCodes.KEY_LMETA] || heldKeys[CgKeyCodes.KEY_RMETA]) held |= CgModifiers.SUPER;
        return held;
    }

    /** Whether {@code key} ({@code CgKeyCodes}) is held, as of the event being handled.. */
    public boolean isKeyDown(int key) {
        if (!heldFromEvents) return CgInput.isKeyDown(key);
        return key >= 0 && key < KEYS && heldKeys[key];
    }

    /**
     * The modifier keys and buttons the platform holds now, packed for {@link #reconcile}: read once a host frame on
     * the client thread, so a release the window never delivered (focus lost mid-chord) does not stay held.
     */
    public static int platformHeld() {
        int packed = 0;
        for (int i = 0; i < MODIFIER_KEYS.length; i++) if (CgInput.isKeyDown(MODIFIER_KEYS[i])) packed |= 1 << i;
        for (int b = 0; b < BUTTONS; b++) if (CgInput.isMouseDown(b)) packed |= 1 << (MODIFIER_KEYS.length + b);
        return packed;
    }

    /** Takes {@link #platformHeld}'s reading on the document's thread. */
    public void reconcile(int platformHeld) {
        for (int i = 0; i < MODIFIER_KEYS.length; i++) heldKeys[MODIFIER_KEYS[i]] = (platformHeld & (1 << i)) != 0;
        for (int b = 0; b < BUTTONS; b++) polledButtons[b] = (platformHeld & (1 << (MODIFIER_KEYS.length + b))) != 0;
    }

    /** {@link #modifiers} of the document running on this thread; outside any, the platform's. */
    public static int modifiersNow() {
        UIDocument running = UIDocument.current();
        return running == null ? CgInput.modifiers() : running.input().modifiers();
    }

    /** {@link #isKeyDown} of the document running on this thread; outside any, the platform's. */
    public static boolean isKeyDownNow(int key) {
        UIDocument running = UIDocument.current();
        return running == null ? CgInput.isKeyDown(key) : running.input().isKeyDown(key);
    }

    /**
     * Whether mouse {@code button} is held, for a poll that must stop when it is released anywhere (a repeat): the
     * running document's, reconciled with the platform each host frame; outside any document, the platform's.
     */
    public static boolean isButtonDownNow(int button) {
        UIDocument running = UIDocument.current();
        if (running == null || !running.input().heldFromEvents) return CgInput.isMouseDown(button);
        return button >= 0 && button < BUTTONS && running.input().polledButtons[button];
    }

    /**
     * Space/Enter over a focused node synthesize the same press a mouse would — which is the whole
     * of keyboard activation, and why {@code Button} contains no keyboard code.
     */
    private void activation(Keyboard.Event event, @Nullable UIElement focused) {
        if (focused == null) return;
        if (event.key() != CgKeyCodes.KEY_SPACE
                && event.key() != CgKeyCodes.KEY_RETURN) return;
        // A text-editing node takes Space as a character; synthesizing a press would fire its
        // handlers every time somebody typed a space, at wherever the pointer happens to be.
        if (focused.consumesTextInput()) return;

        if (event.pressed() && !event.repeat()) {
            keyboardPressTarget = focused;
            activate(focused);
            send(focused, new MouseEvent.Down(focused, pointer, 0, KEYBOARD_DETAIL));
        } else if (!event.pressed()) {
            boolean wasPressTarget = focused == keyboardPressTarget;
            deactivate();
            send(focused, new MouseEvent.Up(focused, pointer, 0, KEYBOARD_DETAIL, wasPressTarget));
            keyboardPressTarget = null;
        }
    }

    // ── Forgetting ───────────────────────────────────────────────────────────

    /**
     * Drops every reference to a node that has left the tree or been frozen — hover, the press
     * target, the capture. Focus is {@link Focus}'s to drop.
     *
     * <p>The old engine forgot focus and not hover, so deleting the node under the pointer left the
     * baseline in a detached subtree and the next diff asked for a common ancestor across two trees:
     * a walk that never converges.</p>
     */
    public void forget(UIElement node) {
        for (UIElement at : node.composedSubtree()) {
            if (hover == at) {
                hover = null;
                hoverValid = false;
            }
            if (lastFrameHover == at) lastFrameHover = null;
            if (pressTarget == at) pressTarget = null;
            if (keyboardPressTarget == at) keyboardPressTarget = null;
            if (capture == at) capture = null;
            at.setHovered(false);
            at.setPressed(false);
            active.remove(at);
        }
    }
}
