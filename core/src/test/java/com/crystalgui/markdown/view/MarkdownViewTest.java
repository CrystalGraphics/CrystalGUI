package com.crystalgui.markdown.view;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.widget.overlay.Tooltip;
import org.junit.Test;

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
