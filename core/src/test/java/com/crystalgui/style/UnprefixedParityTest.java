package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.AcceptedProperties;
import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.property.visual.column.ColumnBreak;
import com.crystalgui.style.property.visual.text.CjkValues;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** Chromium's unprefixed properties that this engine lacked: read, and acted on where the engine has the thing. */
public class UnprefixedParityTest extends UiDocumentTestBase {

    private UIElement styled(String css) {
        document.styles().addStylesheet(StyleSheet.parse(css));
        UIElement element = new UIElement().addClass("a");
        document.append(element);
        frame();
        return element;
    }

    @Test
    public void clipIsARectThatClipsAndAutoIsNone() {
        UIElement a = styled(".a { clip: rect(1px, 20px, 10px, 2px); } .b { clip: auto; }");
        ClipPath clip = a.getStyle().getComputed(StylePropertyRegistry.CLIP_PATH);
        assertNotNull(clip);
        assertEquals(ClipPath.Reading.RECT, clip.reading());
        assertEquals(1f, clip.top().value, 0f);
        assertEquals(2f, clip.left().value, 0f);
        UIElement b = new UIElement().addClass("b");
        document.append(b);
        frame();
        assertEquals(ClipPath.NONE, b.getStyle().computed().get(StylePropertyRegistry.CLIP_PATH));
    }

    @Test
    public void textSpacingSetsTheTwoLonghandsInEitherOrder() {
        UIElement a = styled(".a { text-spacing: space-first ideograph-alpha; }");
        assertEquals(CjkValues.SpacingTrim.SPACE_FIRST, a.getStyle().getComputed(StylePropertyRegistry.TEXT_SPACING_TRIM));
        assertEquals(new CjkValues.Autospace(true, false), a.getStyle().getComputed(StylePropertyRegistry.TEXT_AUTOSPACE));
        document.styles().addStylesheet(StyleSheet.parse(".n { text-spacing: none; } .r { text-spacing: no-autospace trim-start; }"));
        UIElement none = new UIElement().addClass("n"), reversed = new UIElement().addClass("r");
        document.append(none);
        document.append(reversed);
        frame();
        assertEquals(CjkValues.SpacingTrim.SPACE_ALL, none.getStyle().getComputed(StylePropertyRegistry.TEXT_SPACING_TRIM));
        assertEquals(CjkValues.Autospace.NONE, none.getStyle().getComputed(StylePropertyRegistry.TEXT_AUTOSPACE));
        assertEquals(CjkValues.SpacingTrim.TRIM_START, reversed.getStyle().getComputed(StylePropertyRegistry.TEXT_SPACING_TRIM));
    }

    @Test
    public void thePageBreakNamesAreTheBreakProperties() {
        UIElement a = styled(".a { page-break-before: always; page-break-after: avoid; page-break-inside: avoid; }");
        assertEquals(ColumnBreak.ALWAYS, a.getStyle().getComputed(StylePropertyRegistry.BREAK_BEFORE));
        assertEquals(ColumnBreak.AVOID, a.getStyle().getComputed(StylePropertyRegistry.BREAK_AFTER));
    }

    @Test
    public void theAcceptedPropertiesKeepChromiumsKeywords() {
        UIElement a = styled(".a { speak: spell-out; color-rendering: optimizequality; buffered-rendering: static;"
                + " overscroll-container-type: overlay; animation-navigation-behavior: continuous; app-region: no-drag;"
                + " continue: -webkit-legacy; block-ellipsis: ellipsis; image-animation: paused; }");
        var c = a.getStyle();
        assertEquals(AcceptedProperties.Speak.SPELL_OUT, c.getComputed(AcceptedProperties.SPEAK));
        assertEquals(AcceptedProperties.ColorRendering.OPTIMIZEQUALITY, c.getComputed(AcceptedProperties.COLOR_RENDERING));
        assertEquals(AcceptedProperties.Rendering.STATIC, c.getComputed(AcceptedProperties.BUFFERED_RENDERING));
        assertEquals(AcceptedProperties.OverscrollContainerType.OVERLAY, c.getComputed(AcceptedProperties.OVERSCROLL_CONTAINER_TYPE));
        assertEquals(AcceptedProperties.NavigationBehavior.CONTINUOUS, c.getComputed(AcceptedProperties.ANIMATION_NAVIGATION_BEHAVIOR));
        assertEquals(AcceptedProperties.AppRegion.NO_DRAG, c.getComputed(AcceptedProperties.APP_REGION));
        assertEquals(AcceptedProperties.Continue.WEBKIT_LEGACY, c.getComputed(AcceptedProperties.CONTINUE));
        assertEquals(AcceptedProperties.BlockEllipsis.ELLIPSIS, c.getComputed(AcceptedProperties.BLOCK_ELLIPSIS));
        assertEquals(AcceptedProperties.ImageAnimation.PAUSED, c.getComputed(AcceptedProperties.IMAGE_ANIMATION));
    }

    @Test
    public void aKeywordChromiumRefusesIsRefused() {
        UIElement a = styled(".a { speak: loudly; }");
        assertNull(a.getStyle().getComputed(AcceptedProperties.SPEAK));
    }

    @Test
    public void theRootFontUnitsAreFractionsOfTheRootsSize() {
        assertEquals("20.0px 14.0px 20.0px 10.0px",
                com.crystalgui.style.property.ViewportValue.inPixels("2rch 1rcap 1ric 1rex", 800f, 600f, 20f));
    }
}
