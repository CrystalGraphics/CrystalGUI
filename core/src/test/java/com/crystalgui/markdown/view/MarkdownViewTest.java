package com.crystalgui.markdown.view;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.text.syntax.SyntaxToken;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.texteditor.part.ColorSwatches;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class MarkdownViewTest extends UiDocumentTestBase {

    private void mouse(Box on, int button, boolean pressed) {
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(Math.round(on.worldX() + on.width() / 2f),
                Math.round(on.worldY() + on.height() / 2f), 0, 0, button, pressed, 0f, 1L));
        frames(2, 1f / 60f);
    }

    private void frames(int count, float seconds) {
        for (int i = 0; i < count; i++) document.frame(seconds, 600f, 400f);
    }

    private static UIElement withClass(UIElement in, String name) {
        for (UIElement each : in.composedChildren()) {
            if (each.hasClass(name)) return each;
            UIElement found = withClass(each, name);
            if (found != null) return found;
        }
        return null;
    }

    private Tooltip tip() {
        for (UIElement each : document.children()) if (each instanceof Tooltip tip) return tip;
        return null;
    }

    /** Its grammar is the language mod's, so what it would say is written out here. */
    @Test
    public void codeHasASquareBeforeEachColour() {
        String css = "a { color: #ff0000; }\nb { color: gold; }";
        List<SyntaxToken> tokens = List.of(new SyntaxToken(css.indexOf('#'), css.indexOf('#') + 7, "value.color"),
                new SyntaxToken(css.indexOf("gold"), css.indexOf("gold") + 4, "value"));
        assertEquals(List.of(new ColorSwatches.Swatch(css.indexOf('#'), 0xFFFF0000), new ColorSwatches.Swatch(css.indexOf("gold"), 0xFFFFD700)),
                ColorSwatches.in(css, tokens, null));
    }

    @Test
    public void aBlocksButtonCopiesItAndSaysSo() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        MarkdownView view = new MarkdownView(new HtmlHost() {
        }).text("Before.\n\n```\nwolf --howl\n```\n\nAfter.");
        view.layout(l -> l.width(500));
        document.append(view);
        frames(4, 1f / 60f);

        UIElement block = withClass(view, "code"), copy = withClass(view, "copy");
        Box around = block.box(), button = copy.box(), code = block.children().get(0).box();
        assertEquals("the button is of the block's own corner", 0f, code.y(), 0f);
        assertTrue("in its padding, over none of its text", button.x() + button.width() <= 17f && button.y() >= 0f);
        assertEquals(500f, around.width(), 60f);

        mouse(button, CgMouseCodes.NONE, false);
        passTime(2f);
        frames(2, 0f);
        assertEquals("Copy to clipboard", tip().getLabel().getText());
        assertTrue(tip().isShown());

        mouse(button, 0, true);
        mouse(button, 0, false);
        assertEquals("wolf --howl", UiClipboard.process().peek(String.class).trim());
        assertEquals("Copied!", tip().getLabel().getText());
        passTime(2f);
        frames(2, 0f);
        assertEquals("Copy to clipboard", tip().getLabel().getText());

        document.remove(view);
        frames(1, 1f / 60f);
        assertEquals("gone with the page", null, tip());
    }
}
