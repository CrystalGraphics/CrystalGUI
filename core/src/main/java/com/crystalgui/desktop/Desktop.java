package com.crystalgui.desktop;

import com.crystalgui.desktop.window.WindowDrop;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgraphics.gauntlet.CgGauntlet;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.desktop.window.LoadingView;
import com.crystalgui.render.Surface;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.application.ApplicationRegistry;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.desktop.app.ClientPortal;
import com.crystalgui.desktop.window.LastLook;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.core.window.WindowState;
import com.crystalgui.desktop.motion.WindowAnimator;
import com.crystalgui.desktop.switcher.WindowSwitcher;
import com.crystalgui.desktop.taskbar.Taskbar;
import com.crystalgui.desktop.launcher.LauncherFolders;
import com.crystalgui.desktop.launcher.LauncherPins;
import com.crystalgui.desktop.taskbar.TaskbarPins;
import com.crystalgui.desktop.window.WindowCommands;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.desktop.window.WindowKeyboardMove;
import com.crystalgui.desktop.manager.SessionRecord;
import com.crystalgui.desktop.manager.WindowManager;
import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.ViewTransition;
import com.crystalgui.core.notify.NotificationService;
import com.crystalgui.desktop.notification.NotificationBalloons;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.service.FrameScheduler;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.input.keymap.KeyChord;
import com.crystalgui.ui.input.keymap.Keymap;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyDisplay;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The compositor host: CrystalOS's desktop and the parent of every {@link WindowFrame}. One per
 * {@code UIDocument}, found with {@link #of(UIDocument)}; nobody constructs one. Opening a UI is
 * {@code desktop.addWindow(frame)}.
 *
 * <p>It is an internal child of the root, above the root's own content and below the top layer, written
 * from Java at IMPORTANT so a stylesheet cannot move it. Full size when it is the surface, zero-sized and
 * hit-transparent when laid over a game screen with no window, so it cannot swallow clicks. A window
 * <em>exists</em> or not; a desktop whose windows are all minimised keeps its taskbar.</p>
 *
 * <p>The window layer is internal while the frames on it are public children, so a frame can remove itself;
 * it is added in the constructor, before the document attaches this desktop, because
 * {@code markAsInternal()} recurses into existing children. The layer's box is the work area: the taskbar
 * is laid out below it, so maximise fills the layer and fullscreen re-flows it to full height.</p>
 *
 * <p>Stacking, activation, placement and snapping are the {@link WindowManager}'s.</p>
 */
public class Desktop extends UIElement implements DataProvider {

    /** The cascade identity `desktop/desktop.css` names. @see com.crystalgui.ui.dom.Name */
    public static final Name NAME = DesktopKinds.DESKTOP;

    /** The layer frames live on, and the work area they are bounded by. */
    public static final String WINDOW_LAYER_CLASS = "desktop-windows";

    private final WindowLayer windows = new WindowLayer();
    private static final String PREVIEW_STAGE_CLASS = "desktop-preview-stage";
    /** Over the work area and as big as it, so a window on it keeps the size it had. */
    private final UIElement previewStage = new UIElement();

    /** @see #overlayLayer() */
    private final UIElement overlayLayer = new UIElement();

    /** The geometry class for the dialog band — {@code .desktop-overlays}. */
    public static final String OVERLAY_LAYER_CLASS = "desktop-overlays";
    /** While an application's screen is up over the game, with the desktop's own screen closed. */
    public static final String SCREEN_OVER_GAME_STATE = "screen-over-game";

    /**
     * The one compositor on {@code document}, attached on first use. The compositor names the document, never
     * the reverse, so {@code ui.dom} stays free of widgets. There is no cached field: a desktop is on screen
     * exactly when it is a child of the document (a re-added internal child once marked every window internal).
     */
    public static Desktop of(UIDocument document) {
        Desktop existing = ifPresent(document);
        if (existing != null) return existing;
        Desktop desktop = new Desktop();
        document.append(desktop);
        synchronized (BY_DOCUMENT) {
            BY_DOCUMENT.put(document, desktop);
        }
        return desktop;
    }

    /**
     * Which compositor belongs to which document, kept so it survives a suspend: a suspended desktop is out of
     * the tree, and {@link #of} would build a second one. Weak keys.
     */
    // Threads: guarded by its own monitor.
    private static final java.util.Map<UIDocument, Desktop> BY_DOCUMENT = new java.util.WeakHashMap<>();

    /**
     * The compositor only if one is already on screen. Questions about windows (a command's {@code enabledWhen})
     * use this, since {@link #of} would grow a desktop on an application that never opened a window.
     */
    @Nullable
    public static Desktop ifPresent(@Nullable UIDocument document) {
        if (document == null) return null;
        for (UIElement child : document.children()) {
            if (child instanceof Desktop desktop) return desktop;
        }
        // ...and a SUSPENDED one, which is not a child of anything. Only a suspended desktop is
        // answered from the map: a desktop that was destroyed or replaced must not be resurrected by
        // it, and being attached is otherwise the honest test.
        Desktop remembered;
        synchronized (BY_DOCUMENT) {
            remembered = BY_DOCUMENT.get(document);
        }
        return remembered != null && remembered.isSuspended() ? remembered : null;
    }

    /**
     * Public because the tag registry needs a factory and a test needs to be able to make one, not
     * because an application should. Reach a document's compositor with {@link #of}.
     */
    public Desktop() {
        super(NAME);
        whileConnected(() -> document().focus().onDidChangeFocus.connect(this::focusMoved));
        StyleGroup.defaultPipeline(getStyle().getLayoutGroup(),
                l -> l.display(TaffyDisplay.FLEX).flexDirection(FlexDirection.COLUMN));
        // THE CLASS IS THE WHOLE OF THE LAYER'S GEOMETRY. Without it `.desktop-windows` matches
        // nothing, the work area sizes to content, and its children are all absolutely positioned --
        // so it measures 0x0 and every rule that reads the work area quietly stands down instead of
        // failing: no clamp, no cascade, windows written wherever they were asked to go.
        windows.addClass(WINDOW_LAYER_CLASS);
        append(windows);
        // Inside the work area so a free dialog clamps where a window does, above every window by z-index, and
        // below the taskbar. Hit-transparent: a full-size sheet over the work area swallows clicks.
        overlayLayer.addClass(OVERLAY_LAYER_CLASS);
        overlayLayer.set(Attribute.HIT_TRANSPARENT, true);
        StyleGroup.defaultPipeline(overlayLayer.getStyle().getGeneralGroup(),
                g -> g.zIndex(WindowManager.DIALOG_BAND));
        windows.hostOverlays(overlayLayer);
        // THE TOASTS ARE THE SHELL'S: one place above every window, whichever application said it (Windows'
        // notification centre). An application's own list is a view of the same service.
        overlayLayer.append(new NotificationBalloons());
        previewStage.addClass(PREVIEW_STAGE_CLASS);
        previewStage.setInert(true);
        previewStage.set(Attribute.HIT_TRANSPARENT, true);
        overlayLayer.append(previewStage);
        overlayLayer.append(windowDrop.element());
        // STATIC ROUTES ONLY: the service outlives a desktop's screen, so nothing it holds may name the desktop.
        NotificationService.install(runtime.notifications(), Desktop::notificationsOfRunningDocument,
                Desktop::focusedApplicationOfRunningDocument);
        // AFTER the layer, so the strip is laid out below it. That order IS the work area: the taskbar is
        // laid out rather than overlaid, so what is left for windows needs no bar-shaped subtraction
        // anywhere -- maximise (W6) fills the layer, drags clamp at it, and W13's fullscreen hiding the
        // bar simply re-flows the layer to full height.
        taskbar = new Taskbar();
        append(taskbar);

        // PARKED HERE so it has a tree to be promoted OUT of -- the same idiom DragGhost and the taskbar's
        // hover preview both need, and for the same reason: an element must be somewhere before the top
        // layer can take it. It is display:none until a gesture opens it, so it costs a layout skip.
        switcher = new WindowSwitcher(this);
        append(switcher);

        // THE WIDGET THAT OWNS THE COMMANDS REGISTERS THEM, as DockArea does for DockCommands. Registering
        // from anywhere else is how a command ends up existing only once something unrelated has been
        // constructed -- registered but unreachable, or bound but pointing at nothing.
        DesktopCommands.register();
        WindowCommands.register();

        // DRIVEN BY THE REGISTRY, not by the layer. The layer never sees a window destroyed while it was
        // already hidden, and it sees a hide as a removal -- so hanging presence off it both missed the
        // moment the surface should be given back and gave it back while windows were still retained.
        windowManager.registry().onDidChange.connect(this::syncPresence);
        syncPresence();

        // A PRESS ON BARE DESKTOP DEACTIVATES. Target-only on both elements, so a press inside a window
        // never reaches it -- and both are needed rather than one: the window layer covers the desktop
        // entirely, so bare background is nearly always the LAYER's hit, while the desktop itself is
        // what remains once the taskbar (W4) shortens the layer.
        onMouseDown.attachListener((element, event) -> windowManager.deactivate(), false, false);
        windows.onMouseDown.attachListener((element, event) -> windowManager.deactivate(), false, false);

        // THE USER WORKING IN A WINDOW ENDS ITS ATTENTION FLASH: a press or a key landing anywhere inside it.
        // Capture, so nothing in the content can swallow it first.
        windows.onMouseDown.attachListener((element, event) -> seen(event.getTarget()), true, false);
        windows.onKeyDown.attachListener((element, event) -> seen(event.getTarget()), true, false);

        // A right-click on bare desktop opens the desktop menu, the only affordance once every window is minimised.
        // Attached to the desktop, not the layer (which refuses non-frame children), and guarded on the target being
        // the surface itself: the bubble phase would otherwise open it for a click inside a window.
        ContextMenu.attach(this, Commands.process(),
                pressed -> pressed == this || pressed == windows
                        ? ContextMenu.of(MenuId.DESKTOP_CONTEXT) : null);
    }

    // Live (full size) while any window exists, or when the desktop is the surface; see syncPresence.
    // The geometry is the sheet's (desktop/desktop.css `desktop`, `desktop:state(live)`), never a stylesheet's to move
    // beyond that: a theme styles what the desktop paints, not where the compositor sits.
    // Live is the REGISTRY, not the window layer: the layer holds only visible windows, so minimising the
    // last one would collapse the desktop and its taskbar.
    /**
     * Whether the compositor is on the tree — true on a resume, false on a suspend.
     *
     * <p>A host with a window mounted needs to know, because a suspend detaches the whole subtree:
     * anything holding a frame has to stop driving it and pick it up again on the way back.</p>
     */
    public final Signal.Value<Boolean> onSuspendedChanged = new Signal.Value<>();

    private boolean suspended;
    @Nullable
    private UIDocument suspendedIn;

    /** On a desktop with something to show, which the sheet sizes full. */
    public static final String LIVE_STATE = "live";

    /** Whether this desktop is being painted as the whole surface rather than over someone's screen. */
    private boolean coversSurface;

    /**
     * Whether the desktop is painted as the whole surface, taskbar and all, rather than its window layer over another
     * screen: what its live state answers. Its host says so each frame. On the document.
     */
    public void setCoversSurface(boolean covers) {
        if (covers == coversSurface) return;
        coversSurface = covers;
        syncPresence();
    }

    private void syncPresence() {
        // A state, not a size: desktop/desktop.css sizes `desktop:state(live)` full and the base rule takes no space,
        // so forgetting it fails safe. Live when the desktop is the surface (its taskbar always shows) or
        // holds a window or an application's screen; one laid over a game screen with none stays zero-sized.
        setState(LIVE_STATE, coversSurface || isLive() || showsScreen());
        // AN APPLICATION'S SCREEN OVER THE GAME IS THE WHOLE WINDOW: the taskbar, not drawn there, takes no space.
        setState(SCREEN_OVER_GAME_STATE, !coversSurface && showsScreen());
    }

    /** The window manager: stacking, the active window, placement, snapping, the HUD. */
    public WindowManager windowManager() {
        return windowManager;
    }

    /** Whether any window <b>exists</b>, visible or hidden — i.e. whether the compositor is the surface. */
    public boolean isLive() {
        return !windowManager.registry().windows().isEmpty();
    }

    // ── The window manager ──────────────────────────────────────────────────

    /** The windows as a set: stacking, activation, placement, snapping. */
    private final WindowManager windowManager = new WindowManager(new WindowManager.Shell() {
        @Override
        public Box workArea() {
            return windows.box();
        }

        @Override
        public List<WindowFrame> visibleFrames() {
            return windows.frames();
        }

        @Override
        public UIDocument document() {
            return Desktop.this.document();
        }

        @Override
        public void setTaskbarVisible(boolean visible) {
            taskbar.setBarVisible(visible);
        }
    });

    /** The strip along the bottom. @see Taskbar */
    private final Taskbar taskbar;
    private final WindowSwitcher switcher;

    /**
     * Turns window animations on or off for the whole process (Windows' "Animate windows", macOS Reduce Motion).
     * Off means off, including the waiting: a close takes effect on the same call.
     */
    public static void setAnimationsEnabled(boolean enabled) {
        WindowAnimator.setEnabled(enabled);
    }

    /** @see #setAnimationsEnabled */
    public static boolean animationsEnabled() {
        return WindowAnimator.isEnabled();
    }

    /**
     * <p>{@code onWindowChanged(previous, current)} has no counterpart — the node tree reports connect
     * and disconnect separately — and the split is faithful, because the old hook did two unrelated
     * things and each belongs to one half.</p>
     */
    @Override
    protected void disconnected() {
        super.disconnected();
        // OFF SCREEN IS THE MOMENT TO WRITE. Suspending a compositor is what a host's screen closing
        // does, and it deliberately touches no window's state -- so what is recorded here is exactly what
        // was on the desktop.
        savePersistedState();
        UIDocument previous = lastDocument;
        lastDocument = null;
        if (previous != null) previous.removeDataProvider(this);
    }

    @Override
    protected void connected() {
        super.connected();
        UIDocument current = document();
        if (current == null) return;
        lastDocument = current;
        runtime.attach(current);
        // WHAT THE TASKBAR LEAVES, told to the document so a layer that may not name a compositor can
        // still be clamped by one -- a Dialog is the case. It stays true for a suspend without being
        // withdrawn: the layer goes out of the tree with us, and workArea() falls back on its own.
        current.setWorkArea(overlayLayer);
        // ARMED ON THE WAY IN: a desktop attached after persistTo -- which is every host, since
        // persistTo is called on a fresh one -- would otherwise have no window to register its
        // one-shot restore pass with.
        armRestorePass();
        // THE WINDOW-LEVEL ANSWER TO "which window is this about", and the LAST resort by construction:
        // DataContext walks the element chain first and only asks the window's providers when nothing
        // answered. So a command invoked from inside a frame gets that frame, one invoked from a taskbar
        // entry gets the entry's frame, and one invoked from the palette with nothing focused gets the
        // active window -- which is the only sensible answer there and the reason this exists.
        current.addDataProvider(this);
    }

    /** The document last connected to: {@code disconnected()} runs when there is no longer one to ask. */
    @Nullable
    private UIDocument lastDocument;

    /** @see #connected — the window-level fallback for {@link WindowFrame#WINDOW_FRAME}. */
    @Override
    @Nullable
    public Object getData(DataKey<?> key) {
        return key == WindowFrame.WINDOW_FRAME ? windowManager.activeWindow() : null;
    }

    private void seen(@Nullable Object target) {
        for (UIElement walk = target instanceof UIElement ? (UIElement) target : null; walk != null;
             walk = walk.parentElement()) {
            if (walk instanceof WindowFrame) {
                ((WindowFrame) walk).clearAttention();
                return;
            }
        }
    }

    private void focusMoved(@Nullable UIElement focused) {
        for (UIElement walk = focused; walk != null; walk = walk.parentElement()) {
            if (walk instanceof WindowFrame && ((WindowFrame) walk).desktop() == this) {
                // Only a window on screen: focus inside a hidden one is stale input state, and activating it would
                // un-hide a window the user just put away. Taskbar and switcher activate directly.
                if (((WindowFrame) walk).state() != WindowState.VISIBLE) return;
                // MINIMISING IS NOT WORKING IN A WINDOW. Click-focus lands on the minimise BUTTON, so
                // this route brought a background window forward on the way to putting it away -- and it
                // is the route that does it, not the frame's own press listener: focus moves before any
                // listener runs, so a guard there is both too late and unable to see which control was
                // pressed (a listener on a shadow host is retargeted to the host).
                // @see WindowFrame#isMinimizeControl
                if (((WindowFrame) walk).isMinimizeControl(focused)) return;
                // FOLLOWING FOCUS, NEVER OVERRULING IT. Focus has just moved, so something has already
                // decided where it goes; activation here brings the window forward and must not then
                // consult the window's focus memory on top of that decision. It did, and the "frame
                // itself does not count as focused-inside" exception in restoreFocus turned every press on
                // bare content -- which click-focus lands on the frame -- into a restore: a field you had
                // just clicked away from took focus straight back. The one route that legitimately
                // restores is a press on CHROME, and the frame's own press listener does that itself.
                windowManager.activate((WindowFrame) walk, false, false);
                return;
            }
        }
        // NOT a deactivate. Focus leaving every window is the ordinary middle of a click -- emitMouseDown
        // blurs, announces null, and only then focuses what was pressed -- so treating it as "the desktop
        // was clicked" would drop the active window on every press and take it back a moment later. The
        // press on bare desktop is what deactivates, and it says so itself.
    }

    /** A desktop owns its chrome; windows go through {@link #addWindow}. */

    /**
     * Puts a window on the desktop, raised and activated, and cascades it into place unless it has one.
     * Placement waits for the first layout, when the caption and the work area are measured.
     */
    public <T extends WindowFrame> T addWindow(T frame) {
        return addWindow(frame, true);
    }

    /**
     * Puts a window on the desktop, optionally without taking focus (the no-steal rule): a window opened by a
     * server or a background job must not take the keyboard mid-keystroke. It is registered, attached and
     * animated like any other; only the raise and the activation are skipped, and it asks for attention
     * instead (Windows' foreground lock and {@code FlashWindowEx}). It joins the back of the MRU, so it is not the
     * switcher's first offer.
     */
    public <T extends WindowFrame> T addWindow(T frame, boolean activate) {
        if (frame.state() == WindowState.DESTROYED) {
            throw new IllegalStateException("a destroyed window cannot be reopened: " + frame.getTitle());
        }
        frame.setOwner(this);
        try {
            return attach(frame, activate);
        } catch (RuntimeException failed) {
            // Registered but never attached would be a taskbar entry for a window that is not there.
            windowManager.registry().withdrawn(frame);
            frame.setOwner(null);
            try {
                if (frame.parent() != null) frame.parent().remove(frame);
            } catch (RuntimeException ignored) {
                // The tree refused the same way the attach did.
            }
            throw failed;
        }
    }

    /** How an application's next main window opens when it isn't to come forward. @see #openNextQuietly */
    private record QuietOpen(@Nullable WindowFrame before, boolean active, boolean hidden, int stackOrder) {
    }

    private final Map<String, QuietOpen> quietOpens = new HashMap<>();

    /**
     * The next main window of the application {@code applicationId} opens without coming forward. Where it replaces
     * {@code before}, it takes that window's size, its place, its depth in the stack and its taskbar button, and the focus
     * only if that one has it; with none before it, it opens behind the others and asks for attention.
     *
     * <pre>{@code
     * desktop.openNextQuietly(kind.id(), old);
     * applications.open(kind, workspace, Presentation.WINDOW);      // old closed, the new one where it was
     * desktop.openNextAsUsual(kind.id());                           // in case none opened
     * }</pre>
     *
     * <p>Call it while {@code before} is still open.</p>
     */
    public void openNextQuietly(String applicationId, @Nullable WindowFrame before) {
        boolean open = before != null && before.desktop() == this;
        quietOpens.put(applicationId, !open ? new QuietOpen(null, false, false, 0)
                : new QuietOpen(before, windowManager.activeWindow() == before,
                        before.state() == WindowState.HIDDEN || before.isMinimizing(), before.stackOrder()));
    }

    /** @see #openNextQuietly */
    public void openNextAsUsual(String applicationId) {
        quietOpens.remove(applicationId);
    }

    /** {@code frame}, attached, where the window it replaces was. */
    private void takePlace(WindowFrame frame, QuietOpen quiet) {
        WindowFrame before = quiet.before();
        if (frame.key() != null) pendingPlacements.remove(frame.key());
        takeGeometry(frame, before);
        Taskbar bar = taskbar();
        if (bar != null) bar.takePlace(frame, before);
        if (quiet.hidden()) frame.hide();
        else if (quiet.active()) windowManager.activate(frame, true);
        else frame.setStackOrder(quiet.stackOrder());
    }

    private <T extends WindowFrame> T attach(T frame, boolean activate) {
        windowManager.registry().opened(frame);
        windows.append(frame);
        QuietOpen quiet = frame.isApplicationMain() && frame.application() != null
                ? quietOpens.remove(frame.application().id()) : null;
        if (quiet != null && quiet.before() != null) {
            takePlace(frame, quiet);
            return frame;
        }
        if (quiet != null) activate = false;
        // BEFORE the animation and the activation below: a window restored from a record should open AT
        // the size and place it is meant to be, not fly in at a default and jump. @see #persistTo
        // AN APPLICATION'S STARTING WINDOW GIVES WAY to its main window: the same place, already open, no second flight
        WindowFrame starter = loadingFor(frame);
        if (starter != null) {
            // ITS STARTER'S, NOT THE RECORD'S: the starter opened at the record, and a resize or maximise made while it
            // loaded is the newer word. The record is spent, or it would apply to the next window under this key.
            SessionRecord.Placement spent = frame.key() == null ? null : pendingPlacements.remove(frame.key());
            // Unsized where it was replaced before the desktop was ever laid out
            if (starter.isSized() || starter.isMaximized()) takeGeometry(frame, starter);
            else windowManager.sizeByDefault(frame);
            // Left minimised, it comes back minimised
            if (spent != null && spent.hidden()) {
                replaceLoading(starter, frame);
                frame.hide();
                return frame;
            }
        } else if (!applyPersistedGeometry(frame) && !frame.isSized() && frame.isApplicationMain()) {
            windowManager.sizeByDefault(frame);
        }
        // A FIRST OPEN DOES NOT GO THROUGH show(), so the entry animation has to be played here as well.
        // The two paths are genuinely different -- this one registers the window and hands it an owner,
        // show() puts a hidden one back -- and the animation is the only thing they share.
        // A minimised starter's application waits minimised: activated, it would open over the minimise
        if (starter != null && (starter.state() == WindowState.HIDDEN || starter.isMinimizing())) activate = false;
        if (starter == null) frame.playOpenAnimation();
        else replaceLoading(starter, frame);
        if (!activate) {
            // NO RAISE EITHER. A background window that jumped to the front of the stack would be a
            // focus steal missing only the focus -- it would cover the window being typed in. Its stack
            // order is left where a fresh frame starts, which puts it behind everything raised since.
            frame.requestAttention();
            return frame;
        }
        // PROGRAMMATIC, so focus rings: nobody pointed at this window, so a keyboard user needs to be
        // told where focus went. The ring lands on whatever inside it takes focus -- never on the frame,
        // which base/focus.css exempts along with every other pane-sized widget.
        windowManager.activate(frame, true);
        return frame;
    }

    /**
     * Runs {@code hook} every frame of the desktop's document, for as long as the desktop is on it, until its connection
     * is disconnected; {@link Connection#DISCONNECTED} when the desktop is on no document.
     *
     * <pre>{@code
     * Connection watch = desktop.everyFrame(delta -> poll());
     * watch.disconnect();                                   // stops it
     * }</pre>
     */
    public Connection everyFrame(FrameScheduler.Hook hook) {
        UIDocument shell = document();
        return shell != null ? shell.scheduler().every(windows, hook) : Connection.DISCONNECTED;
    }

    /** Puts a hidden window back on the layer. Driven by {@link WindowFrame#show}, which owns the state. */
    /** Holds a minimised window whose picture is wanted. @see WindowFrame#wantPicture */
    public void stage(WindowFrame frame) {
        if (frame.parent() == null) previewStage.append(frame);
    }

    public void reattach(WindowFrame frame) {
        if (frame.parent() == null) windows.append(frame);
        windowManager.raise(frame);
        windowManager.registry().changed();
    }

    /** The strip along the bottom — the registry, rendered. @see Taskbar */
    public Taskbar taskbar() {
        return taskbar;
    }

    /**
     * The modifier that turns a press anywhere inside a window into a move (Alt-drag). A setting rather than a
     * keymap binding: a {@code KeyStroke} is a key plus modifiers and cannot spell a modifier alone. One
     * place, changeable at runtime, as GNOME's {@code mouse-button-modifier}.
     */
    public int moveModifier() {
        return moveModifier;
    }

    /** @see #moveModifier() */
    public Desktop setMoveModifier(int mask) {
        this.moveModifier = mask;
        return this;
    }

    /** GNOME's own default, and the one every Linux WM ships. */
    private int moveModifier = CgModifiers.ALT;

    /** The preview of where a dragged window would snap. */
    public SnapPreview snapPreview() {
        return snapPreview;
    }

    private final SnapPreview snapPreview = new SnapPreview(windows, windowManager, windows::hostDecoration);

    /** Where a dragged window can be dropped to leave the desktop. */
    public WindowDrop windowDrop() {
        return windowDrop;
    }

    private final WindowDrop windowDrop = new WindowDrop();

    /** Keyboard Move/Size — W13c. @see WindowKeyboardMove */
    public WindowKeyboardMove keyboardMove() {
        return keyboardMove;
    }

    private final WindowKeyboardMove keyboardMove = new WindowKeyboardMove();

    /** The MRU switcher. @see WindowSwitcher */
    public WindowSwitcher switcher() {
        return switcher;
    }

    // ── Persistence — CrystalOS W12 ─────────────────────────────────────────────────────────────

    @Nullable
    private SessionRecord persistence;
    @Nullable
    private String persistenceId;

    /** Recorded placements not yet claimed by a window, by key. @see #persistTo */
    private final Map<String, SessionRecord.Placement> pendingPlacements = new HashMap<>();
    private List<String> pendingMru = List.of();
    private boolean restorePassArmed;

    /**
     * Remembers this desktop's arrangement and puts back the one it finds. A host says where and which desktop;
     * geometry is applied to windows as they open, matched by {@link WindowFrame#key()}, and nothing is
     * constructed from the record, so a window the host does not reopen does not come back.
     */
    public Desktop persistTo(CgConfigStorage storage, String id) {
        // AND IT BECOMES THIS DESKTOP'S STORE, which is what an application launched onto it is given.
        // A caller that named one place for the arrangement did not mean a second place for everything
        // else. @see #useStorage
        runtime.useConfig(storage);
        persistence = new SessionRecord(windowManager, storage);
        persistenceId = id;
        pendingPlacements.clear();
        // A gauntlet run starts from the bare desktop: windows a previous run left open would cover its captures
        if (!CgGauntlet.running()) {
            for (SessionRecord.Placement placement : persistence.read(id)) {
                pendingPlacements.put(placement.key(), placement);
            }
            pendingMru = persistence.readMruOrder(id);
            List<ApplicationRegistry.SessionApp> apps = new ArrayList<>();
            for (SessionRecord.App app : persistence.readApplications(id)) {
                apps.add(new ApplicationRegistry.SessionApp(app.id(), app.state()));
            }
            applications().expect(apps);
        }
        restoringPins = true;
        try {
            pins.restore(persistence.readPins(id));
            launcherPins.restore(persistence.readStart(id));
            launcherFolders.restore(persistence.readFolders(id), persistence.readMadeFolders(id),
                    persistence.readLauncherView(id));
        } finally {
            restoringPins = false;
        }
        // Windows already open when a host installs this are placed too -- a host that opens its editor
        // and then asks for persistence is doing nothing wrong.
        for (WindowFrame frame : windowManager.registry().windows()) applyPersistedGeometry(frame);
        armRestorePass();
        return this;
    }

    /**
     * Where this desktop's applications live: their kinds and instances, stores, services, notices and connection.
     *
     * <pre>{@code
     * desktop.runtime().useStorage(gameDir);             // where crystalgui/ goes, before anything launches
     * desktop.runtime().applications().launch(kind, workspace);
     * desktop.persistAs("client");                       // and start recording the arrangement
     * }</pre>
     */
    public ApplicationRuntime runtime() {
        return runtime;
    }

    /** How this desktop shows its runtime's applications: documents, boxes and the launch gestures that need a window. */
    public DesktopApplicationHost applicationHost() {
        return applicationHost;
    }

    /**
     * Starts recording the arrangement under {@code id}, in the store {@link ApplicationRuntime#useStorage} gave. Apart
     * from storage because the two want opposite moments: storage before anything launches, the arrangement after a
     * host has opened its windows.
     */
    public Desktop persistAs(String id) {
        CgConfigStorage config = runtime.config();
        if (config == null) {
            CrystalGuiCore.LOGGER.warn("[cgui] the desktop has nowhere to write, so the arrangement "
                    + "'{}' is not recorded. Call runtime().useStorage(installation) first.", id);
            return this;
        }
        return persistTo(config, id);
    }

    @Nullable
    private static NotificationService notificationsOfRunningDocument() {
        ApplicationRuntime running = ApplicationRuntime.current();
        return running == null ? null : running.notifications();
    }

    /** {@code {id, name}} of the application in front on the running document's desktop, or null when none is. */
    @Nullable
    private static String[] focusedApplicationOfRunningDocument() {
        UIDocument running = UIDocument.current();
        Desktop in = running == null ? null : ifPresent(running);
        WindowFrame front = in == null ? null : in.windowManager.activeWindow();
        ApplicationKind kind = front == null ? null : front.application();
        return kind == null ? null : new String[] {kind.id(), kind.displayName()};
    }

    /**
     * Writes the arrangement now.
     *
     * <p>Called automatically when the desktop leaves the tree, which is what suspending a compositor
     * does and therefore covers a host whose screen closes, and by {@code CgUiScreen.dispose}. A host that
     * tears down some other way calls this itself.</p>
     */
    public void savePersistedState() {
        if (persistence != null && persistenceId != null) {
            List<SessionRecord.App> apps = new ArrayList<>();
            for (ApplicationRegistry.SessionApp app : applications().sessionApps()) apps.add(new SessionRecord.App(app.id(), app.state()));
            persistence.save(persistenceId, pendingPlacements.values(), pins.ids(),
                    launcherPins.isArranged() ? launcherPins.items() : null, launcherFolders, apps);
        }
    }

    /** Writes the arrangement on the shell's thread, from any: what an application's {@code saveState} asks for. */
    public void saveSoon() {
        UIDocument shell = document();
        if (shell != null) shell.execute(this::savePersistedState);
    }

    /** @return whether a recorded placement was applied */
    private boolean applyPersistedGeometry(WindowFrame frame) {
        String key = frame.key();
        // A TOOL WINDOW IS PLACED BY WHATEVER OWNS IT, per project -- and this record is per host. It is
        // no longer written here, but a record from before that was, so this has to refuse to apply one
        // rather than merely stop producing them. @see SessionRecord#isPersistable
        if (frame.isToolWindow()) return false;
        if (key == null || pendingPlacements.isEmpty()) return false;
        SessionRecord.Placement placement = pendingPlacements.remove(key);
        if (placement == null) return false;
        frame.resizeTo(placement.width(), placement.height());
        frame.moveTo(placement.left(), placement.top());
        if (placement.maximized()) {
            frame.maximize();
            // AFTER the maximise: maximising captures whatever the window currently is as the rect to go
            // back to, and on a window opened this frame that is the box from before layout ran.
            frame.setRestoreRect(placement.left(), placement.top(),
                    placement.width(), placement.height());
        }
        if (placement.hidden()) hideAfterRestore.add(frame);
        return true;
    }

    /**
     * Forgets every saved window size and position, and puts each open application's main window back at its default
     * size (its kind's {@code window(w -> w.size(..))}, else most of the screen). The next launch of anything opens at its default.
     *
     * <pre>{@code
     * desktop.resetWindowPlacements();    // the taskbar's "Reset window sizes"
     * }</pre>
     *
     * <p>A maximised window stays maximised; its restore size is what it would return to, and is not touched.</p>
     */
    public void resetWindowPlacements() {
        pendingPlacements.clear();
        for (WindowFrame frame : new ArrayList<>(windowManager.registry().windows())) {
            if (frame.isApplicationMain() && !frame.isMaximized()) windowManager.sizeByDefault(frame);
        }
        savePersistedState();
    }

    private final List<WindowFrame> hideAfterRestore = new ArrayList<>();

    /** On a loading window's content: what an application's window shows until it has built. */
    public static final String LOADING_STATE = "loading";

    /** Each launching application's loading window, by its kind's id. @see #openLoadingWindow */
    private final Map<String, WindowFrame> loading = new HashMap<>();
    /** Kinds whose loading window was closed before their main window arrived. @see #takeCancelledLoading */
    private final Set<String> cancelledLoading = new HashSet<>();

    /**
     * Opens {@code kind}'s window at once, before the application has built it: its title and icon, where its main
     * window was last closed or at its kind's size, and its {@link LoadingView}, on how it looked then.
     * The application's main window takes its place when it is added. Android's starting window
     * and Windows' splash: the click is answered on this frame,
     * however long the application takes.
     *
     * <pre>{@code
     * WindowFrame starter = desktop.openLoadingWindow(kind);
     * // a frame or more later: kind's factory adds its main window, which replaces the starter
     * }</pre>
     *
     * <p>Closing it before the application has built cancels the launch: the launcher asks {@link #isLoading}.
     * Closing it once the application has built, while it is still leaving, closes the application.
     * {@link #endLoadingWindow} takes it down when the launch fails.</p>
     */
    public WindowFrame openLoadingWindow(ApplicationKind kind) {
        return openLoadingWindow(kind, kind.id());
    }

    /**
     * {@link #openLoadingWindow(ApplicationKind)} where the window to come is known by {@code key}: it opens where that
     * one was last, else where any of the kind's was.
     */
    public WindowFrame openLoadingWindow(ApplicationKind kind, String key) {
        return openLoadingWindow(kind, key, null);
    }

    /**
     * As {@link #openLoadingWindow(ApplicationKind, String)}, with what names the window to come: put in another
     * window's title bar where that named its own, while this one borrows it.
     */
    public WindowFrame openLoadingWindow(ApplicationKind kind, String key, @Nullable UIElement name) {
        WindowFrame open = loading.get(kind.id());
        if (open != null && open.state() != WindowState.DESTROYED && !open.isClosing()) return open;
        WindowFrame frame = new WindowFrame(kind.displayName());
        if (kind.icon() != null) frame.setIcon(kind.icon());
        // ITS APPLICATION'S: the pin's slot on the bar, and its kind's size when nothing was recorded. Its theme too, as
        // its window takes this one's place.
        frame.setApplication(kind).markApplicationMain();
        frame.setTheme(kind.theme());
        frame.content().setState(LOADING_STATE, true);
        // Only an application's first window, before any has closed, opens on a plain face
        WindowFrame shown = shownWindowOf(kind);
        ClientPortal page = shown == null ? null : portalOf(shown);
        LastLook look = page != null ? LastLook.live(page::picture) : looks.of(kind.id(), themeOver(kind));
        frame.content().append(new LoadingView(kind).look(look).onCancel(frame::requestClose));
        // Its own title bar first, which names it right; else another window's of the same application
        LastLook.Caption caption = looks.caption(key, themeOver(kind));
        if (caption == null && shown != null) caption = liveCaption(shown, name);
        if (caption == null) caption = looks.lastCaption(kind.id(), themeOver(kind), name);
        if (caption != null) {
            frame.setTitleShown(caption.titleShown());
            frame.setState(WindowFrame.ADOPTED_STATE, true);
            frame.adoptChrome(caption);
        }
        SessionRecord.Placement remembered = pendingPlacements.get(key);
        // The kind's own before any other of its windows': what one saved before it had a key of its own
        if (remembered == null) remembered = pendingPlacements.get(kind.id());
        if (remembered == null) remembered = placementOfApplication(kind.id());
        if (remembered != null && remembered.isUsable()) {
            frame.resizeTo(remembered.width(), remembered.height());
            frame.moveTo(remembered.left(), remembered.top());
        }
        addWindow(frame);
        if (remembered != null && remembered.maximized()) {
            frame.maximize();
            frame.setRestoreRect(remembered.left(), remembered.top(), remembered.width(), remembered.height());
        }
        loading.put(kind.id(), frame);
        return frame;
    }

    /**
     * Whether {@code kind}'s loading window was closed before its application took its place: the launch is cancelled,
     * and the application built behind it quits unseen. Asked once: it forgets.
     */
    public boolean takeCancelledLoading(ApplicationKind kind) {
        if (cancelledLoading.remove(kind.id())) return true;
        if (!loading.containsKey(kind.id()) || isLoading(kind)) return false;
        loading.remove(kind.id());
        return true;
    }

    /** Whether {@code kind}'s loading window is still waiting for its application: not closed, not replaced. */
    public boolean isLoading(ApplicationKind kind) {
        WindowFrame frame = loading.get(kind.id());
        // CLOSING COUNTS AS CLOSED: a build landing during the close's flight would reopen it
        return frame != null && frame.state() != WindowState.DESTROYED && !frame.isClosing();
    }

    /**
     * Takes down {@code kind}'s loading window once its launch is over without a main window taking its place: failed,
     * or built a window that named its application only after it was added.
     *
     * @param successor the window it stood for, which takes its place on the taskbar; null for none
     */
    public void endLoadingWindow(ApplicationKind kind, @Nullable WindowFrame successor) {
        WindowFrame frame = loading.remove(kind.id());
        if (frame == null) return;
        if (successor != null && successor.desktop() == this) replaceLoading(frame, successor);
        else frame.destroy();
    }

    private final LastLook.Looks looks = new LastLook.Looks();

    /** Keeps {@code picture} as how {@code frame}'s application last looked: within the paint that shows it. */
    public void keepLook(CgUiPaintContext ctx, WindowFrame frame, Surface picture, float width, float height) {
        ApplicationKind kind = frame.application();
        String theme = frame.themeId() != null ? frame.themeId() : themeNow();
        if (kind == null) return;
        looks.take(ctx, kind.id(), theme, picture, width, height);
        looks.takeCaption(ctx, kind.id(), frame.key() != null ? frame.key() : kind.id(), theme, frame.record().titleShown(),
                captionPart(frame.adoptedChrome()), captionPart(frame.adoptedActions()));
    }

    /** The window of {@code kind} last used that has a picture to show, or null. */
    @Nullable
    private WindowFrame shownWindowOf(ApplicationKind kind) {
        String theme = themeOver(kind);
        for (WindowFrame frame : windowManager.registry().mruOrder()) {
            if (frame.application() != kind || !frame.isApplicationMain() || frame.isClosing()) continue;
            if (!Objects.equals(frame.themeId() != null ? frame.themeId() : themeNow(), theme)) continue;
            ClientPortal page = portalOf(frame);
            if (page != null && page.picture() != null && page.picture().hasPicture()) return frame;
        }
        return null;
    }

    /** The portal {@code frame} shows its page through, or null: a loading window has none. */
    @Nullable
    private static ClientPortal portalOf(WindowFrame frame) {
        for (UIElement each : frame.content().children()) {
            if (each instanceof ClientPortal portal) return portal;
        }
        return null;
    }

    /** The title bar {@code frame}'s application has now, as pictures of it, or null. */
    @Nullable
    private static LastLook.Caption liveCaption(WindowFrame frame, @Nullable UIElement name) {
        UIElement chrome = liveCaptionPart(frame.adoptedChrome(), name);
        UIElement actions = liveCaptionPart(frame.adoptedActions(), null);
        return chrome == null && actions == null ? null
                : new LastLook.Caption(chrome, actions, frame.record().titleShown());
    }

    @Nullable
    private static UIElement liveCaptionPart(@Nullable UIElement adopted, @Nullable UIElement name) {
        if (!(adopted instanceof ClientPortal portal)) return null;
        Box box = portal.box();
        if (box == null) return null;
        float width = box.width(), height = box.height();
        LastLook.Span own = portal.ownPart();
        return own == null ? LastLook.liveCaption(portal::picture, width, height)
                : LastLook.around(() -> LastLook.liveCaption(portal::picture, width, height), width, height, own, name);
    }

    /** The picture of what an application put in its title bar, or null. */
    @Nullable
    private static LastLook.Part captionPart(@Nullable UIElement adopted) {
        if (!(adopted instanceof ClientPortal portal) || portal.picture() == null) return null;
        Box box = portal.box();
        return box == null ? null : new LastLook.Part(portal.picture(), box.width(), box.height(), portal.ownPart());
    }

    /** The theme {@code kind} opens in: its own, else the desktop's. */
    @Nullable
    private String themeOver(ApplicationKind kind) {
        return kind.theme() != null ? kind.theme() : themeNow();
    }

    /** The desktop's own theme, else the player's. */
    private String themeNow() {
        UIDocument at = document();
        return at != null && at.themeId() != null ? at.themeId() : UiThemeManager.getInstance().activeThemeId();
    }

    /** The loading view of {@code kind}'s opening window, or null when none waits. */
    @Nullable
    public LoadingView loadingView(ApplicationKind kind) {
        if (!isLoading(kind)) return null;
        for (UIElement each : loading.get(kind.id()).content().children()) {
            if (each instanceof LoadingView view) return view;
        }
        return null;
    }

    /** The longest an opening window waits, once its application is built, for it to be worth showing. */
    private static final float MAX_WAIT_SECONDS = 5f;
    /** How far through its open a window is as good as still: its easing has 1% left to go. */
    private static final double OPEN_ENOUGH = 0.7;

    /**
     * Whether {@code starter} may show what is under it: its loading view has been seen, its open has as good as landed,
     * the application has drawn, and no file it restores is still on its way.
     */
    private boolean readyToShow(WindowFrame starter, WindowFrame successor) {
        for (UIElement each : starter.content().children()) {
            if (each instanceof LoadingView view && !view.seen()) return false;
        }
        for (UIElement each : successor.content().children()) {
            // Its own cover: the application says it is not ready
            if (each instanceof LoadingView) return false;
            // Nor one drawn before the application had this window's size: it sits in a corner of it
            if (each instanceof ClientPortal portal
                    && (portal.picture() == null || !portal.picture().hasPicture() || !portal.drawnToSize())) return false;
        }
        if (starter.hasState(WindowAnimator.OPENING)) {
            for (Animation each : starter.getAnimations()) {
                Double through = each.overallProgress();
                // An endless one is at 0 for ever, and is not the opening
                if (each.playState() == Animation.PlayState.RUNNING && through != null && through < OPEN_ENOUGH
                        && Double.isFinite(each.effect().computedTiming().endTime())) return false;
            }
        }
        return !filesInFlight();
    }

    /** {@code successor} where {@code starter} was on the taskbar, then the starter gone. */
    private void replaceLoading(WindowFrame starter, WindowFrame successor) {
        UIDocument flying = starter.document();
        if (flying != null && starter.isMinimizing() && starter.state() != WindowState.HIDDEN) {
            // FLYING TO THE TASKBAR: replaced mid-flight the flight is cut, so the application waits hidden for it to land.
            // The starter's hook: an application gone meanwhile (closed, shown as a screen) takes the starter with it
            successor.hide();
            flying.scheduler().every(starter, (delta, self) -> {
                if (successor.state() == WindowState.DESTROYED) {
                    starter.destroy();
                    { self.disconnect(); return; }
                }
                if (starter.isMinimizing() && starter.state() != WindowState.HIDDEN) return;
                replaceLoading(starter, successor);
                { self.disconnect(); return; }
            });
            return;
        }
        boolean minimised = starter.state() == WindowState.HIDDEN || starter.isMinimizing();
        windowManager.registry().takePlace(successor, starter);
        Taskbar bar = taskbar();
        if (bar != null) bar.takePlace(successor, starter);
        // Minimised, it waits minimised: the build finished in the background, and a restore shows it ready
        if (minimised) {
            successor.hide();
            starter.destroy();
            return;
        }
        // NO CUT TO THE APPLICATION: the starter stays on top until the application is worth showing, then fades off it
        UIDocument document = starter.document();
        if (document == null || !WindowAnimator.isEnabled()) {
            starter.destroy();
            return;
        }
        // ABOVE EVERY ORDINARY WINDOW, NOW: the application's activation raises it over the starter a frame later, and
        // a raise-after hid the starter for those frames. Raises hand out values below the pinned band.
        starter.setStackOrder(WindowManager.PINNED_BAND - 1);
        // THE APPLICATION IS NOT SEEN UNTIL THEN: beneath a starter of glass it showed through as a dark ghost
        successor.setState(WindowFrame.HANDOVER_STATE, true);
        float[] waited = { 0f };
        boolean[] over = { false }, fading = { false };
        // EITHER WINDOW GOING ENDS IT, heard as a signal: a hook goes with its owner, and with a desktop put away
        starter.onDestroyed.connect(() -> {
            if (over[0]) return;
            over[0] = true;
            // CLOSING THE STARTER CLOSES THE APPLICATION it was launching, which has not been seen yet: destroyed unseen
            if (successor.state() != WindowState.DESTROYED) successor.destroy();
        });
        successor.onDestroyed.connect(() -> {
            if (over[0]) return;
            over[0] = true;
            // THE APPLICATION WENT FIRST (closed, or shown as a screen): the starter has nothing left to stand over
            if (starter.state() != WindowState.DESTROYED) starter.destroy();
        });
        // ITS TIMING ON THE STARTER, armed again on every connect: a desktop put away part way (Escape at once, a screen
        // shown) drops a hook, and the starter stayed raised over its application for good
        starter.whileConnected(() -> {
            UIDocument at = starter.document();
            if (at == null || over[0]) return Connection.DISCONNECTED;
            boolean[] stopped = { false };
            at.scheduler().every(starter, (delta, self) -> {
                if (stopped[0] || over[0]) { self.disconnect(); return; }
                if (fading[0] || starter.isClosing()) {
                    // A FADE THE PUT-AWAY CUT ends here; a starter closed by hand takes its unseen application with it
                    if (!fading[0] && successor.state() != WindowState.DESTROYED) successor.destroy();
                    over[0] = true;
                    starter.destroy();
                    { self.disconnect(); return; }
                }
                if (!readyToShow(starter, successor) && (waited[0] += delta) < MAX_WAIT_SECONDS) return;
                // A FRAME UNDER THE STARTER FIRST: the fade takes the starter's title bar off at once
                if (successor.hasState(WindowFrame.HANDOVER_STATE)) {
                    successor.setState(WindowFrame.HANDOVER_STATE, false);
                    return;
                }
                fading[0] = true;
                starter.playTakeoverFade(() -> {
                    over[0] = true;
                    starter.destroy();
                });
                { self.disconnect(); return; }
            });
            return () -> stopped[0] = true;
        });
    }

    /**
     * Whether a file request is still out: an application's restore lands in its replies. Jobs are not counted, since
     * one may run for the session.
     */
    private boolean filesInFlight() {
        WorkspaceClient at = runtime.workspace();
        return at != null && at.health().inFlight() > 0;
    }

    @Nullable
    private WindowFrame loadingFor(WindowFrame frame) {
        ApplicationKind kind = frame.isApplicationMain() ? frame.application() : null;
        if (kind == null) return null;
        WindowFrame starter = loading.get(kind.id());
        if (starter == null || starter == frame) return null;
        loading.remove(kind.id());
        if (starter.state() != WindowState.DESTROYED && !starter.isClosing()) return starter;
        cancelledLoading.add(kind.id());
        return null;
    }

    /** The loading window's geometry, for an application's main window nothing recorded. */
    private static void takeGeometry(WindowFrame frame, WindowFrame starter) {
        if (starter.isMaximized()) {
            frame.maximize();
            frame.setRestoreRect(starter.restoreLeft(), starter.restoreTop(), starter.restoreWidth(), starter.restoreHeight());
            return;
        }
        frame.resizeTo(starter.recordedWidth(), starter.recordedHeight());
        frame.moveTo(starter.getWantedLeft(), starter.getWantedTop());
    }

    /** The waiting placement an application's main window last had, or null. */
    @Nullable
    private SessionRecord.Placement placementOfApplication(String applicationId) {
        for (SessionRecord.Placement placement : pendingPlacements.values()) {
            if (applicationId.equals(placement.app())) return placement;
        }
        return null;
    }

    /** The next window under {@code key} opens shown, though it was left minimised. */
    public void showWhenOpened(String key) {
        pendingPlacements.computeIfPresent(key, (k, placement) -> placement.shown());
    }

    /** A closing window's geometry, for the next window under its key. @see WindowFrame#dispose */
    public void rememberPlacement(WindowFrame frame) {
        if (!SessionRecord.isPersistable(frame)) return;
        pendingPlacements.put(frame.key(), SessionRecord.Placement.of(frame).shown());
    }

    /**
     * Replays activation and minimisation once the host has finished opening windows, one frame later: both are
     * statements about the set, and hiding one during {@code addWindow} would fight its open animation.
     */
    private void armRestorePass() {
        if (restorePassArmed) return;
        UIDocument window = document();
        if (window == null) return;
        restorePassArmed = true;
        window.scheduler().nextFrame(this, () -> {
            restorePassArmed = false;
            runRestorePass();
        });
    }

    private void runRestorePass() {
        // LEAST RECENT FIRST, so the most recently used window is activated last and ends in front.
        // Forwards would leave the desktop showing whatever had been looked at least recently.
        for (int index = pendingMru.size() - 1; index >= 0; index--) {
            WindowFrame frame = windowManager.registry().byKey(pendingMru.get(index));
            if (frame != null && frame.state() == WindowState.VISIBLE
                    && !hideAfterRestore.contains(frame)) {
                windowManager.activate(frame, true);
            }
        }
        pendingMru = List.of();
        // AFTER the activation pass, or activating a window that was put away would bring it back.
        for (WindowFrame frame : hideAfterRestore) {
            if (frame.state() == WindowState.VISIBLE) frame.hide();
        }
        hideAfterRestore.clear();
    }

    /** Once per process, claimed atomically since desktops may run on different threads. @see #announceTheSwitcherOnce */
    private static final AtomicBoolean SWITCHER_ANNOUNCED = new AtomicBoolean();

    /**
     * Tells the user how to switch windows, the first time one is put away. The chord is read from the keymap,
     * never spelled, and nothing is said when the command is unbound. Once per process, and suppressible for
     * good through {@code neverShowAgain}.
     */
    private void announceTheSwitcherOnce() {
        if (SWITCHER_ANNOUNCED.get()) return;
        // NOT WORTH SAYING WITH ONE WINDOW. Advertising a switcher on a desktop that has nothing to switch
        // between teaches a chord that will appear broken the first time it is pressed.
        if (windowManager.registry().size() < 2) return;
        KeyChord chord = Keymap.acceleratorFor(this, DesktopCommands.SWITCH_WINDOW);
        if (chord == null || !SWITCHER_ANNOUNCED.compareAndSet(false, true)) return;
        runtime.notifications().show(Notification.info("Window minimised")
                .withDetail("Press " + chord + " to switch between windows")
                .withNeverShowAgain("desktop.switcherHint"));
    }

    /** Lets a test drive the first-hide announcement more than once. */
    public static void resetSwitcherAnnouncementForTesting() {
        SWITCHER_ANNOUNCED.set(false);
    }

    // ── The host seam ────────────────────────────────────────────────────────────────────
    //
    // What a LOADER calls, and the half of the compositor a harness never needs: a scene is always
    // the thing on screen, so it never asks whether it is, never suspends, and never paints a
    // pinned window over somebody else's GUI. All of it is the COMPOSITOR's rather than the
    // document's -- the engine may not name a desktop, which is why `Desktop.of` names the document
    // and not the reverse.

    /** The document it lives in, attached or suspended from it; null before it was ever added to one. */
    @Nullable
    public UIDocument home() {
        UIDocument here = document();
        return here != null ? here : suspendedIn;
    }

    /** @see #suspend() */
    public boolean isSuspended() {
        return suspended;
    }

    /**
     * Takes the compositor off the tree, as a host does when its screen closes. Nothing matches, lays out or
     * paints, and the services drop every node in the subtree. The windows are untouched: states, positions and
     * z-order stay, so {@link #resume} puts everything back.
     */
    public void suspend() {
        if (suspended) return;
        UIDocument document = document();
        if (document == null) return;
        suspended = true;
        suspendedIn = document;
        document.remove(this);
        onSuspendedChanged.emit(false);
    }

    /**
     * Plays the desktop off screen before its screen closes: the taskbar slides away and every window on it plays its
     * close, a pinned one excepted, since it stays over the game. Then {@code done}, which closes the screen; until
     * {@link #arrive} everything stays gone, so the frames before the close show none of it.
     *
     * <pre>{@code
     * desktop.leave(() -> closeTheScreen());   // Escape pressed
     * // the screen opens again:
     * desktop.resume();
     * desktop.arrive();
     * }</pre>
     *
     * <p>{@code done} runs at once with animations off, and on the document's thread otherwise.</p>
     */
    public void leave(Runnable done) {
        List<WindowFrame> going = new ArrayList<>();
        for (WindowFrame frame : windowManager.registry().windows()) {
            // A closing one keeps its close: another motion would take its place, and it would never be destroyed
            if (frame.state() == WindowState.VISIBLE && !frame.isPinned() && !frame.isClosing()) going.add(frame);
        }
        int[] left = {going.size() + 1};
        Runnable one = () -> {
            if (--left[0] == 0) done.run();
        };
        taskbar.leaveScreen(one);
        for (WindowFrame frame : going) frame.animator().playLeave(one);
    }

    /**
     * Plays the desktop onto the screen as it opens: the taskbar comes in and every window on it plays its open. A
     * window already moving, one the HUD put away and is restoring, keeps its own.
     */
    public void arrive() {
        taskbar.comeOnScreen();
        for (WindowFrame frame : windowManager.registry().windows()) {
            if (frame.state() != WindowState.VISIBLE || frame.isClosing()) continue;
            WindowAnimator animator = frame.animator();
            animator.releaseLeave();
            // Pinned: it stayed over the game, and never left.
            if (frame.isPinned() || animator.isPlaying()) continue;
            animator.playOpen();
        }
    }

    /** Puts the compositor back. @see #suspend() */
    public void resume() {
        if (!suspended) return;
        suspended = false;
        UIDocument document = suspendedIn;
        suspendedIn = null;
        if (document != null && parent() == null) document.append(this);
        onSuspendedChanged.emit(true);
    }

    private final ApplicationRuntime runtime = new ApplicationRuntime();
    private final DesktopApplicationHost applicationHost = new DesktopApplicationHost(this, runtime);

    {
        runtime.useHost(applicationHost);
        runtime.onStorage.connect(() -> this.desktopSettings.useStorage(runtime.config()));
        runtime.applications().onSessionChanged.connect(this::saveSoon);
    }

    private final TaskbarPins pins = new TaskbarPins();
    private final LauncherPins launcherPins = new LauncherPins(this::pinnedByApplications);
    private final LauncherFolders launcherFolders = new LauncherFolders();
    /** Over this node's own settings store, so the shell's settings resolve through the settings tree. */
    private final DesktopSettings desktopSettings = new DesktopSettings(settings());
    /** True while {@link #persistTo} reads the pins back, which is not a change to save. */
    private boolean restoringPins;

    {
        // SAVED AS IT HAPPENS: a pin is something the user arranged, and the record is otherwise written only
        // when the desktop leaves the tree, which a crash or a killed process never reaches.
        pins.onDidChange.connect(() -> {
            if (!restoringPins) savePersistedState();
        });
        launcherPins.onDidChange.connect(() -> {
            if (!restoringPins) savePersistedState();
        });
        launcherFolders.onDidChange.connect(() -> {
            if (!restoringPins) savePersistedState();
        });
    }

    /** The window layer — the work area's box, and the containing block every frame is placed in. */
    public UIElement windowLayer() {
        return windows;
    }

    /**
     * Shows {@code layer}, an application shown as a game screen, under every window of the window layer: what the
     * game-screen mode paints first, the pinned windows over it. One at a time; a second replaces the first.
     */
    public void showScreen(UIElement layer) {
        windows.hostScreen(layer);
        syncPresence();
    }

    /** Whether an application's screen or HUD layer is shown. */
    public boolean showsScreen() {
        return windows.screen != null;
    }

    /** Takes a screen's layer off; nothing when it is not the one shown. */
    public void hideScreen(UIElement layer) {
        if (layer.parent() == windows) windows.remove(layer);
        syncPresence();
    }

    /**
     * Where a free-floating overlay is hosted — the band inside the work area, above every window.
     *
     * <p>What {@link UIDocument#workArea()} answers on a desktop, so a {@code Dialog} lands here without
     * naming a compositor. It covers the work area exactly and holds nothing of its own.</p>
     */
    public UIElement overlayLayer() {
        return overlayLayer;
    }

    /**
     * What is installed on this desktop and what is running — the shell's side of an application.
     *
     * <p>Per desktop rather than process-wide, for the reason every other per-scope registry here is:
     * two desktops in one installation (a game client and a dedicated tool) offer different products and
     * neither should have to know the other exists.</p>
     */
    public ApplicationRegistry applications() {
        return runtime.applications();
    }

    /** The applications pinned to the taskbar, saved with the arrangement. @see TaskbarPins */
    public TaskbarPins pins() {
        return pins;
    }

    /** What is pinned in the launcher, saved with the arrangement. @see LauncherPins */
    public LauncherPins launcherPins() {
        return launcherPins;
    }

    /** The view the launcher's All apps is in and which folder each application is in, saved with the arrangement. @see LauncherFolders */
    public LauncherFolders launcherFolders() {
        return launcherFolders;
    }

    /** What applications ask to have in the launcher, a group at its first application's place. */
    private List<LauncherPins.Item> pinnedByApplications() {
        List<LauncherPins.Item> out = new ArrayList<>();
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (ApplicationKind kind : applications().listed()) {
            String group = kind.startGroup();
            if (group == null) continue;
            if (group.isEmpty()) {
                out.add(new LauncherPins.App(kind.id()));
                continue;
            }
            if (!groups.containsKey(group)) {
                groups.put(group, new ArrayList<>());
                out.add(new LauncherPins.Group("default-" + group, group, List.of()));
            }
            groups.get(group).add(kind.id());
        }
        out.replaceAll(item -> item instanceof LauncherPins.Group group
                ? new LauncherPins.Group(group.key(), group.name(), groups.get(group.name())) : item);
        return out;
    }

    /** The desktop's own settings, in {@code desktop-settings.json}. @see DesktopSettings */
    public DesktopSettings desktopSettings() {
        return desktopSettings;
    }

    /**
     * The work area, as an element that tells its windows when it changed size. The frame list is maintained, not
     * derived: it is read in a layout callback that repeats while geometry settles, so it costs one
     * {@code instanceof} per mutation instead of a type test per element per pass. It refuses anything that is
     * not a window, which is what makes the list provably its children; {@link Desktop#addWindow} is the way in.
     */
    private final class WindowLayer extends UIElement {

        private final List<WindowFrame> frames = new ArrayList<>();

        List<WindowFrame> frames() {
            return Collections.unmodifiableList(frames);
        }

        /**
         * Parks the compositor's own decoration (the snap preview) on the layer as an internal child, through a door
         * of its own so the refusal of non-window children stays shut to applications.
         */
        void hostDecoration(UIElement decoration) {
            if (decoration.parent() == this) return;
            hosted = decoration;
            append(decoration);
        }

        /** The one non-window this layer holds. @see #hostDecoration */
        @Nullable
        private UIElement hosted;

        /**
         * The second exemption: the band free dialogs are hosted into. @see Desktop#overlayLayer()
         *
         * <p>A field of its own rather than a widened test, for the reason the one above gives — the
         * layer says which nodes it is making an exception for, and two named ones stay as legible as
         * one. Both are the compositor's own furniture; neither is reachable by an application.</p>
         */
        @Nullable
        private UIElement overlays;

        /** The third: an application shown as a game screen, under every window. @see Desktop#showScreen */
        @Nullable
        private UIElement screen;

        void hostScreen(UIElement layer) {
            if (layer.parent() == this) return;
            if (screen != null) remove(screen);
            screen = layer;
            insertAt(0, layer);
        }

        void hostOverlays(UIElement layer) {
            if (layer.parent() == this) return;
            overlays = layer;
            append(layer);
        }

        @Override
        public UIElement insertAt(int index, UIElement child) {
            // The fourth: a maximise's or a snap's view transition, whose overlay the layer holds while it plays
            if (!(child instanceof WindowFrame) && child != hosted && child != overlays && child != screen
                    && !ViewTransition.isOverlay(child)) {
                throw new UnsupportedOperationException(
                        "The desktop's window layer holds WindowFrames — use Desktop.addWindow(frame)");
            }
            super.insertAt(index, child);
            if (!(child instanceof WindowFrame)) return this;
            // AFTER the super call, and at the same index: the insertion may have re-entered this class
            // through remove (a frame moving from another desktop), and inserting first would then be
            // undone by that removal. Index-matched so the list order is the child order, which is what
            // makes "insertion order" in windows() mean anything.
            frames.add(Math.min(index, frames.size()), (WindowFrame) child);
            return this;
        }

        @Override
        public boolean remove(UIElement child) {
            boolean removed = super.remove(child);
            if (removed && child == hosted) hosted = null;
            if (removed && child == overlays) overlays = null;
            if (removed && child == screen) screen = null;
            if (removed && !(child instanceof WindowFrame)) return true;
            if (removed) {
                frames.remove(child);
                // THE STATE FOLLOWS THE TREE. Detaching a frame IS hiding it, whichever route did the
                // detaching -- so a bare removeSelf() cannot leave a window that is out of the tree and
                // still claims to be visible.
                WindowFrame frame = (WindowFrame) child;
                frame.markHidden();
                // The active window cannot be one that left. Through deactivate() so it announces, before the announcement
                // below. It hands over to nobody: leaving the tree is also what minimising looks like, and handing over would
                // drop the caret into a window the user did not ask for. Destroying the active window hands over from
                // WindowFrame.dispose().
                if (windowManager.activeWindow() == child) windowManager.deactivate();
                if (!frame.isDisposing()) announceTheSwitcherOnce();
                windowManager.registry().changed();
                // LAST, and after the activation above rather than before it: eviction can destroy a
                // window, and destroying one re-enters this method. Doing it while the active window is
                // still the frame that just left would have activateTopmost() choosing between windows
                // one of which is mid-removal.
                windowManager.registry().evictIfNeeded();
            }
            return removed;
        }

        /**
         * Places what is unplaced and re-clamps what is not, once layout has settled. An {@code afterLayout} hook
         * because it reads measured geometry, which a per-frame hook would read from before the layer existed.
         */
        @Override
        protected void connected() {
            super.connected();
            UIDocument document = document();
            if (document != null) document.scheduler().afterLayout(this, delta -> {
                placeAndClamp();
            });
        }

        private void placeAndClamp() {
            for (int i = 0; i < frames.size(); i++) {
                WindowFrame frame = frames.get(i);
                // An unplaced window is placed here: on the pass that first puts a window on an empty desktop the layer is
                // 0x0 and the frame's own callback places nothing, then never fires again. Without this the window draws
                // at the left edge and flies in from there on its first open.
                if (frame.isPlaced()) frame.reclamp();
                else windowManager.placeByCascade(frame);
            }
        }
    }
}
