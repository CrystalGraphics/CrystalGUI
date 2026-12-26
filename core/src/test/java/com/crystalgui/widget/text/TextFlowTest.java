package com.crystalgui.widget.text;

import com.crystalgraphics.api.text.CgShapedParagraph;
import com.crystalgraphics.api.text.CgShapedRun;
import com.crystalgraphics.api.text.CgTextDecorationRect;
import com.crystalgraphics.api.text.CgTextLayout;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.Attribute;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** CSS {@code text-align: justify}, {@code text-align-last}, {@code text-indent}, {@code tab-size} and clamping. */
public class TextFlowTest extends UiDocumentTestBase {

    private static final float WIDTH = 200f;
    private static final String STORY = "the old wolves came down from the northern hills at night to drink";

    private StyleSheet sheet;
    private UIText text;

    @Test
    public void justifiedLinesReachBothEdgesAndTheLastDoesNot() {
        CgTextLayout plain = laid(STORY, "");
        assertTrue("it wraps", plain.lines().size() > 2);
        CgTextLayout justified = laid(STORY, "text-align: justify;");
        List<List<CgShapedRun>> lines = justified.lines();
        for (int i = 0; i < lines.size() - 1; i++) assertEquals("line " + i, WIDTH, inked(justified, i), 0.5f);
        int last = lines.size() - 1;
        assertEquals(inked(plain, last), inked(justified, last), 0.5f);
        CgTextLayout all = laid(STORY, "text-align: justify-all;");
        assertEquals(WIDTH, inked(all, last), 0.5f);
        CgTextLayout none = laid(STORY, "text-align: justify; text-justify: none;");
        assertEquals(inked(plain, 0), inked(none, 0), 0.5f);
    }

    @Test
    public void theLastLineIsAlignedOnItsOwn() {
        CgTextLayout plain = laid(STORY, "");
        int last = plain.lines().size() - 1;
        CgTextLayout ended = laid(STORY, "text-align-last: right;");
        assertEquals(WIDTH - inked(plain, last), start(ended, last), 0.5f);
        assertEquals(0f, start(ended, 0), 0.5f);
    }

    @Test
    public void indentGoesOnTheLinesAsked() {
        CgTextLayout plain = laid(STORY + "\n" + STORY, "");
        CgTextLayout first = laid(STORY + "\n" + STORY, "text-indent: 30px;");
        assertEquals(30f, start(first, 0), 0.5f);
        assertEquals(0f, start(first, 1), 0.5f);
        assertTrue("it takes room", first.lines().size() >= plain.lines().size());
        // An em is the text's own size, 16px here
        assertEquals(32f, start(laid(STORY, "text-indent: 2em;"), 0), 0.5f);
        assertEquals(32f, start(laid("\tx", "tab-size: 2em;"), 0), 0.5f);
        assertEquals(24f, start(laid(STORY, "text-indent: calc(1em + 8px);"), 0), 0.5f);
        CgTextLayout hanging = laid(STORY, "text-indent: 15% hanging;");
        assertEquals(0f, start(hanging, 0), 0.5f);
        assertEquals(30f, start(hanging, 1), 0.5f);
        CgTextLayout each = laid("a\nb", "text-indent: 30px each-line;");
        assertEquals(30f, start(each, 1), 0.5f);
    }

    @Test
    public void tabsStopWhereTabSizeSays() {
        assertEquals(50f, start(laid("\tx", "tab-size: 50px;"), 0), 0.5f);
        float one = start(laid("\tx", "tab-size: 1;"), 0), four = start(laid("\tx", "tab-size: 4;"), 0);
        assertTrue(one > 0f);
        assertEquals(one * 4f, four, 0.5f);
        // Styled text takes the other shaping path
        assertEquals(50f, start(laid("\tx", "tab-size: 50px; font-weight: bold;"), 0), 0.5f);
    }

    @Test
    public void maxLinesCutsAndTheMarkersAreYours() {
        assertEquals(2, laid(STORY, "max-lines: 2;").lines().size());
        CgTextLayout clamped = laid(STORY, "line-clamp: 2 \"~more\";");
        assertEquals(2, clamped.lines().size());
        laid(STORY, "white-space: nowrap; overflow: hidden; text-overflow: \"~\";");
        assertTrue(text.displayedText(), text.displayedText().endsWith("~"));
    }

    @Test
    public void hyphensDivideWhereAsked() {
        String word = "representation representation representation";
        float narrow = 90f;
        // No language: nothing to divide by
        assertEquals(0, hyphensIn(laid(word, "hyphens: auto;", "", narrow)));
        assertTrue(hyphensIn(laid(word, "hyphens: auto;", "en", narrow)) > 0);
        assertTrue(hyphensIn(laid(word, "hyphens: auto;", "en-GB", narrow)) > 0);
        assertEquals(0, hyphensIn(laid(word, "hyphens: manual;", "en", narrow)));
        assertEquals(0, hyphensIn(laid(word, "hyphens: auto; hyphenate-limit-chars: 20;", "en", narrow)));
        // A soft hyphen divides unless told not to
        String soft = "represen\u00adtation represen\u00adtation";
        assertTrue(hyphensIn(laid(soft, "", "", narrow)) > 0);
        assertEquals(0, hyphensIn(laid(soft, "hyphens: none;", "", narrow)));
        // An empty mark divides with nothing drawn
        CgTextLayout bare = laid(soft, "hyphenate-character: \"\";", "", narrow);
        assertTrue(bare.lines().size() > 1);
        assertEquals(0, hyphensIn(bare));
        CgTextLayout marked = laid(soft, "hyphenate-character: \"==\";", "", narrow);
        assertTrue(marked.lines().stream().anyMatch(line -> line.get(line.size() - 1).glyphIds().length == 2
                && line.get(line.size() - 1).sourceStart() == line.get(line.size() - 1).sourceEnd()));
    }

    @Test
    public void punctuationHangsAndFullwidthMarksClose() {
        assertTrue(start(laid("\"quoted words\"", "hanging-punctuation: first;"), 0) < -1f);
        assertEquals(0f, start(laid("\"quoted words\"", ""), 0), 0.5f);
        float kept = start(laid("wolves,", "text-align: right;"), 0);
        assertTrue(start(laid("wolves,", "text-align: right; hanging-punctuation: force-end;"), 0) > kept + 1f);

        String mixed = "\u6f22a";
        float plain = width(laid(mixed, ""));
        assertEquals(plain + 2f, width(laid(mixed, "text-autospace: normal;")), 0.2f);
        assertEquals(plain, width(laid(mixed, "text-autospace: ideograph-numeric;")), 0.2f);
        String marks = "\u300d\u300c";
        float spaced = width(laid(marks, "text-spacing-trim: space-all;"));
        // Only a mark drawn fullwidth has a blank to give up, and a run with no CJK font draws them narrow
        boolean fullwidth = spaced >= 2f * 0.9f * 16f;
        assertEquals(fullwidth ? spaced - 8f : spaced, width(laid(marks, "")), 0.2f);
    }

    @Test
    public void lineBreakDecidesWhereSmallKanaGo() {
        String word = "\u3042\u3063\u3042\u3063\u3042\u3063";
        // Room for one character, whatever the font draws it at: strict keeps a small tsu with the one before it
        float one = width(laid("\u3042", "")) + 1f;
        CgTextLayout strict = laid(word, "line-break: strict; overflow-wrap: normal;", "", one);
        CgTextLayout loose = laid(word, "line-break: normal; overflow-wrap: normal;", "", one);
        assertEquals(3, strict.lines().size());
        assertEquals(6, loose.lines().size());
        assertTrue(laid("abcdef", "line-break: anywhere;", "", 20f).lines().size() > 1);
    }

    @Test
    public void decorationsSkipInkInsetAndSit() {
        CgTextDecorationRect[] whole = laid("gypsy", "text-decoration: underline; text-decoration-skip-ink: none;")
                .baked().decorations();
        assertEquals(1, whole.length);
        assertTrue("broken round the descenders",
                laid("gypsy", "text-decoration: underline;").baked().decorations().length > 1);
        CgTextDecorationRect inset = laid("moon", "text-decoration: underline; text-decoration-inset: 4px 2px;")
                .baked().decorations()[0];
        CgTextDecorationRect full = laid("moon", "text-decoration: underline;").baked().decorations()[0];
        assertEquals(full.x0() + 4f, inset.x0(), 0.2f);
        assertEquals(full.x1() - 2f, inset.x1(), 0.2f);
        assertTrue(laid("moon", "text-decoration: underline; text-underline-position: under;").baked()
                .decorations()[0].y() > full.y());
        CgTextDecorationRect[] spelt = laid("moon", "text-decoration-line: spelling-error;").baked().decorations();
        assertTrue("wavy", spelt.length > 4);
        assertEquals(0xFFFF3030, spelt[0].argbColor());
        // No line under the space a wrapped line ends with
        CgTextLayout wrapped = laid(STORY, "text-decoration: underline; text-decoration-skip-ink: none;");
        assertEquals(inked(wrapped, 0), wrapped.baked().decorations()[0].x1(), 0.5f);
    }

    @Test
    public void emphasisMarksMakeRoom() {
        float plain = laid("moon", "").totalHeight();
        assertEquals(plain + 8f, laid("moon", "text-emphasis: filled sesame red;").totalHeight(), 0.2f);
        assertEquals(plain, laid("moon", "text-emphasis-style: none;").totalHeight(), 0.2f);
    }

    private static float width(CgTextLayout layout) {
        return layout.totalWidth();
    }

    /** How many lines end in a hyphen the break added: the run standing for no text. */
    private static int hyphensIn(CgTextLayout layout) {
        int count = 0;
        for (List<CgShapedRun> line : layout.lines()) {
            CgShapedRun end = line.get(line.size() - 1);
            if (end.sourceStart() == end.sourceEnd() && end.glyphIds().length > 0) count++;
        }
        return count;
    }

    private CgTextLayout laid(String words, String style) {
        return laid(words, style, "", WIDTH);
    }

    private CgTextLayout laid(String words, String style, String language, float width) {
        if (sheet != null) {
            document.styles().removeStylesheet(sheet);
            document.remove(text);
        }
        sheet = StyleSheet.parse("text { font-size: 16px; width: " + width + "px; " + style + " }");
        document.styles().addStylesheet(sheet);
        text = new UIText(words);
        text.set(Attribute.LANG, language);
        document.append(text);
        frame();
        try {
            Method shaped = UIText.class.getDeclaredMethod("ensureShaped");
            shaped.setAccessible(true);
            return ((CgShapedParagraph) shaped.invoke(text)).layout(width, 0f);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** Where line {@code index}'s first glyph is. */
    private static float start(CgTextLayout layout, int index) {
        return layout.baked().penX()[layout.baked().lineStart()[index]];
    }

    /** How far line {@code index} is drawn from its first glyph, the space it ends with not counted. */
    private static float inked(CgTextLayout layout, int index) {
        int[] starts = layout.baked().lineStart();
        float[] pen = layout.baked().penX();
        // A wrapped line ends with its space, which begins where the ink ends
        if (index < layout.lines().size() - 1) return pen[starts[index + 1] - 1] - pen[starts[index]];
        List<CgShapedRun> line = layout.lines().get(index);
        float[] advances = line.get(line.size() - 1).advancesX();
        return pen[starts[index + 1] - 1] + advances[advances.length - 1] - pen[starts[index]];
    }
}
