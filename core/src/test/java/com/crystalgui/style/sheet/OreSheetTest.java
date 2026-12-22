package com.crystalgui.style.sheet;

import com.crystalgui.style.PseudoClasses;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElementRegistry;
import com.crystalgui.widget.control.Button;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

/** What {@code crystalgui:ore} leaves alone: an app's own rules, and the small buttons whose look is Crystal's. */
public class OreSheetTest {

    private static Object hovered(String className, StyleProperty<?> property, String... sheets) {
        UIElementRegistry.bootstrap();
        UIDocument document = new UIDocument().markFrameThread();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        for (String each : sheets) {
            document.styles().addStylesheet(each.indexOf('{') < 0 ? StyleSheetRegistry.of(each)
                    : StyleSheet.parse(each, "test"));
        }
        Button button = new Button("Close");
        button.addClass(className);
        document.append(button);
        button.forceState(PseudoClasses.HOVER, true);
        document.update(800f, 600f);
        return button.getStyle().getSettled(property);
    }

    @Test
    public void anAppsOwnRuleWinsOverOresStates() {
        String own = ".accept { background: #336699; }";
        Object alone = hovered("accept", StylePropertyRegistry.BACKGROUND_COLOR, own);
        assertEquals(alone, hovered("accept", StylePropertyRegistry.BACKGROUND_COLOR, "crystalgui:ore", own));
        assertEquals("wherever its sheet comes", alone,
                hovered("accept", StylePropertyRegistry.BACKGROUND_COLOR, own, "crystalgui:ore"));
    }

    @Test
    public void aWindowsButtonsKeepTheirBuiltInLook() {
        for (StyleProperty<?> property : new StyleProperty<?>[]{StylePropertyRegistry.BACKGROUND_IMAGE,
                StylePropertyRegistry.BACKGROUND_COLOR, LayoutProperties.PADDING_BOTTOM}) {
            assertEquals(property.name, hovered("window-close", property), hovered("window-close", property, "crystalgui:ore"));
        }
        assertNotEquals("Ore still draws the rest", hovered("accept", StylePropertyRegistry.BACKGROUND_IMAGE),
                hovered("accept", StylePropertyRegistry.BACKGROUND_IMAGE, "crystalgui:ore"));
    }
}
