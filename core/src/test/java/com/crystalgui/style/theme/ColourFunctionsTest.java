package com.crystalgui.style.theme;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** CSS Color 4 and 5's functions in a stylesheet: in a longhand, a shorthand and a variable, and light-dark() by theme. */
public class ColourFunctionsTest extends UiDocumentTestBase {

    private static final UiTheme DARK = TestThemes.theme("t:dark", "dark", "theme { --ink: #111111; }");
    private static final UiTheme LIGHT = TestThemes.theme("t:light", "light", "theme { --ink: #EEEEEE; }");

    private final UIElement outer = new UIElement().addClass("outer");
    private final UIElement leaf = new UIElement().addClass("leaf");

    @Before
    public void build() {
        TestThemes.publish(DARK, LIGHT);
        outer.append(leaf);
        document.append(outer);
        UiThemeManager.getInstance().installInto(document.styles());
    }

    @After
    public void reset() {
        UiThemeManager.getInstance().resetForTesting();
    }

    private void styled(String css) {
        document.styles().addStylesheet(StyleSheet.parse(css));
        document.calculateStyle(0f);
    }

    private static int colour(UIElement element) {
        return element.computedStyle().get(StylePropertyRegistry.COLOR);
    }

    @Test
    public void functionsWorkInLonghandsShorthandsAndVariables() {
        styled(".leaf { color: color-mix(in srgb, red, blue); border: 2px solid hwb(120 0% 50%);"
                + " background-color: var(--mix, oklch(from #ff0000 l c h)); }");
        assertEquals(0xFF800080, colour(leaf));
        assertEquals(0xFF008000, leaf.computedStyle().get(StylePropertyRegistry.BORDER_TOP_COLOR).literalArgb());
        assertEquals(0xFFFF0000, (int) leaf.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
    }

    @Test
    public void backdropTintTakesAColourWithSpaces() {
        styled(".leaf { backdrop-filter: blur(4px) tint(color-mix(in srgb, red, blue)); }");
        assertEquals(0xFF800080, leaf.computedStyle().get(StylePropertyRegistry.BACKDROP_FILTER).tint());
    }

    @Test
    public void lightDarkFollowsTheTheme() {
        styled(".leaf { color: light-dark(#ff0000, var(--ink)); }");
        outer.setTheme("t:light");
        document.calculateStyle(0f);
        assertEquals("light: the first", 0xFFFF0000, colour(leaf));

        outer.setTheme("t:dark");
        document.calculateStyle(0f);
        assertEquals("dark: the second, its var() from the dark theme", 0xFF111111, colour(leaf));
    }

    @Test
    public void lightDarkInsideAVariableAndAMix() {
        styled(".outer { --edge: light-dark(white, black); }"
                + ".leaf { color: color-mix(in srgb, var(--edge) 50%, light-dark(white, black)); }");
        outer.setTheme("t:light");
        document.calculateStyle(0f);
        assertEquals(0xFFFFFFFF, colour(leaf));
        outer.setTheme("t:dark");
        document.calculateStyle(0f);
        assertEquals(0xFF000000, colour(leaf));
    }
}
