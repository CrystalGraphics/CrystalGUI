package com.crystalgui.render.image;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.After;
import org.junit.Test;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code paint(name, args)}: typed arguments, and the properties a painter reads. */
public class PaintArgumentsTest extends UiDocumentTestBase {

    @After
    public void forget() {
        CgUiPainter.NAMED.remove("test:stripes");
    }

    private static CgUiPainter stripes(AtomicReference<PaintInput> seen) {
        return new CgUiPainter() {
            @Override
            public void paint(CgCanvas canvas, float width, float height, int color) {
            }

            @Override
            public void paint(CgCanvas canvas, float width, float height, int color, PaintInput input) {
                seen.set(input);
            }

            @Override
            public List<String> inputArguments() {
                return List.of("<length>", "<color>");
            }

            @Override
            public List<String> inputProperties() {
                return List.of("--phase", "opacity");
            }
        };
    }

    private static CgUiImage parse(String css) {
        return StylePropertyRegistry.BACKGROUND_IMAGE.valueParser.parse(css).compute();
    }

    @Test
    public void argumentsAreCheckedAgainstWhatThePainterAsksFor() {
        CgUiPainter.register("test:stripes", stripes(new AtomicReference<>()));
        CgUiImage ok = parse("paint(test:stripes, 4px, gold)");
        assertTrue(ok instanceof CgUiImage.Painted p && p.arguments().equals(List.of("4px", "gold")));
        assertEquals("paint(test:stripes, 4px, gold)", ok.css());
        assertNull("a colour where a length goes", parse("paint(test:stripes, red, gold)"));
        assertNull("too few", parse("paint(test:stripes, 4px)"));
    }

    @Test
    public void aPainterRegisteredLaterIsCheckedWhenItDraws() {
        CgUiImage early = parse("paint(test:stripes, nonsense, 3)");
        assertNotNull(early);
        AtomicReference<PaintInput> seen = new AtomicReference<>();
        CgUiPainter.register("test:stripes", stripes(seen));
        var byName = ((CgUiImage.Painted) early).painter();
        byName.paint(null, 10f, 10f, 0xFF000000, new PaintInput(((CgUiImage.Painted) early).arguments(), null));
        assertNull("the arguments do not fit: the painter is not called", seen.get());
    }

    @Test
    public void typedValuesAndPropertiesReachThePainter() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        UIElement card = new UIElement();
        card.setVariable("--phase", "3");
        document.append(card);
        frame();
        PaintInput in = new PaintInput(List.of("4px", "#102030", "50%"), card);
        assertEquals(4f, in.length(0, 0f), 0f);
        assertEquals(0xFF102030, in.color(1, 0));
        assertEquals(0.5f, in.number(2, 0f), 0f);
        assertEquals(3f, in.number("--phase", 0f), 0f);
        assertEquals(1f, in.number("opacity", 0f), 0f);
        assertEquals(7f, in.number("--missing", 7f), 0f);
        card.setVariable("--phase", "9");
        frame();
        assertEquals("a changed custom property is read fresh", 9f, in.number("--phase", 0f), 0f);
    }

    @Test
    public void syntaxesMatchWhatTheyNameAndKeywordsMatchThemselves() {
        assertTrue(PaintInput.matches("<length>", "12px"));
        assertTrue(PaintInput.matches("<length>", "0"));
        assertTrue(!PaintInput.matches("<length>", "12"));
        assertTrue(PaintInput.matches("<number>", "1.5"));
        assertTrue(PaintInput.matches("<percentage>", "40%"));
        assertTrue(PaintInput.matches("<angle>", "45deg"));
        assertTrue(PaintInput.matches("<string>", "\"x\""));
        assertTrue(PaintInput.matches("dashed", "Dashed"));
        assertTrue(!PaintInput.matches("dashed", "solid"));
        assertTrue(PaintInput.matches("*", "anything at all"));
    }
}
