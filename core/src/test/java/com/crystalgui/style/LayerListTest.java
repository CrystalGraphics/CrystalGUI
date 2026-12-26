package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.BackgroundAttachment;
import com.crystalgui.style.property.visual.BackgroundRepeat;
import com.crystalgui.style.property.visual.BoxOrigin;
import com.crystalgui.style.property.visual.DrawableAlign;
import com.crystalgui.style.property.visual.DrawableFit;
import com.crystalgui.style.property.visual.MaskMode;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** One value for each background and mask layer, from a stylesheet. */
public class LayerListTest extends UiDocumentTestBase {

    private UIElement styled(String css) {
        document.styles().addStylesheet(StyleSheet.parse(".a { " + css + " }"));
        UIElement a = new UIElement().addClass("a");
        document.append(a);
        document.update(400, 300);
        return a;
    }

    private static <T> T of(UIElement element, StyleProperty<T> property) {
        return element.computedStyle().get(property);
    }

    @Test
    public void eachLayerReadsItsOwnAndAShorterListRepeats() {
        UIElement a = styled("background-repeat: no-repeat, round space; background-size: contain, 4px;");
        assertEquals(BackgroundRepeat.NO_REPEAT, of(a, StylePropertyRegistry.BACKGROUND_REPEAT).at(0));
        assertEquals(BackgroundRepeat.NO_REPEAT, of(a, StylePropertyRegistry.BACKGROUND_REPEAT).at(2));
        assertEquals("round space", of(a, StylePropertyRegistry.BACKGROUND_REPEAT).at(1).toString());
        assertEquals(DrawableFit.CONTAIN, of(a, StylePropertyRegistry.BACKGROUND_SIZE).at(0));
    }

    @Test
    public void positionIsTwoPropertiesAndOneCanBeSetAlone() {
        UIElement a = styled("background-position: left 4px top 30%, center; background-position-y: bottom 2px;");
        assertEquals(new DrawableAlign.Axis(0f, 4f), of(a, StylePropertyRegistry.BACKGROUND_POSITION_X).at(0));
        assertEquals(new DrawableAlign.Axis(0.5f, 0f), of(a, StylePropertyRegistry.BACKGROUND_POSITION_X).at(1));
        assertEquals(new DrawableAlign.Axis(1f, -2f), of(a, StylePropertyRegistry.BACKGROUND_POSITION_Y).at(1));
    }

    @Test
    public void theShorthandsKeepLayersApart() {
        UIElement a = styled("background: url(a.png) local content-box, url(b.png) no-repeat, red;"
                + " mask: url(a.png) luminance, url(b.png);");
        assertEquals(BackgroundAttachment.LOCAL, of(a, StylePropertyRegistry.BACKGROUND_ATTACHMENT).at(0));
        assertEquals(BackgroundAttachment.SCROLL, of(a, StylePropertyRegistry.BACKGROUND_ATTACHMENT).at(1));
        assertEquals(BoxOrigin.CONTENT_BOX, of(a, StylePropertyRegistry.BACKGROUND_CLIP).at(0));
        assertEquals(BoxOrigin.BORDER_BOX, of(a, StylePropertyRegistry.BACKGROUND_CLIP).at(1));
        assertEquals(MaskMode.LUMINANCE, of(a, StylePropertyRegistry.MASK_MODE).at(0));
        assertEquals(MaskMode.MATCH_SOURCE, of(a, StylePropertyRegistry.MASK_MODE).at(1));
    }

    @Test
    public void aValueOfTheListThatIsNotOneRefusesTheDeclaration() {
        UIElement a = styled("mask-position: left; mask-position: top, right top 5px;");
        assertEquals(DrawableAlign.LEFT, of(a, StylePropertyRegistry.MASK_POSITION).at(0));
    }
}
