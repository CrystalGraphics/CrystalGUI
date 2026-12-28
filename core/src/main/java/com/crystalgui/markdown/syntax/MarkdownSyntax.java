package com.crystalgui.markdown.syntax;

import com.crystalgui.markdown.MarkdownHtml;
import com.crystalgui.markdown.extension.alerts.Alert;
import com.crystalgui.markdown.extension.footnotes.FootnoteDefinition;
import com.crystalgui.markdown.extension.footnotes.FootnoteReference;
import com.crystalgui.markdown.extension.strikethrough.Strikethrough;
import com.crystalgui.markdown.extension.tables.TableBlock;
import com.crystalgui.markdown.extension.tables.TableCell;
import com.crystalgui.markdown.node.AbstractVisitor;
import com.crystalgui.markdown.node.Block;
import com.crystalgui.markdown.node.BlockQuote;
import com.crystalgui.markdown.node.BulletList;
import com.crystalgui.markdown.node.Code;
import com.crystalgui.markdown.node.CustomBlock;
import com.crystalgui.markdown.node.CustomNode;
import com.crystalgui.markdown.node.Emphasis;
import com.crystalgui.markdown.node.FencedCodeBlock;
import com.crystalgui.markdown.node.Heading;
import com.crystalgui.markdown.node.HtmlBlock;
import com.crystalgui.markdown.node.HtmlInline;
import com.crystalgui.markdown.node.Image;
import com.crystalgui.markdown.node.IndentedCodeBlock;
import com.crystalgui.markdown.node.Link;
import com.crystalgui.markdown.node.LinkReferenceDefinition;
import com.crystalgui.markdown.node.ListBlock;
import com.crystalgui.markdown.node.ListItem;
import com.crystalgui.markdown.node.Node;
import com.crystalgui.markdown.node.OrderedList;
import com.crystalgui.markdown.node.Paragraph;
import com.crystalgui.markdown.node.SourceSpan;
import com.crystalgui.markdown.node.StrongEmphasis;
import com.crystalgui.markdown.node.Text;
import com.crystalgui.markdown.node.ThematicBreak;
import com.crystalgui.text.Change;
import com.crystalgui.text.syntax.CodeAreas.Area;
import com.crystalgui.text.syntax.CodeAreas.Kind;
import com.crystalgui.text.syntax.Language;
import com.crystalgui.text.syntax.SyntaxToken;
import com.crystalgui.widget.text.SyntaxHighlighting;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One reading of a Markdown text: a name for each piece to colour, the areas behind its code and quotes, and what folds.
 *
 * <p>Which piece has which name is IntelliJ's ({@code MarkdownHighlightingAnnotator}, {@code MarkdownSyntaxHighlighter},
 * {@code MarkdownBackgroundHighlightingPassFactory} and {@code MarkdownFoldingBuilder}, Apache 2.0): a mark such as
 * {@code **} has only its own, and words have those of everything they are in.</p>
 *
 * @param tokens   those of what is outside before those of what is in it, which are laid over them
 * @param folds    first and last rows
 * @param embedded the colours of each piece in another language, kept for the next reading
 */
record MarkdownSyntax(List<SyntaxToken> tokens, List<Area> areas, List<int[]> folds, Map<Embedded, List<SyntaxToken>> embedded) {

    record Embedded(String language, String text) {
    }

    static MarkdownSyntax read(String text, @Nullable MarkdownSyntax last) {
        Reader reader = new Reader(text, last == null ? Map.of() : last.embedded);
        reader.read();
        return new MarkdownSyntax(reader.tokens(), reader.areas, reader.folds, reader.embedded);
    }

    /** This one where {@code change} leaves it. What the change cuts through grows or shrinks by it. */
    MarkdownSyntax moved(Change change) {
        List<SyntaxToken> moved = new ArrayList<>(tokens.size());
        for (SyntaxToken each : tokens) {
            int from = moved(each.start(), change, false), to = moved(each.end(), change, true);
            if (to <= from) continue;
            moved.add(from == each.start() && to == each.end() ? each : new SyntaxToken(from, to, each.name()));
        }
        List<Area> areasMoved = new ArrayList<>(areas.size());
        for (Area each : areas) {
            int from = moved(each.from(), change, false), to = moved(each.to(), change, true);
            if (to > from) areasMoved.add(new Area(from, to, each.kind()));
        }
        return new MarkdownSyntax(moved, areasMoved, folds, embedded);
    }

    private static int moved(int at, Change change, boolean end) {
        if (at < change.from() || at == change.from() && end) return at;
        if (at >= change.to()) return at + change.delta();
        return end ? change.from() : change.to() + change.delta();
    }

    /** From the first to the last place that is not as {@code before} had it, or null for nowhere. */
    @Nullable
    int[] differsFrom(@Nullable MarkdownSyntax before) {
        int[] range = {Integer.MAX_VALUE, -1};
        List<SyntaxToken> had = before == null ? List.of() : before.tokens;
        List<Area> hadAreas = before == null ? List.of() : before.areas;
        for (SyntaxToken each : only(tokens, had)) widen(range, each.start(), each.end());
        for (SyntaxToken each : only(had, tokens)) widen(range, each.start(), each.end());
        for (Area each : only(areas, hadAreas)) widen(range, each.from(), each.to());
        for (Area each : only(hadAreas, areas)) widen(range, each.from(), each.to());
        return range[1] < 0 ? null : range;
    }

    private static <T> List<T> only(List<T> in, List<T> notIn) {
        Set<T> others = new HashSet<>(notIn);
        List<T> only = new ArrayList<>();
        for (T each : in) if (!others.contains(each)) only.add(each);
        return only;
    }

    private static void widen(int[] range, int from, int to) {
        range[0] = Math.min(range[0], from);
        range[1] = Math.max(range[1], to);
    }

    /** What colours a character, by the innermost piece it is in. */
    private enum Colour {
        NONE(""), MARKER("markdown.marker"), LIST_MARKER("markdown.marker.list"), QUOTE_MARKER("markdown.marker.quote"),
        FENCE_LANGUAGE("markdown.language"), CODE_SPAN("markdown.code.span"), CODE_BLOCK("markdown.code.block"),
        CODE_FENCE("markdown.code.fence"), LINK("markdown.link"), ADDRESS("markdown.link.address"), LABEL("markdown.link.label"),
        TITLE("markdown.link.title"), AUTOLINK("markdown.link.bare"), FOOTNOTE("markdown.footnote"),
        NOTE("markdown.alert.note"), TIP("markdown.alert.tip"), IMPORTANT("markdown.alert.important"),
        WARNING("markdown.alert.warning"), CAUTION("markdown.alert.caution");

        final String token;

        Colour(String token) {
            this.token = token;
        }
    }

    // What else a character is in: a heading's level in the low bits
    private static final int HEADING = 7, LINK_TEXT = 8, STRONG = 16, EMPHASIS = 32, STRUCK = 64;

    private static final class Reader extends AbstractVisitor {

        /** {@code [words]} that no definition gives an address: IntelliJ colours it as one that has it. */
        private static final Pattern LABEL = Pattern.compile("(?<!\\\\)\\[(?![ xX]?])[^\\[\\]\\n]+]");

        final List<Area> areas = new ArrayList<>();
        final List<int[]> folds = new ArrayList<>();
        private int contents = -1;
        final Map<Embedded, List<SyntaxToken>> embedded = new HashMap<>();

        private final String text;
        private final Map<Embedded, List<SyntaxToken>> known;
        private final byte[] colours;
        private final byte[] within;
        private final List<SyntaxToken> inside = new ArrayList<>();
        private final int[] lines;
        private int base;
        private boolean quoted;

        Reader(String text, Map<Embedded, List<SyntaxToken>> known) {
            this.text = text;
            this.known = known;
            this.colours = new byte[text.length()];
            this.within = new byte[text.length()];
            int count = 1;
            for (int i = 0; i < text.length(); i++) if (text.charAt(i) == '\n') count++;
            this.lines = new int[count];
            for (int i = 0, line = 1; i < text.length(); i++) if (text.charAt(i) == '\n') lines[line++] = i + 1;
        }

        void read() {
            base = MarkdownHtml.pastFrontMatter(text);
            if (base > 0) frontMatter();
            Node document = MarkdownHtml.tree(text.substring(base));
            visitChildren(document);
            sections(document);
        }

        private void frontMatter() {
            int open = text.indexOf('\n'), close = text.lastIndexOf('\n', Math.max(0, base - 2)) + 1;
            paint(0, open, Colour.LIST_MARKER);
            paint(close, base, Colour.LIST_MARKER);
            embed(FenceLanguages.of("yaml"), open + 1, close);
            fold(0, base);
        }

        // ------------------------------------------------------------ painting

        private int from(Node node) {
            List<SourceSpan> spans = node.getSourceSpans();
            return spans.isEmpty() ? -1 : base + spans.get(0).getInputIndex();
        }

        private int to(Node node) {
            List<SourceSpan> spans = node.getSourceSpans();
            return spans.isEmpty() ? -1 : to(spans.get(spans.size() - 1));
        }

        private int from(SourceSpan span) {
            return base + span.getInputIndex();
        }

        private int to(SourceSpan span) {
            return Math.min(text.length(), from(span) + span.getLength());
        }

        private void paint(int from, int to, Colour colour) {
            if (from >= 0 && to > from) Arrays.fill(colours, from, Math.min(to, text.length()), (byte) colour.ordinal());
        }

        private void paint(Node node, Colour colour) {
            for (SourceSpan each : node.getSourceSpans()) paint(from(each), to(each), colour);
        }

        /** A mark: its own colour, and nothing of what it is in. */
        private void mark(int from, int to, Colour colour) {
            if (from < 0 || to <= from) return;
            paint(from, to, colour);
            Arrays.fill(within, from, Math.min(to, text.length()), (byte) 0);
        }

        private void put(Node node, int in) {
            for (SourceSpan each : node.getSourceSpans()) put(from(each), to(each), in);
        }

        private void put(int from, int to, int in) {
            for (int i = Math.max(0, from); i < to; i++) within[i] |= (byte) in;
        }

        private int skip(int at, int end, String chars) {
            while (at < end && chars.indexOf(text.charAt(at)) >= 0) at++;
            return at;
        }

        /** Colours {@code from} to {@code to} as {@code language}, which can be null. */
        private boolean embed(@Nullable Language language, int from, int to) {
            if (language == null || to <= from) return false;
            for (SyntaxToken each : colouredAs(language, text.substring(from, to))) {
                inside.add(new SyntaxToken(from + each.start(), from + each.end(), each.name()));
            }
            return true;
        }

        private List<SyntaxToken> colouredAs(Language language, String code) {
            Embedded key = new Embedded(language.name(), code);
            List<SyntaxToken> tokens = embedded.get(key);
            if (tokens == null) tokens = known.get(key);
            if (tokens == null) tokens = List.copyOf(SyntaxHighlighting.tokenize(code, language));
            embedded.put(key, tokens);
            return tokens;
        }

        List<SyntaxToken> tokens() {
            List<List<SyntaxToken>> layers = new ArrayList<>();
            for (int i = 0; i < 6; i++) layers.add(new ArrayList<>());
            int start = 0;
            for (int i = 1; i <= text.length(); i++) {
                if (i < text.length() && colours[i] == colours[start] && within[i] == within[start]) continue;
                int in = within[start];
                Colour colour = Colour.values()[colours[start]];
                if ((in & HEADING) != 0) layers.get(0).add(new SyntaxToken(start, i, "markdown.heading." + (in & HEADING)));
                if ((in & LINK_TEXT) != 0) layers.get(1).add(new SyntaxToken(start, i, "markdown.link.text"));
                if (colour != Colour.NONE) layers.get(2).add(new SyntaxToken(start, i, colour.token));
                if ((in & STRONG) != 0) layers.get(3).add(new SyntaxToken(start, i, "markdown.strong"));
                if ((in & EMPHASIS) != 0) layers.get(4).add(new SyntaxToken(start, i, "markdown.emphasis"));
                if ((in & STRUCK) != 0) layers.get(5).add(new SyntaxToken(start, i, "markdown.struck"));
                start = i;
            }
            List<SyntaxToken> all = new ArrayList<>();
            for (List<SyntaxToken> each : layers) all.addAll(each);
            all.addAll(inside);
            return all;
        }

        // ------------------------------------------------------------ folds

        private int row(int at) {
            int found = Arrays.binarySearch(lines, at);
            return found >= 0 ? found : -found - 2;
        }

        private void fold(int from, int to) {
            int end = to;
            while (end > from && Character.isWhitespace(text.charAt(end - 1))) end--;
            if (from >= 0 && row(end) > row(from)) folds.add(new int[] {row(from), row(end)});
        }

        /** Each heading, as far as the next that is not under it. */
        private void sections(Node document) {
            for (Node each = document.getFirstChild(); each != null; each = each.getNext()) {
                if (!(each instanceof Heading heading)) continue;
                Node next = each.getNext();
                while (next != null && !(next instanceof Heading other && other.getLevel() <= heading.getLevel())) next = next.getNext();
                fold(from(heading), next == null ? text.length() : from(next));
            }
        }

        // ------------------------------------------------------------ blocks

        @Override
        public void visit(Heading heading) {
            List<SourceSpan> spans = heading.getSourceSpans();
            if (spans.isEmpty()) return;
            int from = from(heading), to = to(heading), start = skip(from, to, " \t"), hashes = skip(start, to, "#");
            put(heading, heading.getLevel());
            if (hashes > start && spans.size() == 1) {
                mark(start, hashes, Colour.MARKER);
                int end = to;
                while (end > hashes && " \t".indexOf(text.charAt(end - 1)) >= 0) end--;
                int closing = end;
                while (closing > hashes && text.charAt(closing - 1) == '#') closing--;
                // Closed only by those that stand alone
                if (closing < end && " \t".indexOf(text.charAt(closing - 1)) >= 0) mark(closing, end, Colour.MARKER);
            } else {
                SourceSpan line = spans.get(spans.size() - 1);
                mark(from(line), to(line), Colour.MARKER);
            }
            visitChildren(heading);
        }

        @Override
        public void visit(Paragraph paragraph) {
            Block in = paragraph.getParent();
            boolean only = in instanceof BlockQuote && in.getFirstChild() == paragraph && paragraph.getNext() == null;
            if (!only) fold(from(paragraph), to(paragraph));
            visitChildren(paragraph);
        }

        @Override
        public void visit(BlockQuote quote) {
            quote(quote);
        }

        private void quote(Block quote) {
            int start = -1;
            for (SourceSpan each : quote.getSourceSpans()) {
                int at = skip(from(each), to(each), " \t");
                if (start < 0) {
                    // One that became an alert starts past its mark
                    int before = at - 1;
                    while (before >= 0 && text.charAt(before) == ' ') before--;
                    if (text.startsWith("[!", at) && before >= 0 && text.charAt(before) == '>') at = before;
                    start = at;
                }
                // A line can carry on a paragraph without its mark
                if (at < to(each) && text.charAt(at) == '>') mark(at, at + 1, Colour.QUOTE_MARKER);
            }
            if (start >= 0) fold(start, to(quote));
            boolean outermost = !quoted;
            if (outermost && start >= 0) areas.add(new Area(start, to(quote), Kind.QUOTE));
            quoted = true;
            visitChildren(quote);
            quoted = !outermost;
        }

        @Override
        public void visit(BulletList list) {
            list(list);
        }

        @Override
        public void visit(OrderedList list) {
            list(list);
        }

        private void list(ListBlock list) {
            // One in an item folds from the item's own line
            Node around = list.getParent() instanceof ListItem item ? item : list;
            fold(from(around), to(around));
            visitChildren(list);
        }

        @Override
        public void visit(ListItem item) {
            int from = skip(from(item), to(item), " \t"), end = skip(from, to(item), "0123456789");
            if (from >= 0) mark(from, Math.min(end + 1, to(item)), Colour.LIST_MARKER);
            visitChildren(item);
        }

        @Override
        public void visit(FencedCodeBlock code) {
            List<SourceSpan> spans = code.getSourceSpans();
            if (spans.isEmpty()) return;
            String fence = code.getFenceCharacter();
            int from = skip(from(code), to(spans.get(0)), " \t"), opened = skip(from, to(spans.get(0)), fence);
            mark(from, opened, Colour.MARKER);
            mark(opened, to(spans.get(0)), Colour.FENCE_LANGUAGE);
            boolean closed = code.getClosingFenceLength() != null && spans.size() > 1;
            int last = closed ? spans.size() - 1 : spans.size();
            if (closed) mark(from(spans.get(last)), to(spans.get(last)), Colour.MARKER);
            areas.add(new Area(from, to(code), Kind.CODE));
            fold(from, to(code));

            String info = code.getInfo() == null ? "" : code.getInfo().trim();
            Language language = FenceLanguages.of(info.split("[\\s{,]", 2)[0]);
            if (language == null) {
                for (int i = 1; i < last; i++) paint(from(spans.get(i)), to(spans.get(i)), Colour.CODE_FENCE);
                return;
            }
            // The code is its lines without what they are indented by, so each of its tokens is put back a line at a time
            String literal = code.getLiteral();
            List<SyntaxToken> tokens = colouredAs(language, literal);
            int[] starts = new int[last + 1], places = new int[last + 1];
            int count = 0;
            for (int i = 1, at = 0; i < last && at <= literal.length(); i++) {
                int end = literal.indexOf('\n', at);
                if (end < 0) end = literal.length();
                starts[count] = at;
                places[count++] = to(spans.get(i)) - (end - at);
                at = end + 1;
            }
            starts[count] = literal.length() + 1;
            for (SyntaxToken each : tokens) {
                int line = Arrays.binarySearch(starts, 0, count + 1, each.start());
                if (line < 0) line = -line - 2;
                for (; line < count && starts[line] < each.end(); line++) {
                    int a = Math.max(each.start(), starts[line]), b = Math.min(each.end(), starts[line + 1] - 1);
                    if (b > a) inside.add(new SyntaxToken(places[line] + a - starts[line], places[line] + b - starts[line], each.name()));
                }
            }
        }

        @Override
        public void visit(IndentedCodeBlock code) {
            paint(code, Colour.CODE_BLOCK);
        }

        @Override
        public void visit(HtmlBlock html) {
            embed(html(), from(html), to(html));
            // A table of contents is between two of the same comment
            if (html.getLiteral().trim().equals("<!-- TOC -->")) {
                if (contents >= 0) fold(contents, to(html));
                contents = contents < 0 ? from(html) : -1;
            }
        }

        @Nullable
        private static Language html() {
            return FenceLanguages.of("html");
        }

        @Override
        public void visit(ThematicBreak rule) {
            mark(from(rule), to(rule), Colour.MARKER);
        }

        @Override
        public void visit(LinkReferenceDefinition definition) {
            int from = text.indexOf('[', Math.max(0, from(definition))), to = to(definition);
            if (from < 0 || from >= to) return;
            int end = closing(from, to);
            paint(from, end, Colour.LABEL);
            addressAndTitle(Math.min(end + 1, to), to);
        }

        @Override
        public void visit(CustomBlock block) {
            if (block instanceof Alert alert) {
                quote(alert);
                int from = text.indexOf("[!", Math.max(0, from(alert))), end = from < 0 ? -1 : text.indexOf(']', from);
                if (end >= 0) mark(from, end + 1, Colour.valueOf(alert.getType().toUpperCase(Locale.ROOT)));
                return;
            }
            if (block instanceof TableBlock) {
                List<SourceSpan> rows = block.getSourceSpans();
                for (SourceSpan each : rows) mark(from(each), to(each), Colour.MARKER);
                fold(from(block), to(block));
            } else if (block instanceof FootnoteDefinition note) {
                paint(note, Colour.FOOTNOTE);
                int from = text.indexOf('[', Math.max(0, from(note)));
                if (from >= 0) paint(from, closing(from, to(note)), Colour.LABEL);
            }
            visitChildren(block);
        }

        // ------------------------------------------------------------ in a line

        @Override
        public void visit(CustomNode node) {
            if (node instanceof Strikethrough) {
                put(node, STRUCK);
            } else if (node instanceof TableCell) {
                // All of a table is a mark but its cells
                paint(node, Colour.NONE);
            } else if (node instanceof FootnoteReference) {
                paint(node, Colour.LABEL);
            }
            visitChildren(node);
        }

        @Override
        public void visit(Text words) {
            for (SourceSpan each : words.getSourceSpans()) {
                Matcher label = LABEL.matcher(text).region(from(each), to(each)).useTransparentBounds(true);
                while (label.find()) paint(label.start(), label.end(), Colour.LABEL);
            }
        }

        @Override
        public void visit(Emphasis emphasis) {
            put(emphasis, EMPHASIS);
            mark(from(emphasis), from(emphasis) + 1, Colour.MARKER);
            mark(to(emphasis) - 1, to(emphasis), Colour.MARKER);
            visitChildren(emphasis);
        }

        @Override
        public void visit(StrongEmphasis strong) {
            put(strong, STRONG);
            mark(from(strong), from(strong) + 2, Colour.MARKER);
            mark(to(strong) - 2, to(strong), Colour.MARKER);
            visitChildren(strong);
        }

        @Override
        public void visit(Code code) {
            int from = from(code), to = to(code);
            if (from < 0) return;
            int ticks = skip(from, to, "`") - from;
            paint(code, Colour.CODE_SPAN);
            mark(from, from + ticks, Colour.MARKER);
            mark(to - ticks, to, Colour.MARKER);
        }

        @Override
        public void visit(HtmlInline tag) {
            embed(html(), from(tag), to(tag));
        }

        @Override
        public void visit(Link link) {
            link(link, from(link));
        }

        @Override
        public void visit(Image image) {
            link(image, from(image) + 1);
        }

        private void link(Node link, int from) {
            int to = to(link);
            if (from < 0 || from >= to) return;
            char first = text.charAt(from);
            if (first != '[') {
                if (first == '<') paint(from + 1, to - 1, Colour.AUTOLINK);
                else paint(from, to, Colour.AUTOLINK);
                return;
            }
            Node last = link.getLastChild();
            int end = text.indexOf(']', last == null || to(last) < 0 ? from : to(last)) + 1;
            if (end <= 0 || end > to) end = closing(from, to);
            if (end < to && text.charAt(end) == '(') {
                paint(end, to, Colour.LINK);
                addressAndTitle(end + 1, to - 1);
            } else if (end < to) {
                paint(end, to, Colour.LABEL);
            }
            boolean named = end >= to || to - end == 2 && text.charAt(end) == '[';
            if (named) paint(from, end, Colour.LABEL);
            else put(from, end, LINK_TEXT);
            visitChildren(link);
        }

        private void addressAndTitle(int from, int to) {
            int at = skip(from, to, " \t\n"), end = at;
            if (at < to && text.charAt(at) == '<') {
                while (end < to && text.charAt(end) != '>') end++;
                end = Math.min(end + 1, to);
            } else {
                while (end < to && !Character.isWhitespace(text.charAt(end))) end++;
            }
            paint(at, end, Colour.ADDRESS);
            int title = skip(end, to, " \t\n"), last = to;
            while (last > title && Character.isWhitespace(text.charAt(last - 1))) last--;
            paint(title, last, Colour.TITLE);
        }

        /** Past the bracket that closes the one at {@code from}. */
        private int closing(int from, int to) {
            int depth = 0;
            for (int i = from; i < to; i++) {
                char c = text.charAt(i);
                if (c == '\\') i++;
                else if (c == '[') depth++;
                else if (c == ']' && --depth == 0) return i + 1;
            }
            return to;
        }
    }
}
