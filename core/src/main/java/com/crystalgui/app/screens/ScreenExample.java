package com.crystalgui.app.screens;

import com.crystalgraphics.platform.input.CgKeyBindings;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.Presentation;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/**
 * The smallest application shown as a game screen: a panel over the game, with no desktop. The same application opens
 * in a window from the launcher; only its frame differs.
 *
 * <pre>{@code
 * ScreenExample.declareKey();          // once, at client start: "Screen example" in the game's controls
 * ScreenExample.KIND.open().show();    // as a screen, which is how it presents
 * }</pre>
 *
 * <p>Escape and the Close button close it; the game runs behind. Copy it to start a screen of your own.</p>
 */
public final class ScreenExample {

    public static final String ID = "crystalgui:screen-example";

    private static final String PANEL = "screen-example";

    /** Parsed at the first open: {@link #declareKey} runs at client start, and a parse loads the whole style system. */
    private static final class Sheet {
        static final StyleSheet RULES = StyleSheet.parse("." + PANEL + " { width: 640px; padding: 32px; gap: 16px;"
                + " background-color: var(--window-bg); outline: 2px var(--accent) solid; }");
    }

    public static final ApplicationKind KIND = ApplicationKind.define(ID).title("Screen Example").startFolder("Examples")
            .keywords("screen", "game", "example")
            .presents(Presentation.SCREEN)
            .content(ScreenExample::panel)
            .build();

    private ScreenExample() {
    }

    private static UIElement panel(AppContext app) {
        UIElement panel = new UIElement();
        panel.addClass(PANEL);
        // ITS SHEET WHILE IT IS SHOWN, in whichever document it is in.
        panel.whileConnected(() -> {
            StyleEngine styles = panel.document().styles();
            styles.addStylesheet(Sheet.RULES);
            return () -> styles.removeStylesheet(Sheet.RULES);
        });
        Button close = new Button("Close");
        close.onPressed.connect(app::close);
        panel.append(new UIText("Screen example"),
                new UIText("A screen of the game with no desktop. Escape closes it, and the game keeps running."),
                close);
        return panel;
    }

    /** Lists the example in the game's controls, unbound until the player binds it. Client start. */
    public static void declareKey() {
        CgKeyBindings.declare(ID, CgKeyCodes.KEY_NONE, "crystalgui:keys", () -> KIND.open().show());
    }
}
