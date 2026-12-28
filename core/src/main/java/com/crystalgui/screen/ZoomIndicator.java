package com.crystalgui.screen;

import com.crystalgui.core.settings.UserSettings;
import com.crystalgui.desktop.app.ClientRoot;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * An application's zoom bubble, as Chrome's: the percentage, − and +, and Reset, at the top right of the window that
 * zoomed. It shows on every zoom (keys, wheel, its own buttons), stays while the pointer is over it, and fades a moment
 * after it leaves. It is the document's chrome ({@code followsPageZoom} false): the device's size at any zoom.
 */
final class ZoomIndicator {

    private static final String CLASS = "zoom-indicator";
    private static final String SHOWN = "shown";
    /** As Chrome's: long enough to reach for its buttons. */
    private static final float HOLD_SECONDS = 2.5f;

    private static final Map<UIDocument, ZoomIndicator> SHOWN_IN = Collections.synchronizedMap(new WeakHashMap<>());

    private static final String PAGE_ZOOM = "--page-zoom";

    private final UIDocument document;
    private final String app;
    // The window's chrome, not its content: at the device's scale whatever the zoom it shows, as a browser's bubble
    private final UIElement panel = new UIElement() {
        @Override
        public boolean followsPageZoom() {
            return false;
        }
    };
    private final UIText label = new UIText("");
    private boolean hovered;
    private int shows;

    private ZoomIndicator(UIDocument document, String app) {
        this.document = document;
        this.app = app;
        panel.addClass(CLASS);
        panel.addClass(WindowFrame.applicationClass(app));
        label.addClass("zoom-percent");
        label.setHitTest(false);
        panel.append(label,
                button("−", "zoom-step", () -> UiScale.zoomOut(app)),
                button("+", "zoom-step", () -> UiScale.zoomIn(app)),
                button("Reset", "zoom-reset", () -> UiScale.resetZoom(app)));
        panel.onMouseEnter.connect(event -> {
            hovered = true;
            shows++;   // the hold under way no longer hides it
        });
        panel.onMouseLeave.connect(event -> {
            hovered = false;
            hold();
        });
        panel.setHitTest(false);
    }

    // Never takes focus: the key after a click belongs to what had it
    private Button button(String text, String kind, Runnable action) {
        Button b = new Button(text);
        b.addClass(kind);
        b.setFocusPolicy(FocusPolicy.NONE);
        b.attachListener(() -> {
            action.run();
            show(document, app);
        });
        return b;
    }

    /** Shows {@code app}'s zoom now in {@code document}, and again for each change; any thread. */
    static void show(UIDocument document, String app) {
        document.execute(() -> SHOWN_IN.computeIfAbsent(document, d -> new ZoomIndicator(d, app)).update());
    }

    private void update() {
        UIElement host = host();
        if (panel.parentElement() != host) {
            UIElement was = panel.parentElement();
            if (was != null) was.remove(panel);
            host.append(panel);
        }
        label.setText(UserSettings.percent(UserSettings.current().zoom(app)));
        // The page's own measures, for a sheet to place this by: it doesn't zoom with them
        panel.setVariable(PAGE_ZOOM, String.valueOf(UserSettings.current().zoom(app)));
        panel.setState(SHOWN, true);
        panel.setHitTest(true);
        hold();
    }

    private void hold() {
        int mine = ++shows;
        if (hovered) return;
        document.scheduler().after(panel, HOLD_SECONDS, () -> {
            if (mine != shows || hovered) return;   // shown or hovered since: that decides
            panel.setState(SHOWN, false);
            panel.setHitTest(false);
        });
    }

    // Where it shows: the window that zoomed, a client its document draws; the document itself where it is drawn whole
    private UIElement host() {
        ClientRoot front = null, first = null;
        for (UIElement child : document.children()) {
            if (!(child instanceof ClientRoot client)) continue;
            if (client.isFocusWithin()) return client;
            if (first == null) first = client;
            if (front == null && client.hasState(ClientRoot.FRONT_STATE)) front = client;
        }
        if (front != null) return front;
        return first != null ? first : document;
    }
}
