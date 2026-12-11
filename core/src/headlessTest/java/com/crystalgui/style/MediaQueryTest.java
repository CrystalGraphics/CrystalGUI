package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.MediaQuery;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code @media} against the document's size, restyling as it changes. */
public class MediaQueryTest {

    @Test
    public void queries() {
        assertTrue(MediaQuery.holds("(min-width: 400px)", 400, 300));
        assertFalse(MediaQuery.holds("(min-width: 401px)", 400, 300));
        assertTrue(MediaQuery.holds("screen and (max-height: 300px) and (orientation: landscape)", 400, 300));
        assertTrue(MediaQuery.holds("(max-width: 100px), (min-height: 200px)", 400, 300));
        assertTrue(MediaQuery.holds("not (max-width: 100px)", 400, 300));
        assertFalse(MediaQuery.holds("(min-width: 100px)\n(min-width: 500px)", 400, 300));
        assertFalse(MediaQuery.holds("(unheard-of: yes)", 400, 300));
    }

    @Test
    public void theScreenFeaturesChromiumHasAnswerForAScreenLikeThisOne() {
        assertTrue(MediaQuery.holds("(color)", 400, 300));
        assertTrue(MediaQuery.holds("(min-color: 8) and (max-color: 8)", 400, 300));
        assertTrue(MediaQuery.holds("(color >= 8)", 400, 300));
        assertFalse(MediaQuery.holds("(monochrome)", 400, 300));
        assertTrue(MediaQuery.holds("(monochrome: 0)", 400, 300));
        assertFalse(MediaQuery.holds("(color-index)", 400, 300));
        assertFalse(MediaQuery.holds("(grid)", 400, 300));
        assertTrue(MediaQuery.holds("(min-device-width: 400px) and (max-device-height: 300px)", 400, 300));
        assertTrue(MediaQuery.holds("(device-aspect-ratio: 4/3)", 400, 300));
        assertTrue(MediaQuery.holds("(scan: progressive)", 400, 300));
        assertTrue(MediaQuery.holds("(display-mode: standalone)", 400, 300));
        assertTrue(MediaQuery.holds("(display-state: normal)", 400, 300));
        assertTrue(MediaQuery.holds("(navigation-controls: none)", 400, 300));
        assertTrue(MediaQuery.holds("(device-posture: continuous)", 400, 300));
        assertTrue(MediaQuery.holds("(horizontal-viewport-segments: 1) and (vertical-viewport-segments: 1)", 400, 300));
        assertTrue(MediaQuery.holds("(prefers-bold-text: no-preference)", 400, 300));
        assertFalse(MediaQuery.holds("(prefers-bold-text: bold)", 400, 300));
        assertFalse(MediaQuery.holds("(video-dynamic-range: high)", 400, 300));
    }

    @Test
    public void aResizeRestyles() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".c { width: 10px; height: 5px; align-self: flex-start; }"
                + " @media (min-width: 500px) { .c { width: 30px; } @media (min-height: 500px) { .c { height: 9px; } } }"));
        UIElement card = new UIElement().addClass("c");
        document.append(card);
        document.update(300f, 300f);
        assertEquals(10f, card.box().width(), 0.5f);
        document.update(600f, 300f);
        assertEquals(30f, card.box().width(), 0.5f);
        assertEquals(5f, card.box().height(), 0.5f);
        document.update(600f, 600f);
        assertEquals(9f, card.box().height(), 0.5f);
        document.update(300f, 300f);
        assertEquals(10f, card.box().width(), 0.5f);
    }

    /** Queries are in CSS pixels: at a UI scale of 2, a 600-pixel window is 300 wide to the sheet. */
    @Test
    public void theSizeIsReadInCssPixels() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".c { width: 10px; height: 5px; align-self: flex-start; }"
                + " @media (max-width: 400px) { .c { width: 20px; } }"));
        UIElement card = new UIElement().addClass("c");
        document.append(card);
        document.update(600f, 600f);
        assertEquals(10f, card.box().width(), 0.5f);
        document.styles().setZoom(2f, 1f);
        document.update(600f, 600f);
        assertEquals(20f, card.box().width(), 0.5f);
    }

    @Test
    public void resolutionAndColourScheme() {
        MediaQuery.Screen sharpLight = new MediaQuery.Screen(400, 300, 2f, false);
        assertTrue(MediaQuery.holds("(min-resolution: 2x) and (prefers-color-scheme: light)", sharpLight));
        assertTrue(MediaQuery.holds("(resolution: 192dpi)", sharpLight));
        assertFalse(MediaQuery.holds("(max-resolution: 1.5dppx)", sharpLight));
        assertFalse(MediaQuery.holds("(prefers-color-scheme: dark)", sharpLight));
        assertTrue(MediaQuery.holds("(prefers-color-scheme: dark)", 400, 300));
    }

    /** The scale a document is shown at is its resolution. */
    @Test
    public void theUiScaleIsTheResolution() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(
                ".c { align-self: flex-start; width: 10px; height: 4px; } @media (min-resolution: 2x) { .c { width: 30px; } }"));
        UIElement card = new UIElement().addClass("c");
        document.append(card);
        document.update(600f, 400f);
        assertEquals(10f, card.box().width(), 0.5f);
        document.styles().setZoom(2f, 1f);
        document.update(600f, 400f);
        assertEquals(30f, card.box().width(), 0.5f);
    }

    /** {@code @media} written inside a rule: its declarations are the rule's, and its nested rules are under it too. */
    @Test
    public void mediaInsideARule() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".c { align-self: flex-start; width: 10px; height: 4px;"
                + " @media (max-width: 300px) { width: 20px; &.tall { height: 8px; } } margin-left: 3px; }"));
        UIElement card = new UIElement().addClass("c").addClass("tall");
        document.append(card);
        document.update(600f, 400f);
        assertEquals(10f, card.box().width(), 0.5f);
        assertEquals(4f, card.box().height(), 0.5f);
        assertEquals(3f, card.box().x(), 0.5f);
        document.update(200f, 400f);
        assertEquals(20f, card.box().width(), 0.5f);
        assertEquals(8f, card.box().height(), 0.5f);
    }
    @Test
    public void rangesJoinersAndWhatAGameScreenAlwaysAnswers() {
        for (String yes : new String[] {"(width >= 400px)", "(300px < width <= 800px)", "(800px >= width)",
                "(width < 100px) or (height > 100px)", "((width = 800px) and (not (hover: none)))",
                "(min-aspect-ratio: 4/3)", "(hover)", "(pointer: fine)", "not print"}) {
            assertTrue(yes, com.crystalgui.style.sheet.MediaQuery.holds(yes, 800f, 450f));
        }
        for (String no : new String[] {"(width > 800px)", "(900px < width)", "(hover: none)", "(prefers-contrast)",
                "(width >= 1px) and (height >= 1px) or (hover)", "print", "(nonsense: 1)"}) {
            assertFalse(no, com.crystalgui.style.sheet.MediaQuery.holds(no, 800f, 450f));
        }
    }


    /** Media Queries 5's {@code @custom-media}: a query named once, asked as {@code (--name)}. */
    @Test
    public void aCustomMediaQueryIsAskedByItsName() {
        StyleSheet.parse("@custom-media --narrow (max-width: 600px);\n"
                + "@custom-media --narrow-or-tall (--narrow) or (min-height: 900px);\n"
                + "@custom-media --never false;\n@custom-media --always true;\n"
                + "@custom-media --self (--self);", "test:custom-media");
        assertTrue(MediaQuery.holds("(--narrow)", 400, 300));
        assertFalse(MediaQuery.holds("(--narrow)", 800, 300));
        assertTrue("a name inside a name", MediaQuery.holds("(--narrow-or-tall)", 400, 300));
        assertFalse(MediaQuery.holds("(--narrow-or-tall)", 800, 300));
        assertTrue(MediaQuery.holds("(--narrow-or-tall)", 800, 1000));
        assertFalse(MediaQuery.holds("(--never)", 400, 300));
        assertTrue(MediaQuery.holds("(--always)", 400, 300));
        assertTrue(MediaQuery.holds("not (--never)", 400, 300));
        assertFalse("a name nothing declares", MediaQuery.holds("(--unheard-of)", 400, 300));
        assertFalse("a name asking itself", MediaQuery.holds("(--self)", 400, 300));
    }
}
