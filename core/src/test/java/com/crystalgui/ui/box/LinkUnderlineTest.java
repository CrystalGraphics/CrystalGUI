package com.crystalgui.ui.box;

import com.crystalgraphics.api.text.CgStyleSpan;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.html.view.HtmlView;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.joml.Vector2f;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

public class LinkUnderlineTest extends UiDocumentTestBase {

    /** An underline is the link's, not the text's: pointing at the link has to make the line again. */
    @Test
    public void aLinkIsUnderlinedWhileItIsPointedAt() {
        HtmlView view = new HtmlView(HtmlHost.NONE);
        view.addStylesheet(HtmlView.sheet("a { text-decoration: none } a:hover { text-decoration: underline } a::before { content: \"[\" }", "links"));
        view.show(HtmlParser.document("<body style='margin:0'><p style='margin:0'>words <a href=x>link</a> and more"));
        document.append(view);
        frame();
        UIElement link = view.elementOf(view.page().first("a"));
        Box words = link.children().get(link.children().size() - 1).box();
        Object before = words.inlineRun.shaped;
        assertEquals("", underlined(link));

        Vector2f at = Box.centreIn(words, document.box());
        move(at.x * uiScale(), at.y * uiScale());
        frame();
        frame();
        assertTrue("pointed at", link.isHovered());
        assertEquals("[link", underlined(link));
        assertNotSame("the line is made again", before, words.inlineRun.shaped);

        move(700f, 500f);
        frame();
        frame();
        assertEquals("", underlined(link));
    }

    private static String underlined(UIElement link) {
        StringBuilder out = new StringBuilder();
        for (UIElement each : link.composedChildren()) {
            if (!(each instanceof UIText text)) continue;
            String content = text.inlineContent(false);
            for (CgStyleSpan span : text.inlineSpans(0, content)) if (!span.decorations().isEmpty()) out.append(content, span.start(), span.end());
        }
        return out.toString();
    }
}
