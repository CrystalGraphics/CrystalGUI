package com.crystalgui.style.theme;

import static org.junit.Assert.assertEquals;

import org.junit.After;
import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code @media (prefers-color-scheme)} answers from the player's theme, and follows a change of it. */
public class MediaSchemeTest extends UiDocumentTestBase {

    private static final UiTheme DARK = TestThemes.theme("t:dark", "dark", "theme { --c: #111111; }");
    private static final UiTheme LIGHT = TestThemes.theme("t:light", "light", "theme { --c: #EEEEEE; }");

    @After
    public void reset() {
        UiThemeManager.getInstance().resetForTesting();
    }

    @Test
    public void theRulesFollowThePlayersTheme() {
        TestThemes.publish(DARK, LIGHT);
        UiThemeManager.getInstance().installInto(document.styles());
        document.styles().addStylesheet(StyleSheet.parse(
                ".c { color: #ff0000; } @media (prefers-color-scheme: light) { .c { color: #00ff00; } }"));
        UIElement card = new UIElement().addClass("c");
        document.append(card);
        frame();
        assertEquals(0xFFFF0000, colour(card));
        TestThemes.publish(LIGHT, DARK);
        frame();
        assertEquals(0xFF00FF00, colour(card));
        TestThemes.publish(DARK, LIGHT);
        frame();
        assertEquals(0xFFFF0000, colour(card));
    }

    private static int colour(UIElement element) {
        return element.computedStyle().get(StylePropertyRegistry.COLOR);
    }
}
