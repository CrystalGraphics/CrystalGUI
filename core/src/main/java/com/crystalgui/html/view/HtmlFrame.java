package com.crystalgui.html.view;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.platform.service.CgCursorService;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.core.cursor.Cursor;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.service.FullscreenHost;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.ui.event.KeyboardEvent;
import com.crystalgui.ui.service.CursorSource;
import com.crystalgui.widget.scroll.ScrollerView;

import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import javax.annotation.Nullable;

/**
 * A page in a window of its own, as an {@code <iframe>} has it: it scrolls in it, and {@code vh}, {@code @media} and
 * {@code position: fixed} are of this element's size.
 *
 * <pre>{@code
 * HtmlFrame frame = new HtmlFrame(host);
 * frame.page().show(HtmlParser.document(text));
 * frame.setZoom(1.25f);                    // as a browser's: @media sees a smaller window
 * panel.append(frame);                     // its size is the panel's to give
 * }</pre>
 *
 * <p>It costs a document. For text that is as tall as its page, in an app that scrolls it, use {@link HtmlView} alone.</p>
 */
public final class HtmlFrame extends UIElement implements CursorSource {

    public static final Name NAME = Name.of("htmlframe");

    private static final StyleSheet LOOK = StyleSheet.parse("""
            /* The window below a short page is the page's too: a selection starts there */
            .html-frame { width: 100%; height: 100%; position: relative; isolation: isolate; user-select: contain; }
            .html-frame > htmlview { display: block; width: 100%; height: 100%; }
            """, "html-frame");

    private final UIDocument inner = new UIDocument();
    private final Canvas scroller = new Canvas();
    private final HtmlView page;
    private List<StyleSheet> sheets = new ArrayList<>();
    @Nullable
    private UIDocument.Ownership owned;
    private float zoom = 1f, width, height;
    private long shown = -1L;
    private float scrolled;
    /** What a browser's window has behind a page, and behind one that says it can be dark. */
    private static final int CANVAS = 0xFFFFFFFF, DARK_CANVAS = 0xFF121212;

    public HtmlFrame(HtmlHost host) {
        super(NAME);
        page = new HtmlView(host);
        page.paintedBy(scroller);
        scroller.addClass("html-frame");
        scroller.append(page);
        inner.append(scroller);
        inner.input().presentsCursor(false);
        inner.styles().addStylesheet(LOOK);
        setFocusPolicy(FocusPolicy.CLICK_NOT_TABBABLE);
        onConnected(this::open);
        onMouseMove.connect(event -> pointer(event.getPosition().x(), event.getPosition().y(), -1, false, 0f));
        onMouseLeave.connect(event -> pointer(event.getPosition().x(), event.getPosition().y(), -1, false, 0f));
        onMouseDown.connect(event -> {
            pointer(event.getPosition().x(), event.getPosition().y(), event.getButtonId(), true, 0f);
            if (document() != null) document().input().setPointerCapture(this);
        });
        onMouseUp.connect(event -> {
            pointer(event.getPosition().x(), event.getPosition().y(), event.getButtonId(), false, 0f);
            if (document() != null && document().input().pointerCaptureTarget() == this) document().input().releasePointerCapture();
        });
        onMouseScroll.connect(event -> {
            if (pointer(event.getPosition().x(), event.getPosition().y(), -1, false, event.getScroll())) event.preventDefault();
        });
        onKeyDown.connect(event -> key(event, true));
        onKeyUp.connect(event -> key(event, false));
    }

    public HtmlView page() {
        return page;
    }

    /** What the page scrolls in. */
    public ScrollerView scroller() {
        return scroller;
    }

    public float zoom() {
        return zoom;
    }

    /** How big all of the page is: 1 is its own size. */
    public void setZoom(float zoom) {
        this.zoom = zoom;
    }

    /** The frame over the whole screen, and its window with it: an iframe's {@code allowfullscreen}. */
    private Runnable fillScreen() {
        UIDocument around = document();
        if (around == null) return () -> { };
        FullscreenHost host = CommandContext.of(this).data().get(FullscreenHost.KEY);
        Runnable monitor = FullscreenHost.fillMonitor();
        Runnable window = host == null ? null : host.fillScreen();
        setState("fullscreen", true);
        around.promote(this);
        return () -> {
            around.demote(this);
            setState("fullscreen", false);
            if (window != null) window.run();
            monitor.run();
        };
    }

    /** The page's own document. */
    public UIDocument inner() {
        return inner;
    }

    private void open() {
        UIDocument around = document();
        if (around == null) return;
        owned = inner.own(new UIDocument.Owner() {
            @Override
            public boolean isCurrent() {
                return around.isCurrent();
            }

            @Override
            public void execute(Runnable work) {
                around.execute(work);
            }

            @Override
            public boolean runHeld(Runnable work) {
                return around.runHeld(work);
            }

            @Override
            public String name() {
                return "a page's frame";
            }
        });
        around.scheduler().every(this, this::frame);
    }

    @Override
    protected void disconnected() {
        if (owned != null) owned.release();
        owned = null;
        super.disconnected();
    }

    /** The page's frame, inside the one of the document around it, at the size that one last gave this. */
    private void frame(float seconds) {
        Box box = box();
        if (box == null || box.width() <= 0f || box.height() <= 0f) return;
        follow();
        inner.styles().setZoom(box.zoom(), zoom);
        width = box.width() * box.zoom();
        height = box.height() * box.zoom();
        Runnable readings = owned == null ? null : owned.readExtracts();
        if (readings != null) readings.run();
        inner.frame(seconds, width, height);
        // Its background is placed by the page, which has moved
        if (scrolled != scroller.scrollTop()) scroller.repaint();
        scrolled = scroller.scrollTop();
        Box root = inner.box();
        long now = root == null ? -1L : root.innerRevision();
        if (now == shown) return;
        shown = now;
        repaint();
    }

    /** The scroll bars and the theme are those of the app around it. */
    private void follow() {
        List<StyleSheet> around = document().styles().getSheets();
        if (!around.equals(sheets)) {
            for (StyleSheet each : sheets) inner.styles().removeStylesheet(each);
            sheets = new ArrayList<>(around);
            inner.styles().removeStylesheet(LOOK);
            for (StyleSheet each : sheets) inner.styles().addStylesheet(each);
            inner.styles().addStylesheet(LOOK);
        }
        String theme = theme().id();
        if (!Objects.equals(theme, scroller.themeId())) scroller.setTheme(theme);
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        if (inner.box() != null) ctx.canvas().fill(0f, 0f, box.width(), box.height(), page.isDark() ? DARK_CANVAS : CANVAS);
    }

    @Override
    public UIDocument shownDocument() {
        return inner;
    }

    @Override
    public void paintDocument(CgUiPaintContext ctx, Box box) {
        if (inner.box() == null) return;
        CgCanvas canvas = ctx.canvas();
        canvas.save().clip(0f, 0f, box.width(), box.height());
        canvas.scale(1f / box.zoom(), 1f / box.zoom());
        // Its boxes keep what they draw, in the picture this one is in and not in ones of their own
        ctx.withoutRetention(() -> inner.paint(ctx));
        canvas.restore();
    }

    private boolean pointer(float x, float y, int button, boolean pressed, float wheel) {
        if (box() == null) return false;
        Vector2f at = toLocal(x, y);
        return inner.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(Math.round(at.x * box().zoom()), Math.round(at.y * box().zoom()),
                0, 0, button, pressed, wheel, System.currentTimeMillis()));
    }

    private void key(KeyboardEvent event, boolean pressed) {
        if (!inner.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event(event.getCharacter(), event.getKeyCode(), pressed,
                event.isRepeat(), event.getMillis()))) return;
        event.stopPropagation();
        event.preventDefault();
    }

    @Override
    public Cursor cursorAt(float x, float y) {
        return inner.input().currentCursor();
    }

    @Override
    @Nullable
    public CgCursorService.Image cursorImageAt(float x, float y) {
        return inner.input().currentCursorImage();
    }

    /** Paints the page's background behind all of it, however tall. */
    private final class Canvas extends ScrollerView implements DataProvider {

        /** What the page's content asks to fill the screen: the frame, which no lookup in its document reaches. */
        @Override
        @Nullable
        public Object getData(DataKey<?> key) {
            return key == FullscreenHost.KEY ? (FullscreenHost) HtmlFrame.this::fillScreen : null;
        }


        @Override
        public UIElement backgroundFrom() {
            return page.background();
        }

        @Override
        public UIElement backgroundArea() {
            return page.backgroundArea();
        }
    }
}
