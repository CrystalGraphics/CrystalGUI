package com.crystalgui.markdown;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class HtmlToMarkdownTest {

    private static void converts(String markdown, String html) {
        assertEquals(markdown, HtmlToMarkdown.of(html));
    }

    @Test
    public void headingsRunsAndLinks() {
        converts("# Wolves\n\nThey **howl** at _night_, see [the den](https://x.org/a \"Den\").",
                "<h1>Wolves</h1>\n<p>They <b>howl </b>at <i>night</i>, see <a href='https://x.org/a' title='Den'>the den</a>.</p>");
    }

    @Test
    public void listsNestAndNumber() {
        converts("- one\n- two\n  1. a\n  2. b\n\n3. c",
                "<ul><li>one</li><li>two<ol><li>a</li><li>b</li></ol></li></ul><ol start=3><li>c</li></ol>");
        converts("- [x] done\n- [ ] not", "<ul><li><input type=checkbox checked> done</li><li><input type=checkbox> not</li></ul>");
    }

    @Test
    public void codeKeepsItsMarks() {
        converts("Run `a*b`:\n\n```java\nint a_b = 1;\n  go();\n```",
                "<p>Run <code>a*b</code>:</p><pre><code class='language-java'>int a_b = 1;\n  go();\n</code></pre>");
        converts("2\\. not a list \\*nor\\* snake_case", "<p>2. not a list *nor* snake_case</p>");
    }

    @Test
    public void aCopiedAddressStaysBare() {
        converts("https://youtu.be/a_b?t=1", "<a href='https://youtu.be/a_b?t=1' title='https://youtu.be/a_b?t=1'>https://youtu.be/a_b?t=1</a>");
        converts("see https://x.org/a now", "<p>see <a href='https://x.org/a'>https://x.org/a</a> now</p>");
    }

    @Test
    public void spreadsheetCellsBecomeATable() {
        converts("| Item | Count |\n| --- | ---: |\n| Bone | 3 |\n| A\\|B |  |",
                "<html><head><style>td{}</style></head><body><table>\n<col width=64>\n<tr><td>Item</td><td align=right>Count</td></tr>"
                        + "<tr><td>Bone</td><td>3</td></tr><tr><td>A|B</td></tr></table></body></html>");
    }

    @Test
    public void aWordProcessorsSpansAndPictures() {
        converts("**bold** _slant_ plain ![wolf](https://x.org/w.png) carried",
                "<b style='font-weight:normal'><p><span style='font-weight:700'>bold</span> <span style=\"font-style: italic\">slant</span>"
                        + " plain <img src='https://x.org/w.png' alt='wolf'> <img src='data:image/png;base64,AA' alt='carried'></p></b>");
    }
}
