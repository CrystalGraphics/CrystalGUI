package com.crystalgui.headless;

import java.util.List;

import org.junit.Test;

import com.crystalgui.text.markup.MarkupBlock;
import com.crystalgui.text.markup.MarkupDocument;
import com.crystalgui.text.markup.MarkupParser;
import com.crystalgui.text.markup.MarkupSpan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The HTML subset documentation is written in, into blocks and styled runs.
 *
 * <p><b>In {@code headlessTest} on purpose.</b> This is text in and a value type out — no fonts, no GL,
 * no window — and a dedicated server parses documentation for the same reason it holds a document. If it
 * ever needs a {@code StyleSheet} or a measurement it has stopped being a parser.</p>
 */
public class MarkupParserTest {

    private static List<MarkupBlock> blocks(String html) {
        return MarkupParser.parse(html).blocks();
    }

    private static MarkupSpan onlySpan(MarkupBlock block) {
        assertEquals("one span expected", 1, block.spans().size());
        return block.spans().get(0);
    }

    // ── Blocks ──────────────────────────────────────────────────────────────────────────────────

    /** The shape every doc comment has: prose, then a `<p>`, then more prose. */
    @Test
    public void paragraphsSplitOnP() {
        List<MarkupBlock> out = blocks("First sentence.<p>Second one.");

        assertEquals(2, out.size());
        assertEquals(MarkupBlock.Kind.PARAGRAPH, out.get(0).kind());
        assertEquals("First sentence.", out.get(0).text());
        assertEquals("Second one.", out.get(1).text());
    }

    /**
     * <b>{@code <pre>} keeps its whitespace, and nothing else does.</b>
     *
     * <p>The one rule that stops the collapsing being a pass over the finished document: a doc comment is
     * wrapped by its author at whatever column their editor used, so those newlines are not structure —
     * and inside a code sample the identical characters are the content.</p>
     */
    @Test
    public void preservesWhitespaceInsidePreAndNowhereElse() {
        List<MarkupBlock> out = blocks(
                "Wrapped across\n    two lines.<pre>if (x) {\n    y();\n}</pre>");

        assertEquals(2, out.size());
        assertEquals("the author's wrapping is not structure",
                "Wrapped across two lines.", out.get(0).text());
        assertEquals(MarkupBlock.Kind.CODE, out.get(1).kind());
        assertEquals("if (x) {\n    y();\n}", out.get(1).text());
    }

    /** Leading and trailing blank lines go, and the indentation every line shares; what is inside that stays. */
    @Test
    public void aCodeBlockLosesItsBlankEdgesAndSharedIndent() {
        List<MarkupBlock> out = blocks("<pre>\n\n    shared\n      .more()\n\n</pre>");

        assertEquals(1, out.size());
        assertEquals("shared\n  .more()", out.get(0).text());
    }

    @Test
    public void listsBecomeItems() {
        List<MarkupBlock> out = blocks("<ul><li>one</li><li>two</li></ul>");

        assertEquals(1, out.size());
        MarkupBlock list = out.get(0);
        assertEquals(MarkupBlock.Kind.LIST, list.kind());
        assertEquals(2, list.children().size());
        assertEquals(MarkupBlock.Kind.ITEM, list.children().get(0).kind());
        assertEquals("one", list.children().get(0).text());
        assertEquals("two", list.children().get(1).text());
    }

    /** An ordered list says so, which is the only thing `level` carries for a list. */
    @Test
    public void anOrderedListIsMarked() {
        assertEquals(1, blocks("<ol><li>one</li></ol>").get(0).level());
        assertEquals(0, blocks("<ul><li>one</li></ul>").get(0).level());
    }

    /** A list left open by a missing close tag still reaches the document. */
    @Test
    public void anUnclosedListIsStillEmitted() {
        List<MarkupBlock> out = blocks("<ul><li>one<li>two");

        assertEquals(1, out.size());
        assertEquals(2, out.get(0).children().size());
    }

    @Test
    public void headingsCarryTheirLevel() {
        List<MarkupBlock> out = blocks("<h3>Why this exists</h3>Because.");

        assertEquals(MarkupBlock.Kind.HEADING, out.get(0).kind());
        assertEquals(3, out.get(0).level());
        assertEquals("Why this exists", out.get(0).text());
    }

    // ── Inline styles ───────────────────────────────────────────────────────────────────────────

    @Test
    public void inlineCodeIsAStyleOnItsRun() {
        List<MarkupBlock> out = blocks("Call <code>size()</code> for that.");

        List<MarkupSpan> spans = out.get(0).spans();
        assertEquals(3, spans.size());
        assertTrue(spans.get(1).has(MarkupSpan.CODE));
        assertEquals("size()", spans.get(1).text());
        assertTrue("the prose either side is not code", !spans.get(0).has(MarkupSpan.CODE));
    }

    /**
     * <b>Styles compose rather than replace</b>, which is why they are a bitset.
     *
     * <p>{@code <b><code>x</code></b>} is bold and monospaced at once. An enum would force a choice at
     * parse time, where the information to choose does not exist.</p>
     */
    @Test
    public void nestedStylesCompose() {
        MarkupSpan span = blocks("<b><code>both</code></b>").get(0).spans().get(0);

        assertTrue(span.has(MarkupSpan.CODE));
        assertTrue(span.has(MarkupSpan.STRONG));
        assertTrue(span.has(MarkupSpan.CODE | MarkupSpan.STRONG));
    }

    @Test
    public void aLinkCarriesItsTarget() {
        MarkupSpan span = blocks("<a href=\"https://example.test/x\">there</a>").get(0).spans().get(0);

        assertTrue(span.has(MarkupSpan.LINK));
        assertEquals("there", span.text());
        assertEquals("https://example.test/x", span.target());
    }

    /**
     * A {@code >} inside a quoted attribute does not end the tag.
     *
     * <p>The characteristic bug of scanning to the next {@code >} instead of running the state machine,
     * and the reason the attribute states exist here at all when only {@code href} is kept.</p>
     */
    @Test
    public void aQuotedAttributeMayContainTheClosingBracket() {
        List<MarkupBlock> out = blocks("<a href=\"a>b\">text</a> after");

        assertEquals("a>b", out.get(0).spans().get(0).target());
        assertEquals("text after", out.get(0).text());
    }

    // ── Entities ────────────────────────────────────────────────────────────────────────────────

    @Test
    public void namedAndNumericEntitiesDecode() {
        assertEquals("<T> & \"x\" …",
                blocks("&lt;T&gt; &amp; &quot;x&quot; &hellip;").get(0).text());
        assertEquals("AB", blocks("&#65;&#x42;").get(0).text());
    }

    /**
     * <b>A bare {@code &} in prose survives.</b>
     *
     * <p>The spec emits it as character data when what follows is not a reference, and documentation is
     * full of "read &amp; write" written without the escape. Bounding the search matters as much: without
     * it, an {@code &} takes everything up to the next semicolon anywhere in the document.</p>
     */
    @Test
    public void aBareAmpersandIsNotAnEntity() {
        assertEquals("read & write; and more", blocks("read & write; and more").get(0).text());
    }

    /** Same rule for a {@code <} that is not a tag — `a < b` is prose, not markup. */
    @Test
    public void aBareLessThanIsNotATag() {
        assertEquals("if a < b then", blocks("if a < b then").get(0).text());
    }

    // ── Degradation ─────────────────────────────────────────────────────────────────────────────

    /** An unknown tag is dropped and its content kept, which is the right failure for a hover. */
    @Test
    public void anUnknownTagDegradesToItsContent() {
        assertEquals("kept", blocks("<marquee>kept</marquee>").get(0).text());
    }

    /** Comments and doctypes are consumed, not printed. */
    @Test
    public void commentsAreDropped() {
        assertEquals("before after", blocks("before <!-- a note --> after").get(0).text());
    }

    /** A close with no open is the author's error and is not repaired into a crash. */
    @Test
    public void anUnbalancedCloseIsIgnored() {
        assertEquals("text", blocks("text</b>").get(0).text());
    }

    @Test
    public void nullAndBlankGiveTheEmptyDocument() {
        assertTrue(MarkupParser.parse(null).isEmpty());
        assertTrue(MarkupParser.parse("   \n  ").isEmpty());
        assertEquals(MarkupDocument.EMPTY, MarkupParser.parse(""));
    }

    // ── The real thing ──────────────────────────────────────────────────────────────────────────

    /**
     * {@code java.lang.String}'s own opening, verbatim from the JDK.
     *
     * <p>The input this exists for, and the one the popup renders as a wall today: two paragraphs, an
     * inline {@code <code>} and two {@code <pre>} samples.</p>
     */
    @Test
    public void theJdkStringComment() {
        String html = "The <code>String</code> class represents character strings. All string literals\n"
                + " in Java programs, such as <code>\"abc\"</code>, are implemented as instances of this\n"
                + " class.\n"
                + " <p>\n"
                + " Strings are constant; their values cannot be changed after they are created.\n"
                + " For example:\n"
                + " <blockquote><pre>\n"
                + "     String str = \"abc\";\n"
                + " </pre></blockquote><p>\n"
                + " is equivalent to:\n"
                + " <blockquote><pre>\n"
                + "     char data[] = {'a', 'b', 'c'};\n"
                + " </pre></blockquote>";

        List<MarkupBlock> out = blocks(html);

        List<MarkupBlock> code = out.stream()
                .filter(block -> block.kind() == MarkupBlock.Kind.CODE).toList();
        assertEquals("both samples are code blocks", 2, code.size());
        assertEquals("String str = \"abc\";", code.get(0).text());
        assertEquals("char data[] = {'a', 'b', 'c'};", code.get(1).text());

        MarkupBlock first = out.get(0);
        assertEquals(MarkupBlock.Kind.PARAGRAPH, first.kind());
        assertTrue("the class name is inline code", first.spans().stream()
                .anyMatch(span -> span.has(MarkupSpan.CODE) && "String".equals(span.text())));
        assertTrue("and the prose around it is not", first.spans().stream()
                .anyMatch(span -> !span.has(MarkupSpan.CODE)));
        assertTrue("the author's wrapping is gone", !first.text().contains("\n"));
    }

    /**
     * <b>A definition list files its terms and its details on the right side.</b>
     *
     * <p>{@code <dt>} and {@code <dd>} are SIBLINGS in HTML, so each one ends the row before it — and
     * that row is whatever kind it already was. Closing a {@code <dt>} as a term reads correctly and is
     * wrong every other time, because after a {@code <dd>} the row that is ending is a detail. Written
     * that way, every value was filed as a label: the label column held the values, the value column held
     * nothing, and a section table rendered as a stack of blank rows. The failure looks like layout and is
     * parsing, which is why it is asserted here rather than left to the view.</p>
     */
    @Test
    public void aDefinitionListSeparatesTermsFromDetails() {
        MarkupDocument doc = MarkupParser.parse(
                "<dl><dt>Since:</dt><dd>1.0</dd><dt>Author:</dt><dd>Ada</dd></dl>");

        assertEquals(1, doc.blocks().size());
        MarkupBlock list = doc.blocks().get(0);
        assertEquals(MarkupBlock.Kind.DEFINITIONS, list.kind());
        assertEquals("expected two terms and two details, got " + list.children().size(),
                4, list.children().size());

        assertEquals(MarkupBlock.Kind.TERM, list.children().get(0).kind());
        assertEquals("Since:", list.children().get(0).text());
        assertEquals(MarkupBlock.Kind.DETAIL, list.children().get(1).kind());
        assertEquals("1.0", list.children().get(1).text());
        assertEquals(MarkupBlock.Kind.TERM, list.children().get(2).kind());
        assertEquals("Author:", list.children().get(2).text());
        assertEquals(MarkupBlock.Kind.DETAIL, list.children().get(3).kind());
        assertEquals("Ada", list.children().get(3).text());
    }

    /** A row’s content lives in its CHILDREN — a term’s own spans are always empty. */
    @Test
    public void aDefinitionRowKeepsItsContentInItsChildren() {
        MarkupBlock list = MarkupParser.parse("<dl><dt>Since:</dt><dd>1.0</dd></dl>").blocks().get(0);
        MarkupBlock term = list.children().get(0);

        assertTrue("a term carried spans of its own, so a reader of spans would work by accident",
                term.spans().isEmpty());
        assertEquals(1, term.children().size());
        assertEquals("Since:", term.children().get(0).text());
    }

    /**
     * <b>A nested list closes its rows under its OWN kind.</b>
     *
     * <p>The row kind began as a single field on the builder while the lists themselves were a stack, so
     * a {@code <dl>} opened inside a {@code <ul>} shared one kind with its parent: the inner list's rows
     * closed as whatever the outer list last set, and the outer list's next {@code <li>} closed as a
     * TERM. Per-list state on a stack of lists cannot express that, which is why it now lives there.</p>
     */
    @Test
    public void aDefinitionListNestedInAListKeepsItsOwnRowKinds() {
        MarkupBlock outer = MarkupParser.parse(
                "<ul><li>before<dl><dt>Since:</dt><dd>1.0</dd></dl></li><li>after</li></ul>")
                .blocks().get(0);

        assertEquals(MarkupBlock.Kind.LIST, outer.kind());
        assertEquals("both list items must survive", 2, outer.children().size());
        for (MarkupBlock item : outer.children()) {
            assertEquals("an outer item closed under the inner list's kind",
                    MarkupBlock.Kind.ITEM, item.kind());
        }

        MarkupBlock inner = null;
        for (MarkupBlock child : outer.children().get(0).children()) {
            if (child.kind() == MarkupBlock.Kind.DEFINITIONS) inner = child;
        }
        assertNotNull("the nested definition list was lost", inner);
        assertEquals(2, inner.children().size());
        assertEquals(MarkupBlock.Kind.TERM, inner.children().get(0).kind());
        assertEquals(MarkupBlock.Kind.DETAIL, inner.children().get(1).kind());
    }

    /**
     * <b>Several {@code <dd>}s may share one {@code <dt>}, and none of them may be dropped.</b>
     *
     * <p>HTML allows it and javadoc produces it — {@code @throws} with two exceptions is one Throws
     * heading over two values. The parser always kept them; the renderer replaced the row's value column
     * for each one, so every value but the last disappeared with nothing to show it had.</p>
     */
    @Test
    public void severalDetailsMayFollowOneTerm() {
        MarkupBlock list = MarkupParser.parse(
                "<dl><dt>Throws:</dt><dd>IOException</dd><dd>SQLException</dd></dl>").blocks().get(0);

        assertEquals(3, list.children().size());
        assertEquals(MarkupBlock.Kind.TERM, list.children().get(0).kind());
        assertEquals(MarkupBlock.Kind.DETAIL, list.children().get(1).kind());
        assertEquals("IOException", list.children().get(1).text());
        assertEquals(MarkupBlock.Kind.DETAIL, list.children().get(2).kind());
        assertEquals("SQLException", list.children().get(2).text());
    }

    /**
     * <b>An item's own text stays in that item when a list is nested inside it.</b>
     *
     * <p>Long-standing and only found while giving {@code <dl>} its own row kinds. The blocks gathered
     * for the row being built were a single list on the builder rather than per open list, so opening a
     * nested list left the outer item's text pending — and the inner list's first row closed over it.
     * {@code before} moved out of the outer item and became the nested list's first bullet, which reads
     * as an authoring mistake in the source rather than a parser fault.</p>
     */
    @Test
    public void anItemKeepsItsOwnTextWhenAListIsNestedInsideIt() {
        MarkupBlock outer = MarkupParser.parse(
                "<ul><li>before<ul><li>inner</li></ul></li></ul>").blocks().get(0);

        assertEquals(1, outer.children().size());
        MarkupBlock item = outer.children().get(0);

        assertEquals("the item should hold its own text and then the nested list",
                2, item.children().size());
        assertEquals("before", item.children().get(0).text());

        MarkupBlock nested = item.children().get(1);
        assertEquals(MarkupBlock.Kind.LIST, nested.kind());
        assertEquals("the outer item's text was swallowed by the nested list",
                1, nested.children().size());
        assertEquals("inner", nested.children().get(0).text());
    }

    /**
     * <b>A table is rows of cells, and the grouping elements are transparent.</b>
     *
     * <p>Modelled because the JDK's own documentation is full of them — measured, {@code Formatter}
     * carries nineteen in 88k characters of comment and its whole purpose is the conversion reference.
     * Dropping the tags concatenated every cell into one run of prose, which reads as the renderer
     * failing rather than as a construct nobody implemented.</p>
     */
    @Test
    public void aTableIsRowsOfCells() {
        MarkupBlock table = MarkupParser.parse(
                "<table><caption>Modes</caption>"
                        + "<thead><tr><th>Mode</th><th>Meaning</th></tr></thead>"
                        + "<tbody><tr><td>READ_WRITE</td><td>Reads and writes</td></tr></tbody>"
                        + "</table>").blocks().get(0);

        assertEquals(MarkupBlock.Kind.TABLE, table.kind());
        assertEquals("a caption and two rows, with thead/tbody adding nothing",
                3, table.children().size());

        MarkupBlock caption = table.children().get(0);
        assertEquals(MarkupBlock.Kind.CAPTION, caption.kind());
        assertEquals("Modes", caption.text());

        MarkupBlock header = table.children().get(1);
        assertEquals(MarkupBlock.Kind.ROW, header.kind());
        assertEquals(2, header.children().size());
        assertEquals(MarkupBlock.Kind.CELL, header.children().get(0).kind());
        assertEquals("Mode", header.children().get(0).text());
        assertEquals("a th must mark itself a header", 1, header.children().get(0).level());

        MarkupBlock body = table.children().get(2);
        assertEquals(MarkupBlock.Kind.ROW, body.kind());
        assertEquals("READ_WRITE", body.children().get(0).text());
        assertEquals("a td is not a header", 0, body.children().get(0).level());
        assertEquals("Reads and writes", body.children().get(1).text());
    }

    /**
     * <b>A row left open by a missing {@code </tr>} still reaches the document.</b>
     *
     * <p>Rows are siblings, so the previous one ends where the next begins whether or not it was
     * closed — the same rule {@code <li>} follows, and the same reason {@code build} unwinds every
     * container left open at the end of the input.</p>
     */
    @Test
    public void anUnclosedRowStillCloses() {
        MarkupBlock table = MarkupParser.parse(
                "<table><tr><td>one<tr><td>two</table>").blocks().get(0);

        assertEquals(MarkupBlock.Kind.TABLE, table.kind());
        assertEquals("both rows must survive", 2, table.children().size());
        assertEquals("one", table.children().get(0).children().get(0).text());
        assertEquals("two", table.children().get(1).children().get(0).text());
    }

    /** A cell holds blocks, so markup inside one survives as markup. */
    @Test
    public void aCellKeepsTheMarkupInsideIt() {
        MarkupBlock table = MarkupParser.parse(
                "<table><tr><td>plain</td><td>a <code>chip</code> here</td></tr></table>")
                .blocks().get(0);

        MarkupBlock cell = table.children().get(0).children().get(1);
        assertEquals(MarkupBlock.Kind.CELL, cell.kind());
        assertTrue("the cell lost its text: " + cell.text(), cell.text().contains("chip"));
    }

    /**
     * <b>A big table parses without the row machinery losing its place.</b>
     *
     * <p>{@code java.util.Formatter} is the case this exists for: nineteen tables in 88k characters of
     * comment. The shape that would break is not size but NESTING — a table's rows are its items while
     * every other container's content goes through the row being built, and getting that backwards
     * wraps each row in an anonymous item, which shows up as a table with one column and N rows of
     * nothing.</p>
     */
    @Test
    public void aTableWithManyRowsKeepsItsShape() {
        StringBuilder markup = new StringBuilder("<table><caption>Big</caption>");
        markup.append("<thead><tr><th>A</th><th>B</th><th>C</th></tr></thead><tbody>");
        for (int row = 0; row < 60; row++) {
            markup.append("<tr><td>a").append(row).append("</td><td>b").append(row)
                  .append("</td><td>c").append(row).append("</td></tr>");
        }
        markup.append("</tbody></table>");

        MarkupBlock table = MarkupParser.parse(markup.toString()).blocks().get(0);
        assertEquals(MarkupBlock.Kind.TABLE, table.kind());
        assertEquals("a caption, a header row and sixty body rows", 62, table.children().size());

        for (MarkupBlock child : table.children()) {
            if (child.kind() == MarkupBlock.Kind.CAPTION) continue;
            assertEquals("every row must be a ROW, not an anonymous item wrapping one",
                    MarkupBlock.Kind.ROW, child.kind());
            assertEquals("every row must keep its three cells", 3, child.children().size());
        }

        MarkupBlock last = table.children().get(table.children().size() - 1);
        assertEquals("a59", last.children().get(0).text());
        assertEquals("c59", last.children().get(2).text());
    }

    // ── Entities, images and spanning cells ──────────────────────────────────────

    /**
     * <b>The named entities are HTML 4.01's, not a handful.</b>
     *
     * <p>The set used to be twelve, chosen as what javadoc must escape plus a few — true of javadoc's
     * own OUTPUT and not of what an author writes. An accented letter in a name and an arrow in a
     * sentence both reached the reader as their own source text, and an entity shown raw does not read as
     * an unsupported entity; it reads as the renderer having broken the line.</p>
     */
    @Test
    public void namedEntitiesCoverTheHtml4Set() {
        assertEquals("Caf\u00e9 \u2192 na\u00efve \u2014 \u03b1 \u00b1 \u00bd",
                MarkupParser.parse("<p>Caf&eacute; &rarr; na&iuml;ve &mdash; &alpha; &plusmn; &frac12;</p>")
                        .blocks().get(0).text());
    }

    /** And an unknown one is the author's own text, not a hole. */
    @Test
    public void anUnknownEntityIsLeftAsWritten() {
        assertEquals("&fjlig; here",
                MarkupParser.parse("<p>&fjlig; here</p>").blocks().get(0).text());
    }

    /**
     * <b>An image contributes its {@code alt} text.</b>
     *
     * <p>Nothing can be drawn: a doc comment's {@code src} is relative to the page javadoc would have
     * generated, so it names a file that exists beside that HTML and nowhere in a jar. {@code alt} is
     * not a consolation prize — it is what the attribute is for and what every text-mode reader shows.</p>
     */
    @Test
    public void anImageContributesItsAltText() {
        assertEquals("See the warning sign here.",
                MarkupParser.parse("<p>See the <img src=\"doc-files/w.png\" alt=\"warning sign\"> here.</p>")
                        .blocks().get(0).text());
    }

    /**
     * And one with no {@code alt} contributes nothing, which is what no {@code alt} MEANS.
     *
     * <p>{@code alt=""} is how HTML spells "decorative, skip me". A placeholder would put a box of
     * apology in the middle of a sentence.</p>
     */
    @Test
    public void aDecorativeImageContributesNothing() {
        assertEquals("Before after.",
                MarkupParser.parse("<p>Before <img src=\"x.png\"> after.</p>")
                        .blocks().get(0).text());
    }

    /**
     * <b>A spanning cell reports how far it reaches.</b>
     *
     * <p>Which is what decides the COLUMN every following cell lands in — a table with one span cannot
     * be aligned by counting cells from the left, and the failure is a table whose rules and text
     * disagree rather than one missing a feature.</p>
     */
    @Test
    public void aCellReportsItsSpans() {
        MarkupBlock table = MarkupParser.parse(""
                + "<table>"
                + "<tr><th colspan=\"2\">Both</th></tr>"
                + "<tr><td rowspan=\"3\">Tall</td><td>Plain</td></tr>"
                + "</table>").blocks().get(0);

        MarkupBlock header = table.children().get(0).children().get(0);
        assertEquals(2, header.colspan());
        assertEquals(1, header.rowspan());

        MarkupBlock tall = table.children().get(1).children().get(0);
        assertEquals(3, tall.rowspan());
        assertEquals("an ordinary cell must stay at one",
                1, table.children().get(1).children().get(1).colspan());
    }

    /**
     * A malformed span is one, not an error and not zero.
     *
     * <p>{@code colspan="0"} is legal HTML meaning "to the end of the group", and a renderer treating it
     * as zero collapses the cell out of its own table. A typo is the same shape of problem with the same
     * right answer: markup degrades here, it does not throw.</p>
     */
    @Test
    public void aMalformedSpanIsOne() {
        MarkupBlock table = MarkupParser.parse(
                "<table><tr><td colspan=\"0\">a</td><td colspan=\"lots\">b</td></tr></table>")
                .blocks().get(0);
        assertEquals(1, table.children().get(0).children().get(0).colspan());
        assertEquals(1, table.children().get(0).children().get(1).colspan());
    }
}
