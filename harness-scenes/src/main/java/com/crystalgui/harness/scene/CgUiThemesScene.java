package com.crystalgui.harness.scene;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.text.UIText;

import java.util.List;

/**
 * Themes side by side in one document: the same panel in the player's theme, in Crystal Light, and in Crystal Light
 * with Crystal Dark inside it. Each has a button, a checkbox, an icon that has two drawings, and a colour of the app's
 * own that no theme changes.
 *
 * <p>Captures {@code start}, then {@code swapped} once each themed panel is in the other theme. T swaps them again.</p>
 */
public class CgUiThemesScene extends UiDocumentScene {

    private static final String DARK = "crystalgui:crystal-dark", LIGHT = "crystalgui:crystal-light";

    private static final String STYLES = """
            * { box-sizing: border-box; }
            :root { --mine: #C9A15A; }
            .columns { color: #FFFFFF; display: flex; flex-direction: row; gap: 16px; padding: 16px; }
            .panel { display: flex; flex-direction: column; width: 260px; padding: 14px; gap: 10px; background-color: var(--surface-panel); }
            .panel text { color: var(--fg); }
            .mine { height: 12px; background-color: var(--mine); }
            .file { width: 32px; height: 32px; overlay: icon("crystalgui:files/java"); }
            """;

    private UIElement first, second, inside;

    @Override
    protected String theme() {
        return DARK;
    }

    @Override
    protected void style(StyleEngine styles) {
        styles.addStylesheet(StyleSheet.parse(STYLES, "the themes scene"));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        UIElement columns = new UIElement().addClass("columns");
        columns.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        columns.append(panel("The player's theme"));
        first = panel("Crystal Light").setTheme(LIGHT);
        columns.append(first);
        second = panel("Crystal Light, around").setTheme(LIGHT);
        inside = panel("Crystal Dark, inside").setTheme(DARK);
        second.append(inside);
        columns.append(second);
        return columns;
    }

    private static UIElement panel(String title) {
        UIElement panel = new UIElement().addClass("panel");
        panel.append(new UIText(title));
        panel.append(new Button("A button"));
        panel.append(new Checkbox());
        panel.append(new UIElement().addClass("file"));
        panel.append(new UIElement().addClass("mine"));
        return panel;
    }

    private void swap() {
        for (UIElement panel : List.of(first, second, inside)) panel.setTheme(DARK.equals(panel.themeId()) ? LIGHT : DARK);
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        long n = frame.getFrameNumber();
        if (n == 60) ctx.getArtifactService().requestCapture("start");
        if (n == 70) inDocument(this::swap);
        if (n == 120) ctx.getArtifactService().requestCapture("swapped");
        if (n == 130 && Boolean.getBoolean("crystalgui.harness.themes.exit")) finish();
    }

    @Override
    protected boolean key(CgSystemInput.Keyboard.Event event) {
        if (!event.pressed() || event.repeat() || event.key() != CgKeyCodes.KEY_T) return false;
        swap();
        return true;
    }
}
