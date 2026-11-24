package com.crystalgui.screen;

import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.core.settings.Preferences;
import com.crystalgui.desktop.app.ClientRoot;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.property.visual.transform.Transform;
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
 * after it leaves. It keeps the desktop's size whatever the zoom it shows.
 */
final class ZoomIndicator {

    private static final StyleSheet SHEET = StyleSheet.parse("""
            .__zoom-indicator__ {
                position: absolute; top: 8px; right: 12px; z-index: 1000;
                flex-direction: row; align-items: center; gap: 2px;
                padding: 8px 10px 8px 18px; border-radius: 12px;
                background-color: var(--surface-overlay, #2B2C2F);
                border: 1px var(--border-base, #46484C);
                transform-origin: 100% 0%;
                opacity: 0; transition: opacity 0.2s;
            }
            .__zoom-indicator__.__shown__ { opacity: 1; }
            .__zoom-indicator__ .__zoom-percent__ {
                min-width: 56px; font-size: 13px; color: var(--fg, #E3E3E3); white-space: nowrap;
            }
            .__zoom-indicator__ button.__zoom-step__ {
                width: 32px; height: 32px; min-height: 0px; padding: 0px;
                justify-content: center; align-items: center;
                font-size: 20px; color: var(--fg, #E3E3E3);
                background: #00000000; border-radius: 16px;
                transition: background-color 0.12s;
            }
            .__zoom-indicator__ button.__zoom-step__:hover { background: #FFFFFF1A; }
            .__zoom-indicator__ button.__zoom-reset__ {
                min-height: 0px; padding: 7px 18px; margin-left: 10px;
                font-size: 13px; color: var(--accent-fg, #A8C7FA);
                background: #00000000; border-radius: 999px;
                border: 1px var(--accent-fg, #A8C7FA);
                transition: background-color 0.12s;
            }
            .__zoom-indicator__ button.__zoom-reset__:hover { background: #A8C7FA1F; }
            """);

    private static final String CLASS = "__zoom-indicator__";
    private static final String SHOWN = "__shown__";
    /** As Chrome's: long enough to reach for its buttons. */
    private static final float HOLD_SECONDS = 2.5f;

    private static final Map<UIDocument, ZoomIndicator> SHOWN_IN = Collections.synchronizedMap(new WeakHashMap<>());

    private final UIDocument document;
    private final String app;
    private final UIElement panel = new UIElement();
    private final UIText label = new UIText("");
    private boolean hovered;
    private int shows;

    private ZoomIndicator(UIDocument document, String app) {
        this.document = document;
        this.app = app;
        document.styles().addStylesheet(SHEET);
        panel.addClass(CLASS);
        label.addClass("__zoom-percent__");
        label.setHitTest(false);
        panel.append(label,
                button("−", "__zoom-step__", () -> UiScale.zoomOut(app)),
                button("+", "__zoom-step__", () -> UiScale.zoomIn(app)),
                button("Reset", "__zoom-reset__", () -> UiScale.resetZoom(app)));
        panel.onMouseEnter.attachListener((el, event) -> {
            hovered = true;
            shows++;   // the hold under way no longer hides it
        }, false, true);
        panel.onMouseLeave.attachListener((el, event) -> {
            hovered = false;
            hold();
        }, false, true);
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
        float zoom = UiScale.of(app) / UiScale.desktop();
        label.setText(Preferences.percent(Preferences.current().zoom(app)));
        // The desktop's size at any zoom: the bubble is the window's chrome, not its content
        panel.generalStyle(g -> g.transform(Transform.scale(1f / zoom)));
        panel.addClass(SHOWN);
        panel.setHitTest(true);
        hold();
    }

    private void hold() {
        int mine = ++shows;
        if (hovered) return;
        document.animation().start(HOLD_SECONDS, CgEasings.LINEAR, progress -> { }, () -> {
            if (mine != shows || hovered) return;   // shown or hovered since: that decides
            panel.removeClass(SHOWN);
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
            if (front == null && client.hasClass("__client-front__")) front = client;
        }
        if (front != null) return front;
        return first != null ? first : document;
    }
}
