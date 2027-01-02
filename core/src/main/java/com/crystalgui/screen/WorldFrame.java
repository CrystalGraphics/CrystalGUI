package com.crystalgui.screen;

import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.widget.CgWidgetComponent;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationFrame;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.FaultReport;
import com.crystalgui.application.Presentation;
import com.crystalgui.desktop.app.AppDocument;
import com.crystalgui.desktop.app.ClientRoot;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.world.CgDocumentContent;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import javax.annotation.Nullable;

/*
 * An application on a panel in the world: its client, shown by a portal in a document of the panel's own, which a
 * CgWidgetComponent draws. What ApplicationScreen is to the game window. Nothing takes input from it yet.
 */
final class WorldFrame implements ApplicationFrame, DesktopApplicationHost.Releasable {

    private final UIDocument panel = new UIDocument();
    private final AppDocument document;
    private final Runnable quit;
    private final Consumer<Boolean> visible;
    private final ClientRoot client;
    /* Render thread */
    @Nullable
    private CgWidgetComponent component;
    private volatile boolean closed, hidden;

    private static final AtomicInteger UP = new AtomicInteger();

    /* Whether an application is on a panel, which keeps its documents framed */
    static boolean anyUp() {
        return UP.get() > 0;
    }

    private WorldFrame(AppDocument document, ClientRoot client, Runnable quit, Consumer<Boolean> visible) {
        this.document = document;
        this.client = client;
        this.quit = quit;
        this.visible = visible;
    }

    /* The shell's thread */
    static ApplicationFrame show(@Nullable Application application, ApplicationKind kind, @Nullable AppDocument document,
                                 UIElement content, @Nullable DesktopApplicationHost.Standing stands, Runnable quit,
                                 Consumer<Boolean> visible) {
        Objects.requireNonNull(document, "an application in the world has a document of its own");
        Objects.requireNonNull(stands, "and a place to stand");
        ClientRoot client = document.ask(() -> document.openClient(content));
        WorldFrame frame = new WorldFrame(document, client, quit, visible);
        UP.incrementAndGet();
        // The panel's tree is the render thread's, which frames it: nothing of it is made on the shell's
        CgHostThread.RENDER.run(() -> {
            if (frame.closed) return;
            frame.build(kind);
            frame.component = CgWidgetComponent.world(new CgDocumentContent(frame.panel, stands.cssWidth()),
                    stands.placement()).pixels(stands.cssWidth()).backdrop(true).interactive(8);
            // The application's own document is where its widgets are, not the panel's
            document.document().soundsAt(stands.placement());
        });
        visible.accept(true);
        return frame;
    }

    private void build(ApplicationKind kind) {
        UiThemeManager themes = UiThemeManager.getInstance();
        themes.installInto(panel.styles());
        themes.followUserSettings();
        UIElement layer = new UIElement();
        layer.addClass(WindowFrame.applicationClass(kind.id()));
        layer.layout(layout -> layout.widthPercent(100).heightPercent(100));
        document.keepThemed(layer);
        UIElement portal = document.portalTo(client);
        portal.layout(layout -> layout.widthPercent(100).heightPercent(100));
        layer.append(portal);
        panel.append(layer);
        document.showPopupsIn(panel);
    }

    @Override
    public Presentation presentation() {
        return Presentation.WORLD;
    }

    @Override
    public void activate() {
        if (hidden) setShown(true);
    }

    @Override
    public void hide() {
        if (!hidden) setShown(false);
    }

    private void setShown(boolean shown) {
        hidden = !shown;
        CgHostThread.RENDER.run(() -> {
            if (component != null) component.visible(shown);
        });
        visible.accept(shown);
    }

    @Override
    public void close() {
        if (closed) return;
        release();
        quit.run();
    }

    @Override
    public void release() {
        if (closed) return;
        closed = true;
        UP.decrementAndGet();
        CgHostThread.RENDER.run(() -> {
            if (component != null) component.remove();
            component = null;
        });
        document.document().soundsAt(null);
        document.execute(() -> document.removeClient(client));
    }

    @Override
    public boolean isClosed() {
        return closed;
    }

    @Override
    public void showLoading(boolean loading) {
    }

    /* Nowhere on a panel to say it yet: the log has it */
    @Override
    public void showFault(FaultReport report) {
        close();
    }

    @Override
    @Nullable
    public UIElement overflowing() {
        return null;
    }
}
