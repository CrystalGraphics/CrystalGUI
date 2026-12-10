package com.crystalgui.style.theme;

import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.image.ImageValue;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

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
    public void colorFunctionWorksWhereverAColourIsRead() {
        styled(".leaf { color: color(srgb 1 0 0); border: 2px solid color(srgb 0 1 0);"
                + " background: color(srgb 0 0 1); box-shadow: 0 0 4px color(srgb 1 0 0 / 50%);"
                + " text-shadow: 1px 1px color(srgb 0 1 0); stroke: color(srgb 0 0 1);"
                + " outline: 1px solid color(srgb 1 1 0); fill: color(srgb 0 1 1);"
                + " background-image: linear-gradient(color(srgb 1 0 0), color(display-p3 0 0 1) 80%); }");
        ComputedStyle style = leaf.computedStyle();
        assertEquals(0xFFFF0000, colour(leaf));
        assertEquals(0xFF00FF00, style.get(StylePropertyRegistry.BORDER_TOP_COLOR).literalArgb());
        assertEquals(0xFF0000FF, (int) style.get(StylePropertyRegistry.BACKGROUND_COLOR));
        assertEquals(0xFFFFFF00, style.get(StylePropertyRegistry.OUTLINE_COLOR).literalArgb());
        assertEquals(0xFF00FFFF, style.get(StylePropertyRegistry.FILL_COLOR).literalArgb());
        assertEquals(0xFF0000FF, style.get(StylePropertyRegistry.STROKE_COLOR).colors().get(0).literalArgb());
        assertEquals(0x80FF0000, style.get(StylePropertyRegistry.BOX_SHADOW).get(0).color().literalArgb());
        assertTrue(style.get(StylePropertyRegistry.BACKGROUND_IMAGE) instanceof CgUiImage.Gradient);
        // A colour written where an image goes
        assertNotNull(ImageValue.parse("color(srgb 1 0 0)"));
        assertNotNull(ImageValue.parse("oklch(70% 0.1 250)"));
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
