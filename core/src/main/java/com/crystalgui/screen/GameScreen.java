package com.crystalgui.screen;

import java.util.function.Consumer;

import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgraphics.render.host.CgStageHost;
import com.crystalgraphics.render.stage.CgRenderStage;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.desktop.dialog.FailureWindow;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.viewport.Readouts;
import com.crystalgui.viewport.CgUiViewport;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.game.PictureView;
import com.crystalgui.widget.text.UIText;

import javax.annotation.Nullable;

/**
 * One {@link ScreenKind} on screen: its own document and viewport, filling the window, made when the kind is shown and
 * dropped when it closes. The host's screen holds {@link #owner()}; {@link CgUiScreen} frames, routes input to and ticks
 * it.
 *
 * <p>A fault in its build, its frame or a task sent to it replaces its content with an error panel the player closes;
 * the game carries on.</p>
 */
final class GameScreen {

    /** The class on its root, which the user-agent sheet sizes and darkens. */
    static final String ROOT_CLASS = "__game-screen__";
    static final String FAULT_CLASS = "__screen-fault__";
    private static final String FAULT_HOST_CLASS = "__screen-fault-host__";
    private static final String FAULT_TITLE_CLASS = "__screen-fault-title__";
    private static final String FAULT_DETAIL_CLASS = "__screen-fault-detail__";

    private final ScreenKind kind;
    private final UIDocument document;
    private final UIElement root = new UIElement();
    private final CgUiViewport viewport;
    private final ScreenContext context;
    private final Connection scale;
    private final CgUiViewport.Content content;

    private volatile boolean closeRequested;
    @Nullable
    private volatile Throwable fault;

    private final CgScreens.Owner owner = new CgScreens.Owner() {
        @Override
        public void shown() {
            CgUiScreen.gameScreenShown(GameScreen.this);
        }

        @Override
        public void hidden() {
            CgUiScreen.gameScreenHidden(GameScreen.this);
        }

        @Override
        public boolean pausesGame() {
            return kind.pausesGame();
        }

        /** A screen with a background covers the window, so the HUD drawn over screens (1.21.6 to 26.0) would land on it. */
        @Override
        public boolean hidesHud() {
            return kind.background() != ScreenKind.Background.NONE;
        }

        @Override
        public boolean textInputArea(float[] out) {
            float[] area = viewport.readout(CgUiViewport.TEXT_INPUT_AREA);
            if (area == null) return false;
            System.arraycopy(area, 0, out, 0, 4);
            return true;
        }

        @Override
        public boolean panel(float[] out) {
            float[] rect = viewport.readout(CgUiViewport.CONTAINER_PANEL);
            if (rect == null) return false;
            System.arraycopy(rect, 0, out, 0, 4);
            return true;
        }

        @Override
        public int hoveredSlot() {
            Integer slot = viewport.readout(CgUiViewport.HOVERED_SLOT);
            return slot == null ? -1 : slot;
        }

        @Override
        public float[] slotPlaces() {
            return viewport.readout(CgUiViewport.SLOT_PLACES);
        }
    };

    /** Longest a screen's first frame waits for its pictures. */
    private static final long HOLD_NANOS = 500_000_000L;

    /** Paint holding, on the document thread: when the first held frame was, and whether a frame has shown. */
    private long holdingSince;
    private boolean contentful;

    // A picture this frame painted with nothing, or a view still showing nothing (unsized, or its empty paint kept).
    // Only while holding, so the walk's allocation is the first frames'
    private boolean pending(CgUiPaintContext ctx) {
        if (ctx.canvas().picturesPending() > 0) return true;
        for (UIElement e : root.querySelectorAll("*")) {
            if (e instanceof PictureView v && v.waiting()) return true;
        }
        return false;
    }

    /** A container screen's panel and slots (ScreenContext.containerPanel); on the document. */
    @Nullable
    private ScreenContext.ContainerPanel containerPanel;
    /** The panel's rect and slot places last reported: a readout is a commit's, so a new array only when one moves. */
    private float[] reportedPanel = new float[4], reportedPlaces = new float[0];

    void containerPanel(ScreenContext.ContainerPanel panel) {
        containerPanel = panel;
    }

    // Each slot's place from the panel's corner, in GUI units as the panel's rect is; NaN for a slot no element shows
    private float[] slotPlaces(ScreenContext.ContainerPanel container, Box panelBox) {
        int count = container.slotCount();
        float[] was = reportedPlaces;
        float[] now = was.length == count * 2 ? null : new float[count * 2];
        float zoom = Math.max(1e-3f, panelBox.zoom());
        for (int i = 0; i < count; i++) {
            UIElement slot = container.slotElement(i);
            Box box = slot == null ? null : slot.box();
            float x = box == null ? Float.NaN : (box.worldX() - panelBox.worldX()) / zoom;
            float y = box == null ? Float.NaN : (box.worldY() - panelBox.worldY()) / zoom;
            if (now == null && (Float.compare(was[i * 2], x) != 0 || Float.compare(was[i * 2 + 1], y) != 0)) now = was.clone();
            if (now != null) {
                now[i * 2] = x;
                now[i * 2 + 1] = y;
            }
        }
        if (now != null) reportedPlaces = now;
        return reportedPlaces;
    }

    // The panel in the game's GUI units: world (device) pixels over the box's device pixels per unit
    private float[] panelRect(Box box) {
        float zoom = Math.max(1e-3f, box.zoom());
        float x = box.worldX() / zoom, y = box.worldY() / zoom, w = box.width(), h = box.height();
        float[] was = reportedPanel;
        if (was[0] != x || was[1] != y || was[2] != w || was[3] != h) reportedPanel = new float[] {x, y, w, h};
        return reportedPanel;
    }

    /** Builds the document and sends the kind's builder to it. Render thread. */
    GameScreen(ScreenKind kind) {
        this.kind = kind;
        document = CgUiScreen.newDocument();
        root.addClass(ROOT_CLASS);
        root.addClass("__background-" + kind.background().name().toLowerCase(java.util.Locale.ROOT) + "__");
        viewport = CgUiViewport.open(document, kind.threading() == ApplicationKind.Threading.INLINE
                ? CgUiViewport.Threading.INLINE : CgUiViewport.Threading.fromFlags(), "screen:" + kind.id());
        context = new ScreenContext(this, kind, document, root);
        scale = kind.uiScale() != 0f ? null : UiScale.bind(document, kind.id());
        if (kind.uiScale() > 0f) document.execute(() -> document.styles().setZoom(kind.uiScale(), 1f));
        // Before the build: its first layout is at the game's scale, not a frame at 1 and then the real one
        if (kind.uiScale() == ScreenKind.GAME_SCALE) followGameScale();
        viewport.onFault(this::fault);
        content = new CgUiViewport.Content() {
            @Override
            public boolean frame(float deltaSeconds, int width, int height) {
                // Minecraft's GUI is a whole number of units, rounded up (Window.calculateScale): a screen in its
                // units lays out in that space, or what it centres lands a pixel off vanilla's
                float s = gameScale;
                if (kind.uiScale() == ScreenKind.GAME_SCALE && s >= 1f) {
                    width = (int) (Math.ceil(width / s) * s);
                    height = (int) (Math.ceil(height / s) * s);
                }
                document.frame(deltaSeconds, width, height);
                return true;
            }

            @Override
            public void paint(CgUiPaintContext ctx) {
                document.paint(ctx);
            }

            // Chromium's paint holding: until a frame shows every picture it asks for, what was there stays, as
            // vanilla's screen opens with its items drawn; a picture that never comes releases it after HOLD_NANOS
            @Override
            public boolean holds(CgUiPaintContext ctx) {
                if (contentful) return false;
                long now = System.nanoTime();
                if (holdingSince == 0L) holdingSince = now;
                if (!pending(ctx) || now - holdingSince > HOLD_NANOS) contentful = true;
                return !contentful;
            }

            @Override
            public void readouts(Readouts out) {
                ScreenContext.ContainerPanel container = containerPanel;
                UIElement panel = container == null ? null : container.panel();
                if (panel == null) return;
                Box box = panel.box();
                if (box != null) {
                    out.put(CgUiViewport.CONTAINER_PANEL, panelRect(box));
                    if (container.placesSlots()) out.put(CgUiViewport.SLOT_PLACES, slotPlaces(container, box));
                }
                out.put(CgUiViewport.HOVERED_SLOT, container.hovered());
            }

            @Override
            public void failed(Throwable cause) {
                fault(cause);
            }
        };
        viewport.execute(this::build);
    }

    /** On the document. */
    private void build() {
        document.append(root);
        try {
            kind.builder().build(context);
        } catch (RuntimeException | LinkageError failed) {
            fault(failed);
        }
    }

    ScreenKind kind() {
        return kind;
    }

    CgUiViewport viewport() {
        return viewport;
    }

    CgUiViewport.Content content() {
        return content;
    }

    CgScreens.Owner owner() {
        return owner;
    }

    /** Runs {@code work} on its document and waits. */
    void run(Consumer<UIDocument> work) {
        viewport.run(() -> work.accept(document));
    }

    /** Asked from any thread; the screen closes at the host's next tick. */
    void requestClose() {
        closeRequested = true;
    }

    /** Whether a close was asked for, once. Render thread. */
    boolean takeCloseRequest() {
        boolean asked = closeRequested;
        closeRequested = false;
        return asked;
    }

    @Nullable
    Throwable fault() {
        return fault;
    }

    /** A fault anywhere in it: logged once, the content replaced by the error panel. Any thread. */
    void fault(Throwable cause) {
        if (fault != null) return;
        fault = cause;
        CrystalGuiCore.LOGGER.error("[cgui] the screen '{}' stopped working", kind.id(), cause);
        document.execute(() -> {
            try {
                showFault(cause);
            } catch (RuntimeException | LinkageError panelFailed) {
                // The panel is ours and this is the last resort: the player is not left on a blank screen.
                CrystalGuiCore.LOGGER.error("[cgui] the error panel of '{}' failed too; closing it", kind.id(), panelFailed);
                requestClose();
            }
        });
    }

    /** On the document. */
    private void showFault(Throwable cause) {
        root.removeAll();
        UIElement host = new UIElement();
        host.addClass(FAULT_HOST_CLASS);
        UIElement panel = new UIElement();
        panel.addClass(FAULT_CLASS);
        UIText title = new UIText(kind.id() + " stopped working");
        title.addClass(FAULT_TITLE_CLASS);
        UIText why = new UIText(FailureWindow.detail(cause));
        why.addClass(FAULT_DETAIL_CLASS);
        Button close = new Button("Close");
        close.onPressed.connect(this::requestClose);
        panel.append(title, why, close);
        host.append(panel);
        root.append(host);
    }

    /** The kind's host-frame work, once a host frame. Render thread. */
    void hostFrame() {
        if (fault != null) return;
        if (kind.uiScale() == ScreenKind.GAME_SCALE) followGameScale();
        try {
            context.runHostFrame();
        } catch (RuntimeException | LinkageError failed) {
            fault(failed);
        }
    }

    /** The game's GUI scale as last applied to the document; 0 before the first. Set on the render thread. */
    private volatile float gameScale;

    // A screen in Minecraft's units: the document's scale is the GUI scale the game's overlay frame last drew at
    private void followGameScale() {
        float now = CgStageHost.frame(CgRenderStage.HUD).guiScale();
        if (now == gameScale || !(now > 0f)) return;
        gameScale = now;
        document.execute(() -> document.styles().setZoom(now, 1f));
    }

    /** Runs the kind's close hooks on the document and drops it. Render thread. */
    void dispose() {
        context.dropHostFrame();
        if (scale != null) scale.disconnect();
        try {
            viewport.run(context::runClosed);
        } catch (RuntimeException | LinkageError failed) {
            CrystalGuiCore.LOGGER.error("[cgui] closing the screen '{}' failed", kind.id(), failed);
        }
        viewport.close();
    }
}
