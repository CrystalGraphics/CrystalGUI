package com.crystalgui.widget.overlay;

import com.crystalgraphics.media.audio.CgSounds;
import com.crystalgraphics.platform.CgSystemSounds;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.event.EventListenerGroup;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.contract.Event;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.core.window.WindowClamp;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;
import java.util.ArrayList;
import java.util.List;
import com.crystalgui.ui.event.CloseEvent;
import com.crystalgui.ui.input.FocusPolicy;
import java.util.function.Function;

import org.joml.Vector2f;

import com.crystalgui.ui.service.AnchoredPlacement;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import dev.vfyjxf.taffy.style.TaffyPosition;
import javax.annotation.Nullable;
import lombok.Getter;

/**
 * A floating, movable panel — the web's {@code <dialog>}.
 *
 * <p>Named for the element it ports rather than "window", because {@link UIDocument} already means this
 * engine's {@code Document} analogue and reusing the word would be actively misleading.</p>
 *
 * <h3>Two entry points, and the difference is not cosmetic</h3>
 * <p>{@link #show()} is modeless and {@link #showModal()} is modal. What separates them is INERTNESS: a
 * modal outranks everything and makes everything else {@link UIElement#isInert() inert}, where several
 * modeless dialogs coexist and order themselves against each other by {@code z-index}.</p>
 *
 * <p><b>Both are hosted out of whatever raised them, which is a divergence from the spec</b>, where only
 * the modal form joins the top layer and a modeless one stays in ordinary flow. The web has no movable
 * dialog; this one is DRAGGED, and left in flow its containing block is the panel that opened it — so it
 * clamped to that rectangle and was clipped by it. {@link #promoteIfFree} says where it goes instead and
 * why that is not the top layer either.</p>
 *
 * <h3>Escape closes a modal, and only a modal</h3>
 * <p>Only {@code showModal()} "establishes a close watcher" — the machinery that turns a close request
 * (Escape) into a cancelable {@code cancel} event and then a close. {@code show()}'s algorithm contains
 * no reference to one, so <b>a modeless dialog does not close on Escape in a browser either</b>, and does
 * not here. See {@link #requestClose()} and {@link #onCancel}.</p>
 *
 * <p>An earlier revision closed on Escape regardless, and worse, only when focus happened to be inside —
 * an accidental middle ground that was neither the web's behaviour nor a coherent one of its own.</p>
 *
 * <p>A modeless panel therefore needs a <b>close button</b>, which browsers leave entirely to the author
 * because their dialogs ship no chrome. This one has chrome — a title bar to drag — so it carries a
 * {@code dialog-close} button too.</p>
 *
 * <h3>Moving is ours</h3>
 * <p>Nothing in CSS or HTML moves an element by pointer; every draggable window on the web is library
 * code over pointer events, and so is this. It runs on P2's positional drag from the
 * {@code dialog-title-bar}, and writes {@code left}/{@code top} at <b>{@code INLINE}</b> origin — the
 * same choice CSS {@code resize} mandates for the size it writes, so the two stay consistent and an
 * author's {@code !important} can still pin a dialog in place.</p>
 */
public class Dialog extends UIElement {

    /**
     * The class of a glass dialog, one that floats over what opened it: its close button is a rounded square.
     *
     * <pre>{@code
     * Dialog picker = new Dialog("Icon color");
     * picker.addClass(Dialog.FLOATING_CLASS);
     * }</pre>
     */
    public static final String FLOATING_CLASS = "dialog-floating";

    public static final Name NAME = Name.of("dialog");

    public static final State<Dialog, String> TITLE =
            State.<Dialog, String>of("title", StateTypes.STRING, Dialog::getTitle, Dialog::setTitle, "")
                    .omittedWhen("")
                    .describedAs("The text in the title bar.");

    /**
     * The user asked to close it. The veto path -- M4 is where the answer travels back, and until then
     * a server hears the request and decides what to do about it.
     */
    public static final Event<Dialog, Void> CLOSE_REQUESTED =
            Event.signal("closeRequested",
                    (dialog, sink) -> dialog.getCloseButton().attachListener(sink));

    /** A dialog is a container: its content is described children, not internals. */
    public static final WidgetContract<Dialog> CONTRACT = WidgetContracts.register(
            WidgetContract.of(Dialog.class, "dialog")
                    .state(TITLE)
                    .event(CLOSE_REQUESTED)
                    .withDescribedChildren()
                    .build());


    public static final String TITLE_BAR_CLASS = "dialog-title-bar";
    /** On the title text, so a theme can reach it — the same hook Button and
     * Checkbox use for theirs. */
    public static final String LABEL_CLASS = "dialog-title";
    public static final String CONTENT_CLASS = "dialog-content";
    public static final String CLOSE_CLASS = "dialog-close";
    /** The modal scrim, {@code ::backdrop} to a sheet — see {@link #showModal()}. */
    public static final String BACKDROP_CLASS = "dialog-backdrop";
    /** {@code :state(dimmed)} on the backdrop of a dialog that {@link #dimBackdrop dims the page}. */
    public static final String DIMMED_STATE = "dimmed";

    /**
     * On the dialog while it is open.
     *
     * <p>Without it a dialog has no CSS-visible open state, and so cannot be <b>animated at all</b>: a box
     * coming out of {@code display: none} has no previous opacity to interpolate from, which is the exact
     * problem {@code @starting-style} exists to solve on the web. The pair — a resting value in the base
     * rule and the open value on this class — is what gives a transition something to run between, and it
     * is the arrangement {@code menu::part(items)} already uses.</p>
     */
    public static final String OPEN_STATE = "shown";

    /** {@code :state(pulse)}, on a modal once a click was swallowed by it: the sheet's pulse plays under it. */
    public static final String PULSE_STATE = "pulse";

    @Override
    public void refusedPress() {
        pulse();
    }

    private static final String BLOCKED_SOUND = "--dialog-blocked-sound";

    private void playBlockedSound() {
        String named = variable(BLOCKED_SOUND);
        if (named == null) return;
        named = named.trim();
        if (named.length() > 1 && (named.charAt(0) == '"' || named.charAt(0) == '\'')) {
            named = named.substring(1, named.length() - 1);
        }
        if (named.equals("system-alert")) CgSystemSounds.alert();
        else if (!named.equals("none") && !named.isEmpty()) CgSounds.play2D(named);
    }

    /**
     * Says "this dialog is why that click did nothing" — Windows' exact behaviour.
     *
     * <p>Without it, window-scoped modality's failure mode reads as <em>this window ignores my
     * clicks</em>, which is indistinguishable from a bug. The visible half is the sheet's animation under
     * {@link #PULSE_STATE}; the audible half is what {@code --dialog-blocked-sound} names:</p>
     *
     * <pre>{@code
     * dialog { --dialog-blocked-sound: system-alert; }                   // the system's own, the default
     * .quest-dialog { --dialog-blocked-sound: "mymod:sounds/nope.ogg"; }  // a sound of yours
     * .quiet-dialog { --dialog-blocked-sound: none; }
     * }</pre>
     *
     * <p>Each click plays it again from its start: a second click at a stuck window that did nothing would be the
     * exact complaint this exists to answer.</p>
     */
    public void pulse() {
        if (document() == null) return;
        playBlockedSound();
        if (!hasState(PULSE_STATE)) {
            setState(PULSE_STATE, true);
            return;
        }
        for (Animation each : heldAnimations()) {
            if (each.animationName() == null) continue;
            each.currentTime(0);
            each.play();
        }
    }

    /** Emitted after the dialog closes, however it was closed. */
    public final Signal.Action onClosed = new Signal.Action();

    /** The spec's cancelable {@code cancel} event — Escape on a modal. {@code preventDefault()} keeps
     * the dialog open. Never fires for a modeless dialog, which establishes no close watcher. */
    public final EventListenerGroup<UIElement, CloseEvent.Cancel> onCancel = events.getGroup(CloseEvent.Cancel.class);

    private final UIElement titleBar;
    private final Button closeButton;
    private final UIText titleLabel;
    @Getter
    private final UIElement content;

    @Getter
    private boolean open;
    /** Whether this was opened with {@link #showModal()} rather than {@link #show()}: {@code :modal}. */
    @Getter
    private boolean modal;
    /** Built lazily: a modeless dialog never needs one, and most dialogs are modeless. */
    private UIElement backdrop;
    private boolean dims;
    private boolean dragsAnywhere;

    /** The window this dialog is modal INSIDE, or null when it is modal over the whole screen. */
    @Nullable

    /** Position at the moment a move began. Accumulating from here rather than from the live box
     * keeps the drag from compounding its own deltas — same reason {@code UIResizer} snapshots size. */
    private float dragStartLeft, dragStartTop;

    /** The dialog's position, as last applied and clamped. The source of truth — see applyPosition
     * for why this must not be re-derived from the resolved box. */
    private float posLeft, posTop;

    /** Focus to hand back on close — the spec's "if a previously focused element exists, focus
     * returns to it". Without it, closing a dialog drops the user's place in the page entirely. */
    @Nullable
    private UIElement focusBeforeOpen;

    /** The keyboard's ring, and the button it is on. */
    private final UIElement focusRing = new UIElement();
    @Nullable
    private Button ringed;

    /** The ring a sheet slides between a row's buttons: {@code :state(shown)}, and {@code parked} once it
     * has been placed, from when it slides. */
    public static final String FOCUS_RING_CLASS = "dialog-focus-ring";
    private static final String RING_SHOWN = "shown", RING_PARKED = "parked";
    /** {@code :state(ring-carried)} on a button whose ring the dialog's draws. */
    private static final String RING_CARRIED = "ring-carried";

    /** The no-argument constructor the registry's factory needs. @see Button#Button() */
    public Dialog() {
        this("");
    }

    public Dialog(String title) {
        super(NAME);
        // On the constructor every other one chains THROUGH, not on the no-arg one: put it there and
        // a dialog built with a title -- which is most of them, and is what the covering test uses --
        // never makes the declaration at all.
        refusePublicChildren();
        // Out of flow and positioned: a floating panel is placed by left/top against its containing
        // block, not laid out among its siblings.
        StyleGroup.defaultPipeline(getStyle().getLayoutGroup(),
                l -> l.display(TaffyDisplay.FLEX).positionType(TaffyPosition.ABSOLUTE).flexDirection(FlexDirection.COLUMN));

        titleLabel = new UIText(title == null ? "" : title);
        titleLabel.addClass(LABEL_CLASS);
        titleLabel.setHitTest(false);

        titleBar = new UIElement();
        titleBar.addClass(TITLE_BAR_CLASS);
        titleBar.append(titleLabel);
        appendStructural(titleBar);
        // Grabbing it keeps the caret where it is typing
        titleBar.set(Attribute.RETAINS_FOCUS, true);

        content = new UIElement();
        content.addClass(CONTENT_CLASS);
        appendStructural(content);

        // NO LABEL: the mark is an `overlay` icon from the sheet, the same one the window frame's close
        // control uses. A typed "x" beside it would draw twice.
        closeButton = new Button();
        closeButton.addClass(CLOSE_CLASS);
        closeButton.attachListener(this::close);
        titleBar.append(closeButton);

        titleBar.onMouseDown.attachListener((el, event) ->
                beginMove(event.getPosition().x(), event.getPosition().y()), false, false);

        setFocusPolicy(FocusPolicy.FOCUSABLE);
        applyOpenState();
        installEscapeToClose();
        installArrowsBetweenButtons();
        installSlidingRing();
    }

    /**
     * Escape closes it — but only while focus is inside it.
     *
     * <h3>A bubbling listener, deliberately not a close watcher</h3>
     *
     * <p>The close-watcher stack is the engine's usual Escape route, and it is a <b>window-wide</b> stack
     * whose topmost entry wins wherever focus happens to be. That is right for a modal, which already
     * establishes one in {@link #showModal()}, and wrong for a modeless dialog: it would eat Escape from
     * the editor behind it, where Escape already means something. Bubbling gets "while focused" for free,
     * since an event only reaches this dialog when the focused element is inside it.</p>
     *
     * <p>Goes through {@link #requestClose()} rather than {@link #close()}, so a cancelable
     * {@link #onCancel} can veto it — the same courtesy the modal path already gets, rather than a second
     * way out that skips the hook.</p>
     *
     * <p>A modal never reaches this: its close watcher consumes Escape before dispatch runs at all, so the
     * two cannot both fire.</p>
     */
    private void installEscapeToClose() {
        onKeyDown.connect(event -> {
            if (!open || event.getKeyCode() != CgKeyCodes.KEY_ESCAPE) return;
            if (requestClose()) event.stopPropagation();
        });
    }

    /**
     * Left and Right move focus between the buttons of a row — the answers at the foot of a dialog —
     * wrapping at either end, as a Windows message box and a Swing option pane both do.
     *
     * <p>Only while a BUTTON holds focus, so a field in the dialog keeps its caret keys; and only among
     * that button's siblings, so the title bar's close control is never one of the answers. The
     * focused element is read from {@code Focus} rather than the event target, which is retargeted to
     * this dialog for a button inside its structure.</p>
     */
    private void installArrowsBetweenButtons() {
        onKeyDown.connect(event -> {
            Button next = arrowTarget(event.getKeyCode());
            if (next == null) return;
            next.document().focus().requestFocus(next);
            event.stopPropagation();
        });
    }

    /**
     * The keyboard's ring is one element, which the sheet slides from button to button along a row. Placed by what
     * this measures; how it looks and how long it takes are the sheet's.
     */
    private void installSlidingRing() {
        focusRing.addClass(FOCUS_RING_CLASS);
        focusRing.setHitTest(false);
        appendStructural(focusRing);
        onFocus.connect(event -> placeRing());
        // Put back by the focus event where the focus stays on a button, before a frame has seen it gone
        onBlur.connect(event -> focusRing.setState(RING_SHOWN, false));
    }

    /**
     * Puts the ring under the focused button, seen or not: where a click or an opening dialog left the focus without
     * a ring, the first key then slides from there.
     */
    private void placeRing() {
        UIDocument document = document();
        if (document == null) return;
        ringed = document.focus().focused() instanceof Button button && button != closeButton ? button : null;
        boolean shown = ringed != null && ringed.isFocusVisible();
        Box at = ringed == null ? null : ringed.box(), own = focusRing.box(), dialog = box();
        if (at == null || own == null || dialog == null) {
            focusRing.setState(RING_SHOWN, false);
            // Focused as the dialog opens, ahead of its first layout
            if (ringed != null) {
                ringed = null;
                document.scheduler().nextFrame(this, this::placeRing);
            }
            return;
        }
        ringed.setState(RING_CARRIED, true);
        focusRing.setState(RING_SHOWN, shown);
        Vector2f to = Box.originIn(at, dialog);
        // Where the button is laid out, not where a transform of its own has it this moment
        Vector2f moved = at.movedByTransform(new Vector2f());
        float x = to.x - moved.x / at.zoom() - own.x(), y = to.y - moved.y / at.zoom() - own.y();
        float width = at.width(), height = at.height();
        StyleGroup.inlinePipeline(focusRing.getStyle().getGeneralGroup(), g -> g.transform(Transform.translate(x, y)));
        StyleGroup.inlinePipeline(focusRing.getStyle().getLayoutGroup(), l -> l.width(width).height(height));
        // It slides only once parked, two frames on: a transition switched on with the move it should run does not
        if (!focusRing.hasState(RING_PARKED)) {
            document.scheduler().nextFrame(this, () -> document.scheduler().nextFrame(this,
                    () -> focusRing.setState(RING_PARKED, true)));
        }
    }

    /** The button an arrow moves focus to among the focused button's siblings, or null when it moves nothing. */
    @Nullable
    private Button arrowTarget(int code) {
        if (!open || (code != CgKeyCodes.KEY_LEFT && code != CgKeyCodes.KEY_RIGHT)) return null;
        UIDocument document = document();
        if (document == null) return null;
        if (!(document.focus().focused() instanceof Button focused) || focused == closeButton) return null;
        UINode row = focused.parent();
        if (row == null) return null;
        List<Button> answers = new ArrayList<>();
        for (UINode candidate : row.children()) {
            if (candidate instanceof Button button && document.focus().focusable(button)) answers.add(button);
        }
        int at = answers.indexOf(focused);
        if (at < 0 || answers.size() < 2) return null;
        int step = code == CgKeyCodes.KEY_RIGHT ? 1 : -1;
        return answers.get((at + step + answers.size()) % answers.size());
    }

    @Override
    public boolean claimsKey(int key, char typed, int modifiers) {
        return open && key == CgKeyCodes.KEY_ESCAPE || arrowTarget(key) != null || super.claimsKey(key, typed, modifiers);
    }

    /** A dialog owns its structure; put content in {@link #getContent()}. */

    public Dialog setTitle(String title) {
        String next = title == null ? "" : title;
        if (next.equals(titleLabel.getText())) return this;
        titleLabel.setText(next);
        // The title is contracted state, and the label is in this widget's own structure -- which the
        // observer never hears about, because a structural part is not something a peer was told of.
        notifyStateChanged();
        return this;
    }

    public String getTitle() {
        return titleLabel.getText();
    }

    /** The close affordance. Exposed so a caller can relabel or hide it. */
    public Button getCloseButton() {
        return closeButton;
    }

    /** The drag handle. Exposed so a theme or a caller can restyle or replace what it contains. */
    public UIElement getTitleBar() {
        return titleBar;
    }

    /** The title text. Exposed for the same reason {@link #getTitleBar()} is — and so a caller can turn
     * off the user-agent sheet's title ellipsis if a full title matters more than the close button. */
    public UIText getTitleLabel() {
        return titleLabel;
    }

    // ── Open / close ────────────────────────────────────────────────────────

    /**
     * Shows the dialog modeless — the spec's {@code show()}.
     *
     * <p>Focus follows the spec's order as far as this engine can express it: the first focusable
     * descendant (the "focus delegate"), else the dialog itself. There is no {@code autofocus}
     * attribute here, so that tier is skipped — a caller that wants a specific control focused should
     * request it after showing.</p>
     *
     * <p><b>It is hosted out of whatever raised it</b>, for the one reason that has nothing to do with
     * modality: a dialog is DRAGGED. Left in ordinary flow its containing block is the panel that opened
     * it, so it clamps to that rectangle and is clipped by it — a dialog raised from an editor could not
     * be moved out of the editor. Where it goes instead is {@link #promoteIfFree}'s business.</p>
     *
     * <p>Hosting is a paint and layout fact recorded on the node; the light tree is untouched, so the
     * dialog is still a descendant of whatever opened it as far as the cascade is concerned and a sheet
     * scoped to a shell still reaches inside it.</p>
     */
    public Dialog show() {
        if (open) return this;
        open = true;
        applyOpenState();
        promoteIfFree();
        startClampTicker();
        runFocusingSteps();
        return this;
    }

    /**
     * Hosts this dialog out of whatever raised it — <b>into the work area, not the top layer</b>.
     *
     * <p>Both escape the panel that opened it, which is the point; they differ in what the dialog then
     * sits under. The top layer paints after the entire main tree, so a dialog there floats over the
     * taskbar — somewhere no window can go, and the compositor's chrome is exactly the thing a dialog
     * should not cover. The work area is where windows live, so hosting there gives the same clipping,
     * the same clamp and the same paint order a {@code WindowFrame} has, for free.</p>
     *
     * <p>{@code workArea()} answers the document itself when nothing declared one, which is both the
     * right fallback and the reason this needs no knowledge of a desktop.</p>
     */
    private void promoteIfFree() {
        if (owned) return;
        UIDocument window = document();
        if (window != null) window.promote(this, window.workArea());
    }

    /**
     * Shows the dialog <b>modally</b> — the spec's {@code showModal()}. Three things happen that
     * {@link #show()} does not do.
     *
     * <ol>
     *   <li><b>It joins the top layer</b>, so it paints above everything and is clipped by nothing. Only
     *       the modal form promotes; a modeless dialog stays in normal flow and normal stacking, which is
     *       what lets several editor panels order themselves among ordinary content.</li>
     *   <li><b>Everything outside it becomes inert</b> — unhittable, unfocusable, and outside the tab
     *       sequence. That last part is focus trapping, and it falls out of inertness rather than being a
     *       separate mechanism. See {@link UIElement#isInert()}.</li>
     *   <li><b>Escape closes it</b>, via a close watcher: a cancelable {@link #onCancel} first, then
     *       {@link #close()}. A modeless dialog establishes no close watcher and so ignores Escape — on
     *       the web too.</li>
     * </ol>
     *
     * <p>Nesting is allowed and unwinds in order: a modal opened on top of a modal blocks it in turn, and
     * closing restores the one beneath.</p>
     *
     * @throws IllegalStateException if not attached to a window, or if already open <em>modelessly</em> —
     *         both mirror the spec, which throws {@code InvalidStateError} for each. Reopening an
     *         already-modal dialog is a no-op, also per spec.
     */
    public Dialog showModal() {
        if (open && modal) return this;
        if (open) throw new IllegalStateException(
                "Dialog is already open modelessly; close() it before showModal()");
        UIDocument window = document();
        if (window == null) throw new IllegalStateException(
                "Dialog must be attached to a window before showModal()");

        open = true;
        modal = true;
        applyOpenState();
        startClampTicker();

        // INSIDE ITS OWN WINDOW, if it has one. A modal that promoted to the global top layer would
        // paint above every window rather than above its own -- the top layer paints after the whole
        // main tree, so raising a different window would leave this dialog floating over the wrong one.
        // Win32's owner/owned rule is the answer: an owned window stays above its owner AND TRAVELS
        // WITH IT, which parenting into the frame gets for nothing.
        //
        // The backdrop goes first either way, so it lands beneath the dialog -- both the top layer and
        // an ordinary child list stack by insertion order.
        // OWNED BY WHATEVER CONTAINS IT, resolved rather than looked up. The old engine asked
        // `WindowFrame.of(this)` and fell back to the global top layer; `overlayHost` asks the same
        // question without naming the answer -- it walks up to the nearest ancestor that accepts
        // children, which is the document while there is no desktop and is the WindowFrame the moment
        // 6.6 lands one. So this class needs no forward reference to a batch that depends on it, and
        // the owner/owned behaviour arrives with the frame rather than with an edit here.
        // PROMOTED ONLY IF NOTHING OWNS IT. The paragraph above is right that the owner/owned
        // behaviour belongs to the frame, and the two `promote` calls under it contradicted it: the top
        // layer is the DOCUMENT's, so an owned modal was hauled out of its window and laid out against
        // the whole screen. That is the standing rule stated backwards -- "a window's modal is OWNED by
        // it, never promoted to the global top layer", because the top layer paints after the entire
        // main tree, so a dialog promoted from one window floats above whichever window is raised next.
        //
        // An owned dialog needs none of it: it is already an out-of-flow child of its frame, which puts
        // it above that frame's content and nowhere else. What it gains by staying there is the frame as
        // its containing block -- so it centres and clamps against the window it belongs to rather than
        // against the screen, which is what "owned" is supposed to mean.
        if (!owned) {
            window.addOverlay(ensureBackdrop(), this);
            // Into the work area, not the top layer: the scrim and the dialog stay under a compositor's chrome,
            // so a modal never dims or covers the taskbar.
            window.promote(ensureBackdrop(), window.workArea());
            window.promote(this, window.workArea());
        } else if (backdrop == null) {
            // THE BACKDROP GOES BESIDE THE DIALOG, not inside it: the sheet sizes it to 100% of its
            // containing block, and inside the dialog that is the dialog.
            UIElement host = parentElement();
            if (host != null) host.append(ensureBackdrop());
        }
        window.focus().pushModal(this);
        // Modality and Escape are separate registrations because they are separate concerns: a popover has
        // a close watcher without being modal, and a MANUAL popover is neither. Escape asks the topmost
        // watcher, so a dropdown opened inside this modal correctly closes before the modal does.
        window.dismiss().pushCloseWatcher(this);

        runFocusingSteps();
        return this;
    }

    /**
     * Darkens what is behind this dialog while it is modal. Without it a modal blocks the page and leaves its
     * look alone.
     *
     * <pre>{@code
     * dialog.dimBackdrop().showModal();
     * }</pre>
     *
     * <p>A sheet can colour the backdrop itself through {@code dialog::backdrop}, with or without this call.</p>
     */
    public Dialog dimBackdrop() {
        dims = true;
        if (backdrop != null) backdrop.setState(DIMMED_STATE, true);
        return this;
    }

    /**
     * The spec's <b>dialog focusing steps</b>: the focus delegate (first focusable descendant), else the
     * dialog itself. There is no {@code autofocus} attribute here, so that tier is skipped — a caller who
     * wants a specific control focused should request it after showing.
     *
     * <p>Reads {@code firstFocusableIn}, not {@code firstTabbableIn}: a focus delegate is the first thing
     * that <em>can</em> hold focus, which is a different question from where Tab lands.</p>
     */
    private void runFocusingSteps() {
        UIDocument window = document();
        if (window == null) return;
        focusBeforeOpen = window.focus().focused();
        UIElement delegate = window.focus().firstFocusableIn(content);
        window.focus().requestFocus(delegate != null ? delegate : this);
    }

    /**
     * The close-watcher hook. Fires a cancelable {@link #onCancel}; closes unless it was prevented.
     *
     * <p>Overrides {@link UIElement#requestClose()}, which {@code UIInputHandler} asks of the active modal
     * on Escape. Guarded on {@link #isModal()} too, so a stray call on a modeless dialog cannot give it
     * Escape behaviour the web would not.</p>
     */
    @Override
    public boolean requestClose() {
        // OPEN is the whole condition. This used to require `modal` as well, on the reasoning that only a
        // modal establishes a close watcher -- true, but it conflates "who calls this" with "what it
        // means". UIElement.requestClose is the general "ask this element to close" hook, and a modeless
        // dialog that answers false to it cannot be closed by anything that politely asks, including its
        // own Escape handler. Modals are unaffected: their close watcher is still the only thing that
        // reaches them, because Escape is consumed before dispatch ever runs.
        if (!open) return false;

        UIDocument window = document();
        if (window != null) {
            CloseEvent.Cancel cancel = new CloseEvent.Cancel(this);
            window.input().send(this, cancel);
            if (cancel.isDefaultPrevented()) return true; // handled: consumed, but stays open
        }
        close();
        return true;
    }

    /** The scrim, which {@code dialog::backdrop} chooses. Promoted alongside the dialog so it covers the viewport rather than the dialog's own box,
     * and inert plus non-hit-testable because it is decoration, not a control. */
    private UIElement ensureBackdrop() {
        if (backdrop == null) {
            backdrop = new UIElement();
            backdrop.addClass(BACKDROP_CLASS);
            backdrop.setState(DIMMED_STATE, dims);
            backdrop.setHitTest(false);
            backdrop.setInert(true);
            setBackdrop(backdrop);
            appendStructural(backdrop);
        }
        applyBackdropVisibility();
        return backdrop;
    }

    /**
     * Shows the backdrop only while modal.
     *
     * <p>It is built lazily and then <b>kept</b>, so after one {@code showModal()} it is a permanent
     * internal child. Demotion drops the {@code position: absolute} the top layer forced, which turned it
     * back into an ordinary in-flow child sized {@code 100%} of the <em>dialog</em> — a dark panel painted
     * over the dialog's own content and spilling below it. That is what a modeless {@code show()} looked
     * like after any modal had ever been opened: a backdrop it should never have had.</p>
     *
     * <p>Driven by {@code display} rather than by removing the child, so the Taffy tree is not churned on
     * every open — the same reason {@code Tab} hides panes instead of detaching them.</p>
     */
    private void applyBackdropVisibility() {
        if (backdrop == null) return;
        StyleGroup.inlinePipeline(backdrop.getStyle().getLayoutGroup(),
                l -> l.display(modal ? TaffyDisplay.FLEX : TaffyDisplay.NONE));
    }

    /**
     * <b>Coming back into the tree restores what leaving it took away.</b>
     *
     * <p>A detach is not a close. {@link UINode} forgets a departing node from all five services and
     * demotes it, and says why: promotion is the document's record, so a node that left while promoted
     * would be re-hosted the moment it returned — right for a hide, wrong for a close, and it cannot
     * tell which is happening. So the node that CAN tell says so on the way back.</p>
     *
     * <p>This is reached by minimising a window with a dialog open: the frame detaches, the dialog goes
     * with it, and without this it came back in ordinary flow — confined to the panel it was raised from
     * and no longer draggable off it — with its clamp hook dropped by {@code Animation.forget} as well,
     * so nothing re-placed it either.</p>
     */
    @Override
    protected void connected() {
        super.connected();
        if (!open) return;
        promoteIfFree();
        // THE HOOK WENT WITH THE DETACH, so the flag guarding against a second one has to go too, or
        // the guard prevents the only restart that matters.
        clampTickerRunning = false;
        startClampTicker();
    }

    /** Closes the dialog and hands focus back to whatever held it beforehand. */
    public Dialog close() {
        if (!open) return this;
        open = false;
        applyOpenState();

        // IT STAYS PROMOTED, and that is what lets it fade OUT. Demoting here put the dialog back in the
        // flow of whatever raised it on the very frame the close began -- so it jumped inside that
        // panel's rectangle and was clipped away, which looked exactly like a dialog that vanished
        // instead of fading. A closed dialog costs nothing where it is: `display: none` gives it no box,
        // so the sync skips it, and the detach path demotes for real (@see UINode). Nor does it stale the
        // stacking order, because show() re-promotes and that raises.

        if (modal) {
            modal = false;
            applyBackdropVisibility();
            UIDocument modalWindow = document();
            if (modalWindow != null) {
                modalWindow.focus().popModal(this);
                modalWindow.dismiss().popCloseWatcher(this);
                if (backdrop != null) modalWindow.demote(backdrop);
            }
            // AND THE OWNER'S SLOT LETS GO OF ITS BOX -- a full-size owned surface hit-tests, so one
            // left open with nothing showing swallows every click on the window's own content. The
            // dialog stays PARENTED there (it is `display: none` while closed and re-shown from where
            // it already is); only its claim on the slot ends.
            //
            // ANNOUNCED, NOT CALLED. The old engine released the slot from here, which a dialog on
            // this engine cannot do: `WindowFrame` is `desktop` and this is `widget.overlay`, one
            // layer below, so naming it is the upward reference LayeringTest refuses. `onClosed`
            // below is what a frame connects to in `attachOwned` -- the dependency points one way
            // and the release goes with it.
        }

        UIDocument window = document();
        if (window != null && focusBeforeOpen != null
                && focusBeforeOpen.document() == window) {
            window.focus().requestFocus(focusBeforeOpen);
        }
        focusBeforeOpen = null;

        onClosed.emit();
        if (removeWhenClosed) removeOnceItHasGone();
        return this;
    }

    /**
     * Draws this dialog as it looks open, where it stands in its parent's flow — a picture of one, for a Library
     * card or a style guide.
     *
     * <pre>{@code
     * Dialog dialog = new Dialog("Delete file?");
     * dialog.getContent().append(new UIText("This cannot be undone."));
     * card.append(dialog.presentInline());
     * }</pre>
     *
     * <p>Only the appearance: nothing is promoted, clamped, focused or made modal, it takes no pointer, and
     * {@link #isOpen()} stays false. Do not {@code show} a dialog presented this way.</p>
     */
    public Dialog presentInline() {
        StyleGroup.inlinePipeline(getStyle().getLayoutGroup(),
                l -> l.display(TaffyDisplay.FLEX).positionType(TaffyPosition.RELATIVE));
        setState(OPEN_STATE, true);
        return this;
    }

    /**
     * Closed dialogs are {@code display: none} — out of layout, unpainted and unhittable in one property,
     * exactly as a closed popover is on the web.
     *
     * <p>A fade-out is <b>not</b> arranged here. {@code display} is a transitionable property
     * ({@link com.crystalgui.style.property.layout.LayoutProperties#DISPLAY}, CSS's
     * {@code allow-discrete}), so a sheet that says {@code transition: display 120ms} keeps the box laid
     * out for that long and this write lands at the end of it — with no Java involved and nothing here
     * that could disagree with the sheet about the duration. A dialog whose sheet says nothing hides on
     * this frame, as it always did.</p>
     */
    private void applyOpenState() {
        boolean showing = open && presented;
        // A CLASS as well as the display write, because a stylesheet cannot see an IMPORTANT-origin
        // layout value. @see #OPEN_STATE
        if (showing) revealAfterLayout();
        else setState(OPEN_STATE, false);

        // UNHITTABLE THE MOMENT IT STOPS SHOWING, which `display: none` used to do on its own and no
        // longer does: the sheet's fade names `display` in its transition list, so the box stays laid
        // out for the length of the fade. Without this a just-closed dialog goes on swallowing every
        // click over its own rectangle for as long as the fade lasts -- invisibly, which is this
        // codebase's most-repeated failure and the one an owned modal's full-size content is worst at.
        setHitTest(showing);
        StyleGroup.inlinePipeline(getStyle().getLayoutGroup(),
                l -> l.display(showing ? TaffyDisplay.FLEX : TaffyDisplay.NONE));
    }

    /**
     * Adds {@link #OPEN_STATE} on the first frame this dialog has a box — <b>not on the frame it opens</b>.
     *
     * <p>That one frame's delay is the whole of why a dialog fades in rather than appearing. Opening
     * writes {@code display: flex} and the class together, so the opacity would go from 0 to 1 on the
     * very frame the box first exists — and a property whose old value belonged to an element that was
     * not laid out has nothing to interpolate from. It snapped, every time, however the sheet was
     * written. This is CSS's {@code @starting-style} problem and this is the same answer
     * {@code SettingsWindow.centre} and {@code InputDialog}'s prompt already reached for their own
     * placement: be laid out, invisibly, for exactly one frame.</p>
     *
     * <p>Post-layout, so it lands on a frame where the box is real; one-shot, and it re-checks that the
     * dialog is still showing, because a dialog opened and closed inside a frame must not reveal itself
     * on the way out.</p>
     */
    private void revealAfterLayout() {
        if (hasState(OPEN_STATE) || revealPending) return;
        UIDocument window = document();
        // NO WINDOW MEANS NO FRAMES, so there is nothing to wait for and waiting would hide it forever.
        if (window == null) {
            setState(OPEN_STATE, true);
            return;
        }
        revealPending = true;
        window.scheduler().afterLayout(this, (delta, self) -> {
            revealPending = false;
            if (open && presented) setState(OPEN_STATE, true);
            { self.disconnect(); return; }
        });
    }

    /**
     * Declares this dialog <b>single-use</b>: it leaves the tree once it has finished closing.
     *
     * <pre>{@code
     * Dialog dialog = new Dialog("Paste Attributes").removeWhenClosed();
     * }</pre>
     *
     * <p><b>Use this rather than {@code onClosed.connect(dialog::removeSelf)}</b>, which four callers
     * were doing and which quietly cancels the close animation: {@code onClosed} fires at the END of
     * {@link #close()}, so the dialog left the tree on the very frame the fade was meant to begin — no
     * box, nothing to fade, and the detach demotes it as well. It looked like the sheet had no fade-out
     * in it at all.</p>
     *
     * <p>A dialog that says nothing stays parented and is re-shown from where it is, which is the right
     * default for one a panel keeps.</p>
     */
    public Dialog removeWhenClosed() {
        removeWhenClosed = true;
        return this;
    }

    /** @see #removeWhenClosed() */
    private boolean removeWhenClosed;

    /**
     * Leaves the tree on the first frame this dialog genuinely has no box.
     *
     * <p>Which is what "finished closing" means: {@code display} is in the sheet's transition list, so
     * the box outlives the close by the length of the fade and asking the BOX is the only way to know
     * the fade has landed without this class knowing a duration the sheet owns.</p>
     */
    private void removeOnceItHasGone() {
        UIDocument window = document();
        // NO WINDOW MEANS NO FRAMES to wait for, and waiting would leave it parented for good.
        if (window == null) {
            removeSelf();
            return;
        }
        window.scheduler().afterLayout(this, (delta, self) -> {
            if (open) { self.disconnect(); return; }          // shown again while it was fading -- it stays
            if (box() != null) return;  // still laid out, so still on its way out
            removeSelf();
            { self.disconnect(); return; }
        });
    }

    /** @see #revealAfterLayout() */
    private boolean revealPending;

    /**
     * Whether this dialog is on screen <b>right now</b>, as distinct from {@link #isOpen()}.
     *
     * <p>A window that minimises takes its dialogs with it, and they have to leave WITH THE GESTURE: the
     * frame detaches when the flight lands, so a dialog left to that blinked out after the window had
     * already gone — read as the dialog not being part of the window at all.</p>
     */
    private boolean presented = true;

    /**
     * Takes this dialog off screen without closing it — declared by whatever owns its presence.
     *
     * <pre>{@code
     * frame.minimize();   // un-presents every open dialog inside it, then flies
     * frame.show(true);   // presents them again, where they were
     * }</pre>
     *
     * <p><b>Not {@link #close()}</b>, and the difference is everything a person would lose: closing runs
     * the close watchers, hands focus back and forgets the choice. This only stops it being drawn, so it
     * comes back with its checkboxes as they were left. The sheet's fade applies either way, because
     * both routes are the same two writes.</p>
     */
    public Dialog setPresented(boolean presented) {
        if (this.presented == presented) return this;
        this.presented = presented;
        applyOpenState();
        return this;
    }

    /** @see #setPresented(boolean) */
    public boolean isPresented() {
        return presented;
    }


    // ── Position ────────────────────────────────────────────────────────────

    /**
     * Places the dialog, clamped so a caption's worth of it always stays reachable.
     *
     * <p>A dialog obeys a window's rule here rather than one of its own.</p>
     *
     * @see WindowClamp
     */
    public Dialog moveTo(float left, float top) {
        placed = true;
        applyPosition(left, top);
        return this;
    }

    /**
     * Opens the dialog at a point and <b>fits</b> it: shifted back inside its containing block, and
     * flipped above the point when there is no room below.
     *
     * <pre>{@code
     * dialog.show();
     * dialog.placeAt(pointerX - 6f, pointerY - 6f);   // a picker under the swatch that was pressed
     * }</pre>
     *
     * <p><b>Not {@link #moveTo}</b>, and the difference is the whole reason this exists. {@link WindowClamp}
     * bounds the ORIGIN and says nothing about the far edge, because a window you DRAG may hang off the
     * bottom as far as you like — what has to stay reachable is its caption. Opening a popup is the other
     * case: a colour picker raised from a row near the bottom of the screen ran off it and could not be
     * dragged back into view, because the part that was missing was the part you would have grabbed.</p>
     *
     * <p>Deferred until measured, exactly as {@link #centreIfUnplaced} is: a dialog that has just been
     * shown has never been laid out, so neither its own size nor its container's is known yet, and
     * fitting against zeroes fits nothing.</p>
     *
     * @see AnchoredPlacement the one definition of putting a popup beside a thing
     */
    public Dialog placeAt(float left, float top) {
        AnchoredPlacement.Rect point = new AnchoredPlacement.Rect(left, top, 0f, 0f);
        return fitTo(container -> point, AnchoredPlacement.Side.BOTTOM, 0f);
    }

    /**
     * Opens the dialog beside {@code anchor}, flipped to the other side when there is no room and fitted
     * inside its containing block — a popover's placement, for a panel that must not light-dismiss.
     *
     * <pre>{@code
     * dialog.show();
     * dialog.placeBeside(row, AnchoredPlacement.Side.RIGHT, 8f);   // an inspector's editor, next to its row
     * }</pre>
     *
     * <p>Deferred until measured, like {@link #placeAt}. The anchor is read when the dialog is fitted, so
     * an anchor that has not been laid out yet either is still found.</p>
     */
    public Dialog placeBeside(UIElement anchor, AnchoredPlacement.Side side, float gap) {
        return fitTo(container -> AnchoredPlacement.anchorRectIn(anchor, container), side, gap);
    }

    /**
     * Centres the dialog over {@code under}, fitted inside its containing block: a second page over the dialog that
     * asked for it, wherever that one has been dragged.
     *
     * <pre>{@code
     * picker.show();
     * picker.placeOver(settings);
     * }</pre>
     *
     * <p>Deferred until measured, like {@link #placeAt}. It places once: moving {@code under} later moves nothing.</p>
     */
    public Dialog placeOver(UIElement under) {
        return fitTo(container -> AnchoredPlacement.anchorRectIn(under, container), null, 0f);
    }

    private Dialog fitTo(Function<Box, AnchoredPlacement.Rect> anchor, @Nullable AnchoredPlacement.Side side,
                         float gap) {
        placed = true;
        pendingAnchor = anchor;
        pendingSide = side;
        pendingGap = gap;
        fitIfPending();
        return this;
    }

    /** What {@link #placeAt} or {@link #placeBeside} asked for, in the containing block's space, until
     * there is a measured box to fit against. Null once fitted. */
    @Nullable
    private Function<Box, AnchoredPlacement.Rect> pendingAnchor;

    /** Null to centre over the anchor. */
    @Nullable
    private AnchoredPlacement.Side pendingSide;
    private float pendingGap;

    /** The pending placement, once both boxes can answer. @see #centreIfUnplaced for the same trap. */
    private void fitIfPending() {
        if (pendingAnchor == null) return;
        Box self = box();
        Box container = self == null ? null : self.host();
        if (container == null) return;
        if (self.width() <= 0f || self.height() <= 0f) return;
        if (container.width() <= 0f || container.height() <= 0f) return;
        AnchoredPlacement.Rect rect = pendingAnchor.apply(container);
        if (rect == null) return;
        pendingAnchor = null;
        Vector2f at = pendingSide == null
                ? new Vector2f(rect.x() + (rect.width() - self.width()) * 0.5f,
                        rect.y() + (rect.height() - self.height()) * 0.5f)
                : AnchoredPlacement.resolve(rect, self.width(), self.height(),
                        container.width(), container.height(), pendingSide, pendingGap);
        applyPosition(at.x(), at.y());
    }

    /**
     * Whether anything has said where this dialog goes.
     *
     * <p>Until something does it centres itself, which is what every toolkit does with a dialog nobody
     * placed and what this engine's own windows do ({@code Desktop.placeByCascade}). The alternative is
     * the {@code left}/{@code top} initial of zero, which puts it in the corner of its containing block
     * -- indistinguishable on screen from a dialog whose placement was never run at all, which is the
     * failure the compositor already records for an unplaced window.</p>
     */
    private boolean placed;

    /**
     * Centres an unplaced dialog, once there is something to measure.
     *
     * <p><b>Not at {@code show()}</b>: a dialog that has just been displayed has never been laid out,
     * so both its own size and its containing block's are unknown -- the "measures zero on the same
     * frame" trap. Centring against zeroes is centring at the origin, which is exactly the corner this
     * exists to avoid, and it would then be {@code placed} and never corrected.</p>
     */
    private void centreIfUnplaced() {
        if (placed) return;
        Box self = box();
        Box container = self == null ? null : self.host();
        if (container == null) return;
        // A ZERO-SIZED BOX IS NOT A MEASURED ONE. Both are legal answers from a laid-out tree, and
        // waiting costs a frame in which the dialog is at the corner; centring on them costs the
        // placement for good.
        if (self.width() <= 0f || self.height() <= 0f) return;
        if (container.width() <= 0f || container.height() <= 0f) return;
        placed = true;
        applyPosition((container.width() - self.width()) * 0.5f,
                (container.height() - self.height()) * 0.5f);
    }

    /**
     * <b>A leading-edge resize moves this dialog's OWN position, not a stylesheet inset.</b>
     *
     * <p>Dragging the left or top edge has to move the origin as it sizes, or the opposite edge travels
     * instead. {@code UIElement} writes {@code left}/{@code top} inline for that, which is right for
     * anything positioned by a sheet — and wrong here, because a dialog's position is state it owns:
     * {@code posLeft}/{@code posTop} are the source of truth and the clamp ticker writes them back
     * every frame. So the handle wrote an inset, the ticker put the old one back on the next tick, and
     * dragging the left edge grew the window to the RIGHT while its origin snapped home.</p>
     *
     * <p>Routing it through {@link #applyPosition} makes the two agree, and clamps the new origin the
     * same way a move does — a resize cannot push a caption off the screen either.</p>
     */
    @Override
    public void applyResizeOrigin(float left, float top) {
        // PLACED, because it now has a position somebody chose: without this an unplaced dialog would
        // re-centre itself on the next frame and undo the drag. @see #centreIfUnplaced
        placed = true;
        applyPosition(left, top);
    }

    /**
     * <b>No</b> — a dialog clamps its own position, so confining its size would contradict that.
     *
     * <p>{@link WindowClamp} bounds the ORIGIN and deliberately says nothing about the far edge: a
     * window may hang off the bottom of the work area as far as you like, because what must stay
     * reachable is the caption. Bounding the size against the same area asks for the opposite, and the
     * two rules meeting produced a window that could be DRAGGED past the edge and not GROWN there —
     * the bottom handle stopping dead at a height that had nothing to do with any height it had been
     * given, which reads as a broken handle rather than as a clamp.</p>
     *
     * @see UIElement#confinesResizeToContainingBlock
     */
    @Override
    public boolean confinesResizeToContainingBlock() {
        return false;
    }


    /**
     * Lets a press anywhere on it move it, not only one on its title bar: for a dialog that shows none. Its
     * buttons and other controls still take their own presses.
     *
     * <pre>{@code
     * dialog.dragFromAnywhere().showModal();
     * }</pre>
     */
    public Dialog dragFromAnywhere() {
        if (dragsAnywhere) return this;
        dragsAnywhere = true;
        set(Attribute.RETAINS_FOCUS, true);
        onMouseDown.connect(event -> {
            if (event.getButtonId() != CgMouseCodes.LEFT_BUTTON || onControl((UIElement) event.getTarget())) return;
            beginMove(event.getPosition().x(), event.getPosition().y());
        });
        return this;
    }

    // Whether the press landed on something of its own that takes presses
    private boolean onControl(UIElement pressed) {
        for (UIElement at = pressed; at != null && at != this; at = at.parentElement()) {
            if (at.focusPolicy() != FocusPolicy.NONE) return true;
        }
        return false;
    }

    private boolean holds(@Nullable UIElement focused) {
        UIElement at = focused;
        while (at != null && at != this) at = at.composedParent();
        return at == this;
    }

    private void beginMove(float pointerX, float pointerY) {
        UIDocument window = document();
        if (window == null) return;

        // Clicking a window activates it — every window manager works this way, and without it the
        // focus ring is unreachable by hand: `show()` and `close()` focus a dialog programmatically
        // (the spec's focusing steps, and its focus-restore on close), but FocusPolicy.FOCUSABLE
        // means click never does. The ring then appears "out of nowhere" when some *other* dialog
        // closes and hands focus back, and no amount of clicking reproduces it.
        //
        // Deliberately here rather than FocusPolicy.CLICK: focus-on-click tests the click's *target*,
        // which for a title-bar press is the title bar, not the dialog. Requesting it explicitly is
        // what makes "click anywhere on the chrome activates the window" actually true.
        // POINTER, not programmatic. `requestFocus` scrolls its target into view -- correct for
        // focus that lands off-screen, and wrong for a press, which by definition landed on something
        // already visible. Through the programmatic entry, grabbing a dialog's title bar scrolled the
        // whole page under it.
        if (!holds(window.focus().focused())) window.focus().requestPointerFocus(this);

        dragStartLeft = posLeft;
        dragStartTop = posTop;

        // Positional drag, zero threshold: a window must track the very first pixel, and there is no
        // competing click interpretation on a title bar to protect.
        Drag drag = Drag.start(titleBar.box() == null ? this : titleBar, pointerX, pointerY,
                (mx, my, sx, sy, dx, dy) -> applyPosition(dragStartLeft + dx, dragStartTop + dy));
        // A popup drawn as a picture has its glass drawn under it by whoever shows the picture, so a compositor
        // moving it ahead of the document would leave the glass behind
        Box own = box();
        if (own == null || !own.hasBackdrop() || !own.insideKeptSurface()) drag.follows(this);
    }

    /**
     * Writes the position, clamped so a caption's worth stays inside the containing block.
     *
     * <p>Clamping is ours — no spec covers it, because the web has no movable window. It matches what
     * OS window managers do, and the alternative (proportional re-anchoring) can drift a window
     * somewhere the user never put it.</p>
     *
     * <p><b>Not fully inside.</b> {@link WindowClamp} says how far off the edge is allowed and why, and
     * it is shared with {@code WindowFrame} rather than restated: a dialog and a window are dragged by
     * the same gesture and a user who has learnt one edge behaviour has learnt both.</p>
     *
     * <p>{@code INLINE} origin, matching CSS {@code resize}'s mandated behaviour for the size it
     * writes. Keeping the two consistent means one rule covers both: user-driven geometry is inline,
     * so an author's {@code !important} still wins.</p>
     */
    private void applyPosition(float left, float top) {
        // THE CONTAINING BLOCK IS THE BOX'S HOST, and asking the box is what makes that true for every
        // case at once: a free dialog is hosted where `promoteIfFree` put it -- a desktop's overlay
        // band, or the top layer when nothing declared one -- and an owned one is an out-of-flow child
        // of its frame, hosted by it. They diverge exactly here, which is the standing rule that a
        // promoted node's containing block is not its node parent, and none of the three is named.
        //
        // Asking the document where the work area is instead would be a SECOND mechanism that has to
        // agree with the first, and it would be the wrong answer for an owned dialog.
        //
        // This used to read `document()` with a note that at 6.6 it would become the WindowFrame; 6.6
        // landed and the note stayed, so every owned modal was clamped, and centred, against the whole
        // screen rather than against the window it belongs to.
        Box self = box();
        Box containerBox = self == null ? null : self.host();
        Box bar = titleBar.box();
        // With no title bar to keep reachable, the whole height: it stays inside, top and bottom
        float caption = bar != null ? bar.height() : dragsAnywhere && self != null ? self.height() : 0f;
        float clampedLeft = left;
        float clampedTop = top;
        // UNCLAMPED until everything has been laid out, rather than clamped to zero: a dialog positioned
        // before its first layout would otherwise be pinned to the corner and stay there, which is
        // the shape the standing row warns about -- "zero-sized" and "never laid out" are different
        // facts and only one of them is a constraint.
        if (containerBox != null && self != null && self.width() > 0f && caption > 0f
                && containerBox.width() > 0f && containerBox.height() > 0f) {
            // A CAPTION'S WORTH STAYS, which is a window's rule and not a dialog's own -- so it is
            // WindowClamp's, stated once for both. Fully inside was the obvious rule and the wrong one:
            // a dialog wider than the panel it covers could not be pushed aside to read what is under
            // its right-hand half, because the only way to do that is to let its left overhang.
            clampedLeft = WindowClamp.left(left, self.width(), containerBox.width(), caption);
            // NEVER the moving exception. That headroom exists so a dragged caption can reach the top
            // edge and trigger a snap zone; a dialog has none to reach, so letting its title bar leave
            // the top would only make it undraggable.
            clampedTop = WindowClamp.top(top, containerBox.height(), caption, false);
        }
        final float writtenLeft = clampedLeft;
        final float writtenTop = clampedTop;

        // The position lives HERE, in fields — never read back out of the resolved layout box.
        //
        // Deriving it from geometry instead was a real bug: the clamp ticker runs during
        // advanceFrame, which is BEFORE calculateLayout, so on the first frame after reopening a
        // dialog the box was still the zero-sized `display: none` one. Reading it gave 0, and the
        // ticker wrote that straight back — every reopened dialog snapped to the corner, and with
        // two of them stacked exactly on top of each other only the upper one appeared to drag.
        posLeft = writtenLeft;
        posTop = writtenTop;

        StyleGroup.inlinePipeline(getStyle().getLayoutGroup(),
                l -> l.left(writtenLeft).top(writtenTop));
    }

    /**
     * Keeps the dialog inside its containing block for as long as it is open.
     *
     * <p>A standing per-frame hook, which is what the {@code ClampTicker} inner class was — the
     * engine has no ticker INTERFACE any more, so a one-method class implementing one is just a
     * lambda. It still returns {@code false} to drop itself when the dialog closes, and it is owned
     * by this node, so a dialog that leaves the tree stops costing anything without saying so.</p>
     *
     * <p>Cost is a comparison and a no-op style write per open dialog per frame:
     * {@code replaceOrPutCandidate} discards an unchanged value, so a stationary dialog stops
     * re-triggering layout after the first frame.</p>
     */
    private void startClampTicker() {
        if (clampTickerRunning) return;
        UIDocument window = document();
        if (window == null) return;
        clampTickerRunning = true;
        // AFTER LAYOUT, because every question this hook asks is about a MEASURED box: the clamp needs
        // the containing block's size and this dialog's own, and the centring needs both to exist at
        // all. Run BEFORE layout it reads the previous frame's answer -- which on the frame a dialog is
        // first shown is no answer at all, since a box that was `display: none` is not a box. That is
        // the whole of why an owned modal appeared in its window's corner for one frame before
        // centring; `UIDocument.settleAfterLayout` is what carries what this writes into the same
        // frame's picture rather than the next one's.
        window.scheduler().afterLayout(this, (delta, self) -> {
            if (!open) {
                clampTickerRunning = false;
                { self.disconnect(); return; }
            }
            fitIfPending();
            centreIfUnplaced();
            applyPosition(posLeft, posTop);
        });
    }

    /**
     * Whether a host has taken responsibility for placing this dialog — set by {@code attachOwned}.
     *
     * <p>The one thing a dialog cannot work out for itself. Being parented somewhere is not the same
     * as being OWNED there: every overlay is parented somewhere. What the flag records is that whoever
     * did it intends to host the dialog, which is exactly what promotion would undo.</p>
     */
    private boolean owned;

    /** Declared by whatever hosts this dialog, so {@code showModal} leaves it where it was put. */
    public Dialog setOwned(boolean owned) {
        this.owned = owned;
        return this;
    }

    private boolean clampTickerRunning;


    /**
     * What a peer is told about: <b>the content</b>, never the title bar and the content box.
     *
     * <p>Those two are scaffolding this widget builds in its own constructor, and they are light
     * children because a sheet reaches through them ({@code dialog .dialog-title-bar .dialog-close} - a part
     * under a part, which {@code ::part()} cannot spell), so this widget may not have a shadow tree to
     * make them undescribed for free.</p>
     *
     * <p>Without the pair, a dialog could not be described and rebuilt at all: the far side builds its
     * own title bar and content box in the constructor and is then told to adopt two more, which a
     * dialog refuses - so decoding threw {@code takes no public children}, and every widget holding a
     * dialog went with it. {@link Tab} and {@link com.crystalgui.widget.layout.TabView} have had this
     * pair since M2; these two were missed because nothing served one until the coverage walk did.</p>
     */
    @Override
    public List<UIElement> describedChildren() {
        return content.children();
    }

    /** A described child is a dialog's CONTENT, so it goes where content goes. */
    @Override
    public void adoptDescribedChild(UIElement child) {
        content.append(child);
    }

    /** A dialog owns its structure; content goes in {@link #getContent()}. */
    @Override
    public boolean acceptsPublicChildren() {
        return false;
    }
}
