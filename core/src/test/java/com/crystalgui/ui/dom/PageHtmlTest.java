package com.crystalgui.ui.dom;

import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.html.view.HtmlView;
import com.crystalgui.markdown.HtmlToMarkdown;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.TestPlatformService;
import com.crystalgui.text.syntax.KeywordTokenizer;
import com.crystalgui.widget.texteditor.TextEditor;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class PageHtmlTest {

    private final UIDocument document = new UIDocument();

    @Before
    public void sheets() {
        TestPlatformService.install();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
    }

    @Test
    public void aPageKeepsItsStructure() {
        HtmlView view = new HtmlView(HtmlHost.NONE).show(HtmlParser.document("<h2>Wolves</h2><p>They <b>howl</b> at "
                + "<a href='https://x.org/'>night</a>.</p><ul><li>one</li><li>two</li></ul>"
                + "<table><tr><th>Item</th></tr><tr><td>Bone &amp; meat</td></tr></table>"));
        document.append(view);
        document.update(400, 600);

        String html = PageHtml.of(TextPlace.of(view, 0), TextPlace.of(view, view.composedChildren().size()));

        // Read back, it is the page again
        assertEquals("## Wolves\n\nThey **howl** at [night](https://x.org/).\n\n- one\n- two\n\n| Item |\n| --- |\n| Bone & meat |",
                HtmlToMarkdown.of(html));
    }

    @Test
    public void codeKeepsItsColours() {
        TextEditor editor = new TextEditor().setTokenizer(KeywordTokenizer.java());
        document.append(editor);
        editor.setText("int a = 1; // <one>");
        editor.setSelection(0, editor.getText().length());
        for (int i = 0; i < 3; i++) document.frame(0.016f, 400, 300);

        String html = editor.selectionAsHtml();

        assertTrue(html, html.startsWith("<pre data-cg-code"));
        assertTrue(html, html.matches("(?s).*<span style=\"color:#[0-9a-f]{6}\">int</span>.*"));
        assertTrue(html, html.contains("&lt;one&gt;"));
    }
}
