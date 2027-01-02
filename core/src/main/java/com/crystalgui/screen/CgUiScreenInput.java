package com.crystalgui.screen;

import com.crystalgraphics.input.CgHostInput;
import com.crystalgraphics.platform.input.CgInput;
import com.crystalgraphics.platform.input.CgInputListener;
import com.crystalgraphics.input.CgInputRouter;
import com.crystalgraphics.input.CgPointerSource;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.HostPointer;
import com.crystalgui.viewport.CgUiViewport;

import javax.annotation.Nullable;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * The desktop's one input router, at CrystalGraphics' {@code SCREEN} input stage: on the desktop's own screen every
 * event goes to its viewport, hot keys first; over another mod's screen a press goes to a pinned window only where one
 * is, and the keyboard follows the last press. Raw surface pixels, top-down Y, the engine's key codes: nothing here is
 * a game type, which is why it is one implementation for every version.
 *
 * <ul>
 *   <li><b>The keyboard has no position.</b> Over another screen it is ours from a press inside a pinned window until a
 *       press outside one, or until that screen closes: the rule every OS overlay follows, stable under a still
 *       pointer, where following the hover would break typing in chat the moment the pointer drifted.</li>
 *   <li>A sequenced document is never read here: presses are routed from the frame's {@code HIT_REGIONS}.</li>
 * </ul>
 */
final class CgUiScreenInput implements CgInputListener, CgSystemInput.Mouse, CgSystemInput.Keyboard {

    /** Route presses from the frame's regions inline too. */
    private final List<Predicate<CgSystemInput.Keyboard.Event>> hotKeys = new CopyOnWriteArrayList<>();
    /** Who is offered a key the desktop left, before the game is. */
    private final List<Predicate<CgSystemInput.Keyboard.Event>> keysLeft = new CopyOnWriteArrayList<>();

    /** Whether a press has landed inside a pinned window more recently than outside one, over another screen. */
    private volatile boolean keyboardIsOurs;
    private boolean windowFocused;

    private final CgInputRouter router = CgInputRouter.host();
    private final ShellSurface shell = new ShellSurface(CgUiScreen::viewport, CgUiScreenInput::takesPointer,
            () -> CgUiScreen.mode().coversSurface(), false, this::keyboardMoved);

    CgUiScreenInput() {
        // The desktop in front of the world; its bare background behind it, where nothing else took the point
        router.layer(0, shell);
        router.layer(200, shell.backdrop());
        CgHostInput.listen();
        CgHostInput.ignorePointerWhile(CgUiScreen::hostPointerHeld);
    }

    /** The desktop was taken down: nothing of ours holds the keyboard. Hot keys and keys left stay with their owners. */
    void reset() {
        router.cancelAll();
        keyboardIsOurs = false;
    }

    // ── The SCREEN input stage ──────────────────────────────────────────────────────────────────

    @Override
    public boolean wants() {
        return CgUiScreen.mode().isInteractive();
    }

    @Override
    public boolean mouseMoved(CgSystemInput.Mouse.Event e) {
        return false;   // CgHostInput has fed the router
    }

    @Override
    public boolean mouseButton(CgSystemInput.Mouse.Event e) {
        return swallowed();
    }

    @Override
    public boolean scrolled(CgSystemInput.Mouse.Event e) {
        return swallowed();
    }

    /* What no surface took, over a screen of ours, is nobody else's either */
    private static boolean swallowed() {
        return CgUiScreen.hostPointerHeld() || CgUiScreen.mode().coversSurface();
    }

    @Override
    public boolean key(CgSystemInput.Keyboard.Event e) {
        return keyboard(e);
    }

    @Override
    public boolean character(CgSystemInput.Keyboard.Event e) {
        return keyboard(e);
    }

    @Override
    public boolean composition(String text, int caret) {
        CgUiScreen.Mode mode = CgUiScreen.mode();
        CgUiViewport viewport = CgUiScreen.viewport();
        return (mode == CgUiScreen.Mode.DESKTOP || mode == CgUiScreen.Mode.GAME_SCREEN) && viewport != null
                && viewport.consumeComposition(text, caret);
    }

    /** A pointer event as the host delivers one, in the surface's pixels: a scripted gesture's, past a held pointer. */
    boolean hostPointer(CgSystemInput.Mouse.Event e) {
        return route(e, e.button(), e.state(), e.wheelDelta());
    }

    /** A key as the host delivers one: a scripted gesture's. */
    boolean hostKey(CgSystemInput.Keyboard.Event e) {
        return keyboard(e);
    }

    private boolean route(CgSystemInput.Mouse.Event e, int button, boolean pressed, float wheel) {
        if (!takesPointer()) return false;
        long millis = button < 0 && wheel == 0f ? -1L : e.millis();
        boolean taken = router.pointer(CgPointerSource.MOUSE,
                HostPointer.of(e.x(), e.y(), e.dx(), e.dy(), button, pressed, wheel, millis));
        // A screen of ours has the pointer; over another's, what no window took is that screen's
        if (CgUiScreen.mode() != CgUiScreen.Mode.OVERLAY) return true;
        return taken && (button >= 0 || wheel != 0f);
    }

    /* Over a screen not ours, only while the mouse is free */
    private static boolean takesPointer() {
        return switch (CgUiScreen.mode()) {
            case DESKTOP -> true;
            case GAME_SCREEN -> CgUiScreen.screenUp() != null;
            case OVERLAY -> !CgInput.pointerGrabbed() && CgScreens.anyOpen();
            default -> false;
        };
    }

    /* A press gave the desktop the keyboard, or one elsewhere took it: over another screen, that is who has it */
    private void keyboardMoved(boolean here) {
        UIDocument document = CgUiScreen.document();
        if (document == null || CgUiScreen.mode() != CgUiScreen.Mode.OVERLAY) return;
        keyboardIsOurs = here;
        if (!here) document.execute(() -> pressedOutside(document));
    }

    private boolean keyboard(CgSystemInput.Keyboard.Event e) {
        return switch (CgUiScreen.mode()) {
            case DESKTOP -> consumeKeyboardEvent(e);
            case GAME_SCREEN -> gameScreenKey(e);
            case OVERLAY -> keyboardIsOurs && viewportKey(e);
            default -> false;
        };
    }

    // ── On a game screen ────────────────────────────────────────────────────────────────────────

    /**
     * A pointer event on a game screen: a pinned window under the point takes it first, as over another screen; every
     * other press, and every move, is the screen's. The screen has no place the game could take a press.
     */
    /**
     * A screen opening under the pointer hovers what is there and looks at it before the pointer moves, as vanilla's
     * screen reads the mouse on its first frame: Blink's fake mouse move, sent once where the pointer is.
     */
    void pointerWhereItIs() {
        if (CgUiScreen.hostPointerHeld() || CgInput.pointerGrabbed()) return;
        float[] at = new float[2];
        if (!CgInput.pointerPosition(at)) return;
        route(new CgSystemInput.Mouse.Event(Math.round(at[0]), Math.round(at[1]), 0, 0, -1, false, 0f,
                System.currentTimeMillis()), -1, false, 0f);
    }

    /**
     * A key on a game screen: a focused pinned window's, else the screen's own close keys (while no text field has
     * focus), else its document. What the document leaves comes back through {@code returnUnhandledKeys}, an Escape to
     * the host's screen, which closes it.
     */
    private boolean gameScreenKey(CgSystemInput.Keyboard.Event e) {
        ScreenUp screen = CgUiScreen.screenUp();
        if (screen == null) return false;
        if (e.pressed() && e.character() == 0 && screen.closesOn(e.key()) && CgUiScreen.textInputArea() == null) {
            screen.requestClose();
            return true;
        }
        return consumeKeyboardEvent(e);
    }


    // ── On the desktop's screen, and by hand ────────────────────────────────────────────────────

    /* Whether anything but the empty desktop is at this place: a window, the taskbar, a menu, a screen's frame */
    boolean covers(float x, float y) {
        CgUiViewport viewport = CgUiScreen.viewport();
        UIDocument document = CgUiScreen.document();
        if (viewport == null || document == null) return false;
        if (viewport.isSequenced()) {
            HitRegions frozen = regions(viewport);
            return frozen.pointerCaptured() || frozen.takes(x, y);
        }
        if (document.input().pointerCaptureTarget() != null) return true;
        Box box = document.boxes().hitTest(x, y, each -> document.focus().isInert(each.node()));
        if (box == null) return false;
        UIElement hit = box.node();
        Desktop desktop = Desktop.ifPresent(document);
        if (desktop == null) return true;
        // Bare desktop: the window layer, the desktop itself and whatever holds it
        for (UIElement walk = desktop.windowLayer(); walk != null; walk = walk.composedParent()) {
            if (walk == hit) return false;
        }
        return true;
    }

    @Override
    public boolean consumeMouseEvent(CgSystemInput.Mouse.Event event) {
        return router.pointer(CgPointerSource.MOUSE, event);
    }

    /** Once a frame: what moved under a still pointer, and a window that lost focus. */
    void frame() {
        boolean focused = CgInput.windowFocused();
        if (windowFocused && !focused) router.cancelAll();   // releases that may never come
        windowFocused = focused;
        router.frame();
    }

    @Override
    public boolean consumeKeyboardEvent(CgSystemInput.Keyboard.Event event) {
        if (CgUiScreen.viewport() == null) return false;
        if (offerHotKey(event)) return true;
        return viewportKey(event);
    }

    private boolean viewportKey(CgSystemInput.Keyboard.Event event) {
        CgUiViewport viewport = CgUiScreen.viewport();
        return viewport != null && viewport.consumeKeyboardEvent(event);
    }

    // ── Keys around the desktop ─────────────────────────────────────────────────────────────────

    Runnable onHotKey(Predicate<CgSystemInput.Keyboard.Event> listener) {
        hotKeys.add(listener);
        return () -> hotKeys.remove(listener);
    }

    Runnable onKeyLeft(Predicate<CgSystemInput.Keyboard.Event> listener) {
        keysLeft.add(listener);
        return () -> keysLeft.remove(listener);
    }

    /** A hot key, unless the frame on screen has a text field focused. */
    private boolean offerHotKey(CgSystemInput.Keyboard.Event key) {
        if (hotKeys.isEmpty() || CgUiScreen.textInputArea() != null) return false;
        for (Predicate<CgSystemInput.Keyboard.Event> listener : hotKeys) {
            if (listener.test(key)) return true;
        }
        return false;
    }

    boolean offerLeftKey(CgSystemInput.Keyboard.Event key) {
        for (Predicate<CgSystemInput.Keyboard.Event> listener : keysLeft) {
            if (listener.test(key)) return true;
        }
        return false;
    }

    /** Every key the document dispatched and left since the last frame, to the game, in order. Render thread. */
    void returnUnhandledKeys() {
        CgUiViewport viewport = CgUiScreen.viewport();
        if (viewport != null) returnUnhandledKeys(viewport);
    }

    /** As {@link #returnUnhandledKeys()}, for what one application's own document left. */
    void returnUnhandledKeys(CgUiViewport viewport) {
        for (CgSystemInput.Keyboard.Event key; (key = viewport.pollUnhandledKey()) != null; ) {
            if (!offerLeftKey(key)) CgScreens.giveBack(key);
        }
        for (float notches; !Float.isNaN(notches = viewport.pollUnhandledWheel()); ) CgScreens.giveBackWheel(notches);
    }

    // ── Over another screen ─────────────────────────────────────────────────────────────────────

    /** Another screen opened or closed: closing releases the keyboard, or the next one opens with a stale owner. */
    void foreignScreenChanged(boolean open) {
        if (!open) keyboardIsOurs = false;
    }

    /** Whether a pinned window owns the keyboard over another screen. */
    boolean ownsKeyboard() {
        return keyboardIsOurs;
    }

    private static HitRegions regions(CgUiViewport viewport) {
        HitRegions frozen = viewport.readout(DesktopContent.HIT_REGIONS);
        return frozen == null ? HitRegions.NONE : frozen;
    }

    /** What a press outside every pinned window does to the tree. On the document. */
    private static void pressedOutside(UIDocument document) {
        UIElement focused = document.focus().focused();
        if (focused != null) document.focus().blurIfFocused(focused);
        if (!document.dismiss().autoPopovers().isEmpty()) document.dismiss().lightDismiss(null);
    }

    /**
     * What a press at this point lands on over another screen, or null when it is the game's: a promoted node (a menu,
     * a dialog) or anything inside a window. On the document.
     *
     * <ul>
     *   <li>The box tree's own hit test, which tests the top layer first and answers null where a modal blocks, so a
     *       modal over a pinned window swallows clicks aimed past it.</li>
     *   <li>Inside a WINDOW, not under the window layer: the layer is full-size, so asking for it made every click ours.
     *       The taskbar, which this mode does not paint, is the game's.</li>
     *   <li>The COMPOSED parent: a window's content sits in its shadow tree's slot, where the light walk stops.</li>
     * </ul>
     */
    @Nullable
    static UIElement overlayHitTest(UIDocument document, float xPx, float yPx) {
        Box hitBox = document.boxes().hitTest(xPx, yPx, box -> document.focus().isInert(box.node()));
        if (hitBox == null) return null;
        UIElement hit = hitBox.node();
        for (UIElement walk = hit; walk != null; walk = walk.composedParent()) {
            if (document.isPromoted(walk)) return hit;
        }
        Desktop desktop = Desktop.ifPresent(document);
        UIElement layer = desktop == null ? null : desktop.windowLayer();
        for (UIElement walk = hit; walk != null; walk = walk.composedParent()) {
            if (walk instanceof WindowFrame) return hit;
            if (walk == layer) return null;
        }
        return null;
    }
}
