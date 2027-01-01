package com.crystalgui.markdown;

import com.crystalgui.html.parser.HtmlBuilder;
import com.crystalgui.html.tree.HtmlAttribute;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.markdown.extension.alerts.Alert;
import com.crystalgui.markdown.extension.alerts.AlertBlockParser;
import com.crystalgui.markdown.extension.alerts.AlertTitle;
import com.crystalgui.markdown.extension.autolinks.Autolinks;
import com.crystalgui.markdown.extension.footnotes.FootnoteBlockParser;
import com.crystalgui.markdown.extension.footnotes.FootnoteDefinition;
import com.crystalgui.markdown.extension.footnotes.FootnoteLinkProcessor;
import com.crystalgui.markdown.extension.footnotes.FootnoteReference;
import com.crystalgui.markdown.extension.definitions.DefinitionList;
import com.crystalgui.markdown.extension.definitions.DefinitionListParser;
import com.crystalgui.markdown.extension.highlight.Highlight;
import com.crystalgui.markdown.extension.highlight.HighlightDelimiterProcessor;
import com.crystalgui.markdown.extension.strikethrough.Strikethrough;
import com.crystalgui.markdown.extension.strikethrough.StrikethroughDelimiterProcessor;
import com.crystalgui.markdown.extension.tables.TableBlock;
import com.crystalgui.markdown.extension.tables.TableBlockParser;
import com.crystalgui.markdown.extension.tables.TableBody;
import com.crystalgui.markdown.extension.tables.TableCell;
import com.crystalgui.markdown.extension.tables.TableHead;
import com.crystalgui.markdown.extension.tables.TableRow;
import com.crystalgui.markdown.extension.tasks.TaskListItemMarker;
import com.crystalgui.markdown.extension.tasks.TaskListItemPostProcessor;
import com.crystalgui.markdown.node.AbstractVisitor;
import com.crystalgui.markdown.node.BlockQuote;
import com.crystalgui.markdown.node.BulletList;
import com.crystalgui.markdown.node.Code;
import com.crystalgui.markdown.node.CustomBlock;
import com.crystalgui.markdown.node.CustomNode;
import com.crystalgui.markdown.node.Emphasis;
import com.crystalgui.markdown.node.FencedCodeBlock;
import com.crystalgui.markdown.node.HardLineBreak;
import com.crystalgui.markdown.node.Heading;
import com.crystalgui.markdown.node.HtmlBlock;
import com.crystalgui.markdown.node.HtmlInline;
import com.crystalgui.markdown.node.Image;
import com.crystalgui.markdown.node.IndentedCodeBlock;
import com.crystalgui.markdown.node.Link;
import com.crystalgui.markdown.node.ListBlock;
import com.crystalgui.markdown.node.ListItem;
import com.crystalgui.markdown.node.Node;
import com.crystalgui.markdown.node.OrderedList;
import com.crystalgui.markdown.node.Paragraph;
import com.crystalgui.markdown.node.SoftLineBreak;
import com.crystalgui.markdown.node.SourceSpan;
import com.crystalgui.markdown.node.StrongEmphasis;
import com.crystalgui.markdown.node.Text;
import com.crystalgui.markdown.node.ThematicBreak;
import com.crystalgui.markdown.parser.IncludeSourceSpans;
import com.crystalgui.markdown.parser.Parser;
import com.crystalgui.markdown.parser.inline.InlineContentParserFactory;
import com.crystalgui.markdown.parser.internal.util.Escaping;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads Markdown into the page it stands for, as GitHub does: CommonMark, with tables, task lists, strikethrough, alerts,
 * footnotes and bare links. HTML in it is HTML.
 *
 * <pre>{@code
 * HtmlNode page = MarkdownHtml.of("# Quests\n\nBring **five** wolf fangs.");
 * view.show(page);                                   // an HtmlView
 *
 * HtmlNode title = page.first("h1");
 * title.attribute("id");                             // "quests", as a link to #quests expects
 * title.from();                                      // 0: where it was written
 * }</pre>
 *
 * <ul>
 *   <li>Any text at all is Markdown: nothing is thrown.</li>
 *   <li>Front matter, the lines between two {@code ---} at the very top, is left out.</li>
 *   <li>Any thread, and no document needed.</li>
 * </ul>
 */
public final class MarkdownHtml {

    private static final Parser PARSER = parser(List.of());

    /**
     * GitHub's Markdown, and what {@code inlines} add to it, for {@link #of(String, Parser)}.
     *
     * <pre>{@code
     * private static final Parser JSDOC = MarkdownHtml.parser(List.of(new DocTags()));     // {@link name}
     * HtmlNode page = MarkdownHtml.of(comment, JSDOC);
     * }</pre>
     */
    public static Parser parser(List<InlineContentParserFactory> inlines) {
        return new Parser(
            List.of(new TableBlockParser.Factory(null),
                    new AlertBlockParser.Factory(Set.of("NOTE", "TIP", "IMPORTANT", "WARNING", "CAUTION"), false, false),
                    new FootnoteBlockParser.Factory(),
                    new DefinitionListParser.Factory()),
            inlines,
            List.of(new StrikethroughDelimiterProcessor(), new HighlightDelimiterProcessor()),
            List.of(new FootnoteLinkProcessor()),
            List.of(new TaskListItemPostProcessor(), new Autolinks()),
            IncludeSourceSpans.BLOCKS_AND_INLINES);
    }

    private MarkdownHtml() {
    }

    public static HtmlNode of(String text) {
        return of(text, PARSER);
    }

    /**
     * As {@link #of}, with a {@code <linkcard>} under every bare address that has a line to itself, as a chat shows a
     * link. {@code <https://...>} and {@code [words](https://...)} stay links alone.
     *
     * <pre>{@code
     * view.show(MarkdownHtml.withLinkCards("Watch this:\n\nhttps://www.youtube.com/watch?v=aqz-KE-bpKQ"));
     * }</pre>
     */
    public static HtmlNode withLinkCards(String text) {
        return of(text, PARSER, true);
    }

    /** Read by a parser of your own, from {@link #parser}. */
    public static HtmlNode of(String text, Parser parser) {
        return of(text, parser, false);
    }

    private static HtmlNode of(String text, Parser parser, boolean cards) {
        int start = pastFrontMatter(text);
        Writer writer = new Writer(start);
        String body = start == 0 ? text : text.substring(start);
        if (cards) writer.cardSource = body;
        writer.write(parser.parse(body));
        HtmlNode page = writer.page.finish();
        // What a stylesheet for Markdown looks for, GitHub's and IntelliJ's
        page.first("body").offer(new HtmlAttribute("class", "markdown-body"));
        return page;
    }

    /** The text as its parser has it, for what needs its marks too. Front matter is not told from the rest: {@link #pastFrontMatter}. */
    public static Node tree(String text) {
        return PARSER.parse(text);
    }

    private static final Pattern FIELD = Pattern.compile("\\s*(#.*\\s+)*[\\w-]+[ \\t]*:");

    /** Where the text starts: past its front matter, or 0 with none. */
    public static int pastFrontMatter(String text) {
        int at = lineEnd(text, 0);
        // A rule can be the first line too, and what is under it isn't "name: value"
        if (at < 0 || !text.substring(0, at).stripTrailing().equals("---") || !FIELD.matcher(text).region(at, text.length()).lookingAt()) return 0;
        while (at < text.length()) {
            int end = lineEnd(text, at);
            String line = text.substring(at, end < 0 ? text.length() : end).stripTrailing();
            if (line.equals("---") || line.equals("...")) return end < 0 ? text.length() : end;
            if (end < 0) return 0;
            at = end;
        }
        return 0;
    }

    /** Past the end of the line at {@code at}, or -1 where the text ends first. */
    private static int lineEnd(String text, int at) {
        int end = text.indexOf('\n', at);
        return end < 0 ? -1 : end + 1;
    }

    /** GitHub's own name for a heading, without the number that a second one gets. */
    static String anchor(String heading) {
        StringBuilder out = new StringBuilder();
        heading.strip().toLowerCase(Locale.ROOT).codePoints().forEach(c -> {
            if (c == ' ') out.append('-');
            else if (c == '-' || c == '_' || Character.isLetterOrDigit(c) || Character.getType(c) == Character.NON_SPACING_MARK) out.appendCodePoint(c);
        });
        return out.toString();
    }

    private static final class Writer extends AbstractVisitor {

        final HtmlBuilder page = new HtmlBuilder();
        private final int base;
        private final Map<String, Integer> anchors = new HashMap<>();
        private final Map<String, FootnoteDefinition> notes = new HashMap<>();
        /** The footnotes that are named, in the order they are, and how many times each. */
        private final Map<FootnoteDefinition, Integer> named = new LinkedHashMap<>();

        Writer(int base) {
            this.base = base;
        }

        void write(Node document) {
            document.accept(new AbstractVisitor() {
                @Override
                public void visit(CustomBlock block) {
                    if (block instanceof FootnoteDefinition note) notes.putIfAbsent(note.getLabel().toLowerCase(Locale.ROOT), note);
                    visitChildren(block);
                }
            });
            visitChildren(document);
            footnotes();
        }

        // ------------------------------------------------------------ places

        private static int from(Node node) {
            List<SourceSpan> spans = node.getSourceSpans();
            return spans.isEmpty() ? -1 : spans.get(0).getInputIndex();
        }

        private static int to(Node node) {
            List<SourceSpan> spans = node.getSourceSpans();
            if (spans.isEmpty()) return -1;
            SourceSpan last = spans.get(spans.size() - 1);
            return last.getInputIndex() + last.getLength();
        }

        private void at(Node node) {
            // What has none of its own is where the last thing was
            if (!node.getSourceSpans().isEmpty()) page.at(base + from(node), base + to(node));
        }

        private void inside(String tag, Node node, HtmlAttribute... attributes) {
            at(node);
            page.start(tag, attributes);
            visitChildren(node);
            at(node);
            page.end(tag);
        }

        private void block(String tag, Node node, HtmlAttribute... attributes) {
            page.line();
            inside(tag, node, attributes);
            page.line();
        }

        /** One whose blocks are on lines of their own. */
        private void container(String tag, Node node, HtmlAttribute... attributes) {
            page.line();
            at(node);
            page.start(tag, attributes).line();
            visitChildren(node);
            at(node);
            page.line().end(tag).line();
        }

        private static HtmlAttribute[] array(List<HtmlAttribute> attributes) {
            return attributes.toArray(new HtmlAttribute[0]);
        }

        // ------------------------------------------------------------ blocks

        @Override
        public void visit(Heading heading) {
            String anchor = anchor(words(heading));
            int before = anchors.merge(anchor, 1, Integer::sum) - 1;
            block("h" + heading.getLevel(), heading, new HtmlAttribute("id", before == 0 ? anchor : anchor + "-" + before));
        }

        @Override
        public void visit(Paragraph paragraph) {
            Node item = paragraph.getParent();
            if (item != null && item.getParent() instanceof ListBlock list && list.isTight()) visitChildren(paragraph);
            else {
                TaskListItemMarker task = ticked;
                ticked = null;
                if (task == null) {
                    block("p", paragraph);
                    if (cardSource != null) card(paragraph);
                    return;
                }
                page.line();
                at(paragraph);
                page.start("p");
                box(task);
                visitChildren(paragraph);
                at(paragraph);
                page.end("p").line();
            }
        }

        /** The Markdown, when bare addresses get cards. */
        private String cardSource;

        // <...> and [words](...) start with their bracket, a bare address with itself
        private void card(Paragraph paragraph) {
            if (!(paragraph.getFirstChild() instanceof Link link) || link.getNext() != null
                    || !(link.getFirstChild() instanceof Text words) || words.getNext() != null) return;
            List<SourceSpan> spans = link.getSourceSpans();
            if (spans.isEmpty()) return;
            char opens = cardSource.charAt(spans.get(0).getInputIndex());
            String to = link.getDestination();
            if (opens == '<' || opens == '[' || !to.startsWith("http://") && !to.startsWith("https://")) return;
            page.line();
            page.start("linkcard", new HtmlAttribute("href", Escaping.percentEncodeUrl(to)));
            page.end("linkcard").line();
        }

        /** A box to tick whose item's paragraph has not started yet. */
        private TaskListItemMarker ticked;

        // Straight against its words, as IntelliJ's page has it: the space in between is the stylesheet's margin
        private void box(TaskListItemMarker task) {
            at(task);
            HtmlAttribute box = new HtmlAttribute("type", "checkbox"), off = new HtmlAttribute("disabled", "");
            if (task.isChecked()) page.start("input", box, off, new HtmlAttribute("checked", ""));
            else page.start("input", box, off);
        }

        @Override
        public void visit(BlockQuote quote) {
            container("blockquote", quote);
        }

        @Override
        public void visit(BulletList list) {
            container("ul", list, tasks(list));
        }

        @Override
        public void visit(OrderedList list) {
            Integer start = list.getMarkerStartNumber();
            if (start == null || start == 1) container("ol", list, tasks(list));
            else container("ol", list, new HtmlAttribute("start", String.valueOf(start)));
        }

        /** GitHub's class for a list with boxes to tick, which has no bullets. */
        private static HtmlAttribute[] tasks(ListBlock list) {
            for (Node item = list.getFirstChild(); item != null; item = item.getNext()) {
                if (item.getFirstChild() instanceof TaskListItemMarker) return new HtmlAttribute[] {new HtmlAttribute("class", "contains-task-list")};
            }
            return new HtmlAttribute[0];
        }

        @Override
        public void visit(ListItem item) {
            boolean task = item.getFirstChild() instanceof TaskListItemMarker;
            inside("li", item, task ? new HtmlAttribute[] {new HtmlAttribute("class", "task-list-item")} : new HtmlAttribute[0]);
            page.line();
        }

        @Override
        public void visit(FencedCodeBlock code) {
            String info = code.getInfo() == null ? "" : code.getInfo().trim();
            int space = info.indexOf(' ');
            code(code, code.getLiteral(), space < 0 ? info : info.substring(0, space));
        }

        @Override
        public void visit(IndentedCodeBlock code) {
            code(code, code.getLiteral(), "");
        }

        private void code(Node node, String text, String language) {
            page.line();
            at(node);
            page.start("pre");
            if (language.isEmpty()) page.start("code");
            else page.start("code", new HtmlAttribute("class", "language-" + language));
            page.text(text).end("code").end("pre").line();
        }

        @Override
        public void visit(HtmlBlock html) {
            page.line();
            raw(html, html.getLiteral());
            page.line();
        }

        /** What would swallow the rest of the page, or run, is shown as it is written: GitHub's tag filter. */
        private static final Pattern FILTERED = Pattern.compile(
                "(?i)<(?=/?(title|textarea|style|xmp|noembed|noframes|script|plaintext)([\\s/>]|$)"
                        // An embed of a web page is let through: it is shown as a card. Closed, or it would take the rest
                        + "|iframe(?=[\\s/>]|$)(?![^>]*\\ssrc\\s*=\\s*[\"']?(https?:)?//[^>]*>\\s*</iframe))");

        private void raw(Node node, String html) {
            int from = base + from(node), done = 0;
            Matcher filtered = FILTERED.matcher(html);
            while (filtered.find()) {
                page.html(html.substring(done, filtered.start()), from + done);
                page.at(from + filtered.start(), from + filtered.end()).text("<");
                done = filtered.end();
            }
            page.html(html.substring(done), from + done);
        }

        @Override
        public void visit(ThematicBreak rule) {
            page.line();
            at(rule);
            page.start("hr").line();
        }

        @Override
        public void visit(CustomBlock block) {
            if (block instanceof TableBlock) {
                container("table", block);
            } else if (block instanceof DefinitionList) {
                container("dl", block);
            } else if (block instanceof DefinitionList.Term || block instanceof DefinitionList.Definition) {
                String tag = block instanceof DefinitionList.Term ? "dt" : "dd";
                page.line();
                at(block);
                page.start(tag);
                // Words alone are not a paragraph, as in a tight list
                if (block.getFirstChild() instanceof Paragraph only && only.getNext() == null) visitChildren(only);
                else visitChildren(block);
                page.end(tag).line();
            } else if (block instanceof Alert alert) {
                String kind = alert.getType().toLowerCase(Locale.ROOT);
                page.line();
                at(alert);
                page.start("blockquote", new HtmlAttribute("class", "markdown-alert markdown-alert-" + kind)).line();
                page.start("p", new HtmlAttribute("class", "markdown-alert-title"));
                if (alert.getFirstChild() instanceof AlertTitle title) visitChildren(title);
                else page.text(kind.substring(0, 1).toUpperCase(Locale.ROOT) + kind.substring(1));
                page.end("p").line();
                visitChildren(alert);
                at(alert);
                page.line().end("blockquote").line();
            }
            // A footnote is written where it is named, or not at all
        }

        // ------------------------------------------------------------ in a line

        @Override
        public void visit(Text text) {
            at(text);
            page.text(text.getLiteral());
        }

        @Override
        public void visit(Emphasis emphasis) {
            inside("em", emphasis);
        }

        @Override
        public void visit(StrongEmphasis strong) {
            inside("strong", strong);
        }

        @Override
        public void visit(Code code) {
            at(code);
            page.start("code").text(code.getLiteral()).end("code");
        }

        @Override
        public void visit(HtmlInline html) {
            raw(html, html.getLiteral());
        }

        @Override
        public void visit(SoftLineBreak end) {
            page.text("\n");
        }

        @Override
        public void visit(HardLineBreak end) {
            at(end);
            page.start("br").line();
        }

        @Override
        public void visit(Link link) {
            List<HtmlAttribute> attributes = new ArrayList<>();
            attributes.add(new HtmlAttribute("href", Escaping.percentEncodeUrl(link.getDestination())));
            if (link.getTitle() != null) attributes.add(new HtmlAttribute("title", link.getTitle()));
            inside("a", link, array(attributes));
        }

        @Override
        public void visit(Image image) {
            List<HtmlAttribute> attributes = new ArrayList<>();
            attributes.add(new HtmlAttribute("src", Escaping.percentEncodeUrl(image.getDestination())));
            attributes.add(new HtmlAttribute("alt", words(image)));
            if (image.getTitle() != null) attributes.add(new HtmlAttribute("title", image.getTitle()));
            at(image);
            page.start("img", array(attributes));
        }

        @Override
        public void visit(CustomNode node) {
            if (node instanceof Strikethrough) {
                inside("del", node);
            } else if (node instanceof Highlight) {
                inside("mark", node);
            } else if (node instanceof TableHead) {
                block("thead", node);
            } else if (node instanceof TableBody) {
                block("tbody", node);
            } else if (node instanceof TableRow) {
                block("tr", node);
            } else if (node instanceof TableCell cell) {
                HtmlAttribute[] align = cell.getAlignment() == null ? new HtmlAttribute[0]
                        : new HtmlAttribute[] {new HtmlAttribute("align", cell.getAlignment().name().toLowerCase(Locale.ROOT))};
                block(cell.isHeader() ? "th" : "td", cell, align);
            } else if (node instanceof TaskListItemMarker task) {
                // In a loose item it goes in its paragraph, beside the words
                if (task.getNext() instanceof Paragraph && !(task.getParent().getParent() instanceof ListBlock list && list.isTight())) ticked = task;
                else box(task);
            } else if (node instanceof FootnoteReference reference) {
                named(reference);
            }
        }

        // ------------------------------------------------------------ footnotes

        private void named(FootnoteReference reference) {
            FootnoteDefinition note = notes.get(reference.getLabel().toLowerCase(Locale.ROOT));
            at(reference);
            if (note == null) {
                page.text("[^" + reference.getLabel() + "]");
                return;
            }
            int times = named.merge(note, 1, Integer::sum);
            int number = new ArrayList<>(named.keySet()).indexOf(note) + 1;
            page.start("sup", new HtmlAttribute("class", "footnote-ref"));
            page.start("a", new HtmlAttribute("href", "#fn-" + name(note)), new HtmlAttribute("id", back(note, times)));
            // Typed, not CSS: selected and copied with the number
            page.text("[" + number + "]").end("a").end("sup");
        }

        private static String name(FootnoteDefinition note) {
            return Escaping.percentEncodeUrl(note.getLabel());
        }

        private static String back(FootnoteDefinition note, int time) {
            return "fnref-" + name(note) + (time == 1 ? "" : "-" + time);
        }

        private void footnotes() {
            if (named.isEmpty()) return;
            page.line().start("section", new HtmlAttribute("class", "footnotes")).line().start("ol").line();
            // One footnote can name another, which joins the end of the list
            for (int i = 0; i < named.size(); i++) {
                FootnoteDefinition note = new ArrayList<>(named.keySet()).get(i);
                at(note);
                page.start("li", new HtmlAttribute("id", "fn-" + name(note))).line();
                Node last = note.getLastChild();
                for (Node each = note.getFirstChild(); each != null; each = each.getNext()) {
                    if (each != last || !(each instanceof Paragraph)) {
                        each.accept(this);
                        continue;
                    }
                    at(each);
                    page.start("p");
                    visitChildren(each);
                    backs(note);
                    page.end("p").line();
                }
                if (!(last instanceof Paragraph)) backs(note);
                page.line().end("li").line();
            }
            page.end("ol").line().end("section").line();
        }

        private void backs(FootnoteDefinition note) {
            for (int time = 1; time <= named.get(note); time++) {
                page.text(" ").start("a", new HtmlAttribute("href", "#" + back(note, time)), new HtmlAttribute("class", "footnote-backref"));
                page.text("\u21A9");
                if (time > 1) page.start("sup", new HtmlAttribute("class", "footnote-ref")).text(String.valueOf(time)).end("sup");
                page.end("a");
            }
        }

        /** A node's words, as an {@code alt} or an anchor has them. */
        private static String words(Node node) {
            StringBuilder out = new StringBuilder();
            node.accept(new AbstractVisitor() {
                @Override
                public void visit(Text text) {
                    out.append(text.getLiteral());
                }

                @Override
                public void visit(Code code) {
                    out.append(code.getLiteral());
                }

                @Override
                public void visit(SoftLineBreak end) {
                    out.append('\n');
                }

                @Override
                public void visit(HardLineBreak end) {
                    out.append('\n');
                }
            });
            return out.toString();
        }
    }
}
