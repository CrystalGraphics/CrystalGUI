package com.crystalgui.desktop.app;

import com.crystalgui.application.Application;

import java.util.function.BooleanSupplier;

import javax.annotation.Nullable;

import com.crystalgui.core.window.WindowState;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.window.WindowBounds;
import com.crystalgui.desktop.window.WindowChrome;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * An application's handle on one of its windows: what to show in it, requests to the window manager, and the events
 * the manager reports back. You get one from {@link AppWindows#open} and never touch the frame that draws it.
 *
 * <pre>{@code
 * AppWindow main = AppWindows.of(app).open(WindowSpec.titled("Planner").size(900, 600));
 * main.setContent(new PlannerView(app));
 * main.onCloseRequested(() -> !dirty());          // false keeps the window: ask the user first
 * main.onClosed(() -> release());                 // however it was closed
 *
 * AppWindow dialog = main.openOwned(WindowSpec.titled("Rename").size(360, 140));
 * dialog.setContent(new RenameForm(name -> { rename(name); dialog.close(); }));
 * }</pre>
 *
 * <ul>
 *   <li>Every method that changes the window is a <em>request</em>: the manager decides, and {@link #state()} is what
 *       it last reported, so read it after the request has been served, not straight after asking.</li>
 *   <li>Two handles on one window are equal, so a handle is safe as a map key or in a list.</li>
 *   <li>{@link #destroy()} ends a window without asking; {@link #close()} asks first, as the X does.</li>
 * </ul>
 */
public final class AppWindow {

    private final WindowFrame frame;
    @Nullable
    private final Desktop desktop;
    /** The application's own document and this window's client in it; null when it runs in the shell's. */
    @Nullable
    private final AppDocument document;
    @Nullable
    private final ClientRoot client;

    private AppWindow(WindowFrame frame, @Nullable Desktop desktop, @Nullable AppDocument document,
                      @Nullable ClientRoot client) {
        this.frame = frame;
        this.desktop = desktop;
        this.document = document;
        this.client = client;
    }

    /** A handle on {@code frame}. For the engine, which owns frames; an application gets its handles from {@link AppWindows}. */
    public static AppWindow of(WindowFrame frame) {
        return new AppWindow(frame, null, null, null);
    }

    static AppWindow of(WindowFrame frame, Desktop desktop, @Nullable AppDocument document, @Nullable ClientRoot client) {
        return new AppWindow(frame, desktop, document, client);
    }

    /**
     * Runs {@code work} on the shell's document, where the frame lives: at once when already there. Every request an
     * application makes of its window goes through here, so it may be made from the application's own thread.
     */
    void onShell(Runnable work) {
        UIDocument at = shellDocument();
        if (at == null) work.run();
        else at.execute(work);
    }

    /**
     * Runs {@code work} on the application's thread, where its content lives: at once when already there, else after
     * what is queued. For code that holds this handle on another thread and wants to touch what the window shows.
     *
     * <pre>{@code
     * window.execute(() -> view.select(row));
     * }</pre>
     */
    public void execute(Runnable work) {
        onApplication(work);
    }

    private void onApplication(Runnable work) {
        if (document != null) document.execute(work);
        else onShell(work);
    }

    @Nullable
    private UIDocument shellDocument() {
        Desktop shell = desktop != null ? desktop : frame.desktop();
        return shell == null ? null : shell.document();
    }

    /**
     * The document the application's content runs in, or null when it runs in the shell's: what a tool that inspects
     * an application, such as the profiler's Animations tab, reaches it through.
     */
    @Nullable
    public UIDocument applicationDocument() {
        return document == null ? null : document.document();
    }

    /** The frame that draws this window. The engine's: an application never names it. */
    public WindowFrame frame() {
        return frame;
    }

    /**
     * What reaches past this window's content and so makes the whole window scroll, though the content itself fits it:
     * a region that should scroll on its own and does not. The engine logs each once; null while nothing does.
     *
     * <pre>{@code
     * UIElement spill = window.overflowing();   // after a frame at the zoom in question
     * if (spill != null) fail(spill + " in " + spill.parentElement());
     * }</pre>
     *
     * <p>Application's document thread. Always null for a window whose content runs in the shell's document.</p>
     */
    @Nullable
    public UIElement overflowing() {
        return client == null ? null : client.overflowing();
    }

    /** The element the window shows its content in; append to it, or replace it with {@link #setContent}. */
    public UIElement content() {
        return client != null ? client : frame.content();
    }

    /**
     * Shows {@code root} in the window. A root that is a {@code WindowChrome}, as a workbench is, also supplies the
     * window's menu bar, so pass it here rather than appending it to {@link #content()}.
     */
    public AppWindow setContent(UIElement root) {
        if (client != null) {
            client.setContent(root);
            WindowChrome provider = WindowChrome.of(root);
            if (provider != null) adoptCaption(provider);
        } else {
            frame.setContent(root);
        }
        return this;
    }

    /**
     * Gives the caption the bar of an application in its own document, which cannot be moved across documents: the bar
     * gets a client of its own, shown by a portal in the caption, so the window has one header and not two.
     */
    private void adoptCaption(WindowChrome provider) {
        UIElement bar = provider.captionChrome();
        // THE ACTIONS ARE A CLIENT OF THEIR OWN, for the control strip at the caption's end, beside the window's buttons.
        UIElement actions = provider.captionActions();
        if (bar == null && actions == null || document == null) return;
        ClientRoot barRoot = bar == null ? null : captionClient(bar);
        ClientRoot actionsRoot = actions == null ? null : captionClient(actions);
        onShell(() -> {
            ClientPortal portal = barRoot == null ? null : new ClientPortal(document, barRoot, true);
            ClientPortal actionsPortal = actionsRoot == null ? null : new ClientPortal(document, actionsRoot, true);
            frame.setState(WindowFrame.ADOPTED_STATE, true);
            frame.adoptChrome(new WindowChrome() {
                @Override
                public UIElement captionChrome() {
                    return portal;
                }

                @Override
                public UIElement captionActions() {
                    return actionsPortal;
                }
            });
        });
    }

    /** Full screen for what its content shows: the frame's, on the shell's thread. */
    Runnable fillScreen() {
        Runnable[] restore = new Runnable[1];
        onShell(() -> restore[0] = frame.fillScreen());
        return () -> onShell(() -> restore[0].run());
    }

    private ClientRoot captionClient(UIElement content) {
        ClientRoot client = new ClientRoot();
        client.asCaption(this.client);
        content.setState(WindowFrame.ADOPTED_CHROME_STATE, true);
        client.setContent(content);
        document.addClient(client);
        return client;
    }

    /**
     * Where this window's client area is on the desktop, for turning a point in the application's own document into a
     * desktop one. The border and caption are what the client size leaves of the outer size.
     */
    public WindowBounds clientBounds(float fallbackWidth, float fallbackHeight) {
        WindowBounds outer = frame.bounds(fallbackWidth, fallbackHeight);
        // The client's size is in its document's units, which keep a zoom of their own
        UIDocument shell = frame.document();
        float units = document == null || shell == null ? 1f : shell.styles().layoutZoom() / document.scale();
        float cw = document == null ? 0f : document.windowWidth() / units, ch = document == null ? 0f : document.windowHeight() / units;
        if (cw <= 0f || ch <= 0f || cw > outer.width() || ch > outer.height()) return outer;
        float side = (outer.width() - cw) / 2f;
        return new WindowBounds(outer.left() + side, outer.top() + (outer.height() - ch) - side, cw, ch);
    }

    /**
     * Puts this window in a theme of its own, frame and content, whatever its application's is; null for the
     * application's again. Any thread.
     *
     * <pre>{@code
     * preview.setTheme("crystalgui:crystal-light");     // this window is light, the application's others are not
     * }</pre>
     */
    public AppWindow setTheme(@Nullable String id) {
        onShell(() -> {
            // FROM THE FRAME: a handle out of AppWindows.all() or active() holds no document.
            ClientPortal portal = ClientPortal.of(frame);
            Desktop shell = desktop != null ? desktop : frame.desktop();
            if (portal != null) portal.appDocument().themeWindow(frame, portal.client(), id);
            else frame.setTheme(id != null || shell == null ? id : shell.applicationHost().themeFor(frame));
        });
        return this;
    }

    /** The title shown in the caption, the taskbar and the switcher. */
    public String title() {
        return frame.getTitle();
    }

    /** Requests a new title. */
    public AppWindow title(String title) {
        onShell(() -> frame.setTitle(title));
        return this;
    }

    /** Requests a namespaced icon id, or null for the monogram of the title. */
    public AppWindow icon(@Nullable String icon) {
        onShell(() -> frame.setIcon(icon));
        return this;
    }

    /** Where the window is in its life: visible, hidden (minimised or put away), or destroyed. */
    public WindowState state() {
        return frame.state();
    }

    /** Whether this window holds the focus. */
    public boolean isActive() {
        return frame.isActive();
    }

    /** Requests a place, in the work area's coordinates; the manager clamps it on screen. */
    public AppWindow moveTo(float left, float top) {
        onShell(() -> frame.moveTo(left, top));
        return this;
    }

    /** Requests a size; the window's minimum size wins over a smaller one. */
    public AppWindow resizeTo(float width, float height) {
        onShell(() -> frame.resizeTo(width, height));
        return this;
    }

    /**
     * Where the window is and how big, for a session record; never a zero size, and {@code fallbackWidth} by
     * {@code fallbackHeight} when it never had one. From the application's thread it is the last measurement the shell
     * took, refreshed for the next ask.
     */
    public WindowBounds bounds(float fallbackWidth, float fallbackHeight) {
        UIDocument shell = shellDocument();
        if (shell == null || shell.isCurrent()) return frame.bounds(fallbackWidth, fallbackHeight);
        shell.execute(frame::measureBounds);
        WindowBounds known = frame.lastBounds();
        return known != null ? known
                : new WindowBounds(frame.getWantedLeft(), frame.getWantedTop(), fallbackWidth, fallbackHeight);
    }

    /** Puts the window away without ending it; a window with a {@link WindowSpec#hideOnClose} policy does the same on its X. */
    public void hide() {
        onShell(frame::hide);
    }

    /** Adds or removes a style class on the frame, for a sheet to key a mode on. */
    public AppWindow styleClass(String cssClass, boolean on) {
        onShell(() -> frame.toggleClass(cssClass, on));
        return this;
    }

    /** Sends the window to its taskbar entry; {@link #activate()} brings it back. */
    public void minimise() {
        onShell(frame::minimize);
    }

    public void maximise() {
        onShell(frame::maximize);
    }

    /** Back from maximised, or from hidden, to where it was. */
    public void restore() {
        onShell(() -> {
            if (frame.state() == WindowState.HIDDEN) frame.show(true);
            else frame.restore();
        });
    }

    /** Brings the window forward whatever state it is in: shown if hidden, raised if behind, focused either way. */
    public void activate() {
        onShell(() -> {
            if (frame.state() == WindowState.HIDDEN) frame.show(true);
            Desktop on = frame.desktop();
            if (on != null) on.windowManager().activate(frame, true);
        });
    }

    /**
     * Closes the window as its X does: the {@link #onCloseRequested} guard is asked, then the window's policy
     * destroys or hides it.
     *
     * @return whether the request was handled; a refusing guard still handles it. From another document's thread the
     *         request is posted, and answered true
     */
    public boolean close() {
        UIDocument shell = shellDocument();
        if (shell == null || shell.isCurrent()) return frame.requestClose();
        shell.execute(frame::requestClose);
        return true;
    }

    /** Ends the window now, without asking the guard. */
    public void destroy() {
        onShell(frame::destroy);
    }

    /**
     * Asks before a close the user made. Return false to keep the window; the answer is final for that request, so
     * to prompt, return false, ask, then call {@link #close()} again from the prompt's callback. Asked on the shell's
     * thread, so it reads only what the application keeps safe to read there.
     */
    public AppWindow onCloseRequested(BooleanSupplier allow) {
        onShell(() -> frame.setDiscardGuard(allow));
        return this;
    }

    /** Runs on the application's thread when the window is hidden, by its X or its minimise when it hides on close. */
    public AppWindow onHidden(Runnable then) {
        onShell(() -> frame.onHidden.connect(() -> onApplication(then)));
        return this;
    }

    /** Runs once the window has been destroyed, however it ended, on the application's thread. */
    public AppWindow onClosed(Runnable then) {
        onShell(() -> frame.onDestroyed.connect(() -> onApplication(then)));
        return this;
    }

    /**
     * Opens a window owned by this one: it minimises and closes with it and stays above it.
     *
     * @throws IllegalStateException when this window is not on a desktop (it was destroyed)
     */
    public AppWindow openOwned(WindowSpec spec) {
        Desktop on = desktop != null ? desktop : frame.desktop();
        if (on == null) throw new IllegalStateException("window is not on a desktop: " + title());
        return AppWindows.open(on, frame.application(), document, spec.ownedBy(this));
    }

    /**
     * Adds a button to the title bar, its glyph a sheet's rule on {@code partClass}: for a window the caller owns. A
     * main window's actions come from its content's {@code WindowChrome.captionActions()}.
     *
     * <pre>{@code
     * window.addCaptionAction("window-dock", "Dock", () -> dockBack());
     * }</pre>
     */
    public void addCaptionAction(String partClass, String tooltip, Runnable onPress) {
        onShell(() -> frame.addCaptionAction(partClass, tooltip, () -> onApplication(onPress)));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof AppWindow window && window.frame == frame;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(frame);
    }
}
