package com.crystalgui.html.parser;

import com.crystalgui.html.tree.HtmlNode;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

import static com.crystalgui.html.parser.HtmlElementStack.html;

/**
 * Makes a page's tree of its tokens, with everything a browser puts right on the way: tags left out, closed in the wrong
 * order, or written where they can't be. A port of Blink's {@code html_tree_builder.cc} (BSD-2-Clause, © 2010 Google Inc.,
 * 2011, 2014 Apple Inc.), which is the HTML standard's <i>tree construction</i>, mode for mode. It leaves out what runs
 * scripts, submits forms and takes shadow roots.
 */
final class HtmlTreeBuilder {

    private enum Mode {
        INITIAL, BEFORE_HTML, BEFORE_HEAD, IN_HEAD, IN_HEAD_NOSCRIPT, AFTER_HEAD, TEMPLATE, IN_BODY, TEXT, IN_TABLE, IN_TABLE_TEXT,
        IN_CAPTION, IN_COLUMNS, IN_TABLE_BODY, IN_ROW, IN_CELL, AFTER_BODY, IN_FRAMESET, AFTER_FRAMESET, AFTER_AFTER_BODY,
        AFTER_AFTER_FRAMESET
    }

    private static final int OUTER_TURNS = 8, INNER_TURNS = 3;

    private HtmlTokenizer tokenizer;
    private final HtmlConstructionSite tree;
    private final HtmlElementStack open;
    private final boolean scripting;
    /** The element a fragment is for. */
    @Nullable
    private final HtmlNode context;
    private final Deque<Mode> templates = new ArrayDeque<>();
    private Mode mode = Mode.INITIAL, original = Mode.INITIAL;
    private boolean framesetOk = true, skipNewline, quirks;
    private final StringBuilder tableText = new StringBuilder();

    HtmlTreeBuilder(HtmlTokenizer tokenizer, HtmlNode page, @Nullable HtmlNode context, boolean scripting) {
        this.tokenizer = tokenizer;
        this.scripting = scripting;
        this.context = context;
        this.tree = new HtmlConstructionSite(page);
        this.open = tree.open;
        if (context != null) {
            open.push(page);
            if (context.is("template")) templates.push(Mode.TEMPLATE);
            if (context.is("form")) tree.form = context;
            resetMode();
            HtmlTokenizer.Mode read = html(context) ? textMode(context.name()) : null;
            if (read != null) tokenizer.read(read, null);
        }
    }

    void build() {
        HtmlToken end = read();
        finish(end);
    }

    /** Every token of the text but its end, which it returns. */
    private HtmlToken read() {
        while (true) {
            HtmlNode adjusted = open.isEmpty() ? null : adjusted();
            tokenizer.foreign = adjusted != null && !html(adjusted);
            HtmlToken token = tokenizer.next();
            if (token.type == HtmlToken.Type.EOF) return token;
            take(token);
        }
    }

    /** One token, whoever made it. */
    void take(HtmlToken token) {
        tree.reading(token);
        process(token);
    }

    /** A piece of the page's text, in the middle of it. What it leaves open stays so, except a tag whose text is read whole. */
    void take(HtmlTokenizer piece) {
        tokenizer = piece;
        read();
        if (mode != Mode.TEXT) return;
        open.pop();
        mode = original;
    }

    void finish(HtmlToken end) {
        take(end);
        while (!open.isEmpty()) open.pop();
    }

    /** How the text inside {@code tag} is read, where not as a page's. */
    @Nullable
    private HtmlTokenizer.Mode textMode(String tag) {
        return switch (tag) {
            case "title", "textarea" -> HtmlTokenizer.Mode.RCDATA;
            case "style", "xmp", "iframe", "noembed", "noframes" -> HtmlTokenizer.Mode.RAWTEXT;
            case "noscript" -> scripting ? HtmlTokenizer.Mode.RAWTEXT : null;
            case "script" -> HtmlTokenizer.Mode.SCRIPT;
            case "plaintext" -> HtmlTokenizer.Mode.PLAINTEXT;
            default -> null;
        };
    }

    private HtmlNode adjusted() {
        return context != null && open.depth() == 1 ? context : tree.current();
    }

    private void process(HtmlToken token) {
        if (inForeign(token)) {
            foreign(token);
            return;
        }
        switch (token.type) {
            case TEXT -> characters(token.data);
            case START -> {
                skipNewline = false;
                start(token);
            }
            case END -> {
                skipNewline = false;
                end(token);
            }
            case COMMENT, INSTRUCTION -> {
                skipNewline = false;
                comment(token);
            }
            case DOCTYPE -> doctype(token);
            case EOF -> eof();
        }
    }

    private void doctype(HtmlToken token) {
        if (mode == Mode.IN_TABLE_TEXT) flushTableText();
        if (mode != Mode.INITIAL) return;
        String id = token.publicId == null ? "" : token.publicId, system = token.systemId == null ? "" : token.systemId;
        tree.page.append(HtmlNode.doctype(token.name, id, system).at(token.from, token.to));
        quirks = token.forceQuirks || HtmlQuirks.quirky(token.name, id, token.systemId);
        mode = Mode.BEFORE_HTML;
    }

    private void comment(HtmlToken token) {
        switch (mode) {
            case INITIAL, BEFORE_HTML, AFTER_AFTER_BODY, AFTER_AFTER_FRAMESET -> tree.comment(token, tree.page);
            case AFTER_BODY -> tree.comment(token, open.root());
            default -> {
                if (mode == Mode.IN_TABLE_TEXT) flushTableText();
                tree.comment(token, null);
            }
        }
    }

    // ── Tags that weren't written ───────────────────────────────────────────────

    private void fakeStart(String tag) {
        start(HtmlToken.start(tag));
    }

    private void fakeEnd(String tag) {
        end(HtmlToken.end(tag));
    }

    private void closeP() {
        if (open.inButtonScope("p")) fakeEnd("p");
    }

    private void defaultInitial() {
        if (context == null) quirks = true;
        mode = Mode.BEFORE_HTML;
    }

    private void defaultBeforeHtml() {
        insertHtml(HtmlToken.start("html"));
    }

    private void insertHtml(HtmlToken token) {
        HtmlNode html = tree.create(HtmlNode.Space.HTML, token);
        tree.page.append(html);
        open.push(html);
        mode = Mode.BEFORE_HEAD;
    }

    private void defaultBeforeHead() {
        fakeStart("head");
    }

    private void defaultInHead() {
        fakeEnd("head");
    }

    private void defaultInNoscript() {
        fakeEnd("noscript");
    }

    private void defaultAfterHead() {
        fakeStart("body");
        framesetOk = true;
    }

    // ── Start tags ──────────────────────────────────────────────────────────────

    private static boolean columnish(String tag) {
        return tag.equals("caption") || tag.equals("col") || tag.equals("colgroup");
    }

    private static boolean section(String tag) {
        return tag.equals("tbody") || tag.equals("thead") || tag.equals("tfoot");
    }

    private static boolean cell(String tag) {
        return tag.equals("td") || tag.equals("th");
    }

    private void start(HtmlToken token) {
        String tag = token.name;
        switch (mode) {
            case INITIAL -> {
                defaultInitial();
                start(token);
            }
            case BEFORE_HTML -> {
                if (tag.equals("html")) insertHtml(token);
                else {
                    defaultBeforeHtml();
                    start(token);
                }
            }
            case BEFORE_HEAD -> {
                if (tag.equals("html")) htmlAgain(token);
                else if (tag.equals("head")) {
                    tree.head = tree.insert(token);
                    mode = Mode.IN_HEAD;
                } else {
                    defaultBeforeHead();
                    start(token);
                }
            }
            case IN_HEAD -> {
                if (startInHead(token)) return;
                defaultInHead();
                start(token);
            }
            case AFTER_HEAD -> {
                switch (tag) {
                    case "html" -> htmlAgain(token);
                    case "body" -> {
                        framesetOk = false;
                        tree.insert(token);
                        mode = Mode.IN_BODY;
                    }
                    case "frameset" -> {
                        tree.insert(token);
                        mode = Mode.IN_FRAMESET;
                    }
                    case "base", "basefont", "bgsound", "link", "meta", "noframes", "script", "style", "template", "title" -> {
                        open.push(tree.head);
                        startInHead(token);
                        open.remove(tree.head);
                    }
                    case "head" -> {
                    }
                    default -> {
                        defaultAfterHead();
                        start(token);
                    }
                }
            }
            case IN_BODY -> startInBody(token);
            case IN_TABLE -> startInTable(token);
            case IN_CAPTION -> {
                if (columnish(tag) || section(tag) || cell(tag) || tag.equals("tr")) {
                    if (endCaption()) start(token);
                } else {
                    startInBody(token);
                }
            }
            case IN_COLUMNS -> {
                switch (tag) {
                    case "html" -> htmlAgain(token);
                    case "col" -> tree.insertClosed(HtmlNode.Space.HTML, token);
                    case "template" -> startTemplate(token);
                    default -> {
                        if (endColumns()) start(token);
                    }
                }
            }
            case IN_TABLE_BODY -> {
                if (tag.equals("tr")) {
                    open.popUntil(HtmlElementStack::bodyScope);
                    tree.insert(token);
                    mode = Mode.IN_ROW;
                } else if (cell(tag)) {
                    fakeStart("tr");
                    start(token);
                } else if (columnish(tag) || section(tag)) {
                    if (!open.sectionInTableScope()) return;
                    open.popUntil(HtmlElementStack::bodyScope);
                    fakeEnd(tree.current().name());
                    start(token);
                } else {
                    startInTable(token);
                }
            }
            case IN_ROW -> {
                if (cell(tag)) {
                    open.popUntil(HtmlElementStack::rowScope);
                    tree.insert(token);
                    mode = Mode.IN_CELL;
                    tree.formatting.mark();
                } else if (tag.equals("tr") || columnish(tag) || section(tag)) {
                    if (endRow()) start(token);
                } else {
                    startInTable(token);
                }
            }
            case IN_CELL -> {
                if (columnish(tag) || cell(tag) || tag.equals("tr") || section(tag)) {
                    if (!open.inTableScope("td") && !open.inTableScope("th")) return;
                    closeCell();
                    start(token);
                } else {
                    startInBody(token);
                }
            }
            case AFTER_BODY, AFTER_AFTER_BODY -> {
                if (tag.equals("html")) htmlAgain(token);
                else {
                    mode = Mode.IN_BODY;
                    start(token);
                }
            }
            case IN_HEAD_NOSCRIPT -> {
                switch (tag) {
                    case "html" -> htmlAgain(token);
                    case "basefont", "bgsound", "link", "meta", "noframes", "style" -> startInHead(token);
                    case "head", "noscript" -> {
                    }
                    default -> {
                        defaultInNoscript();
                        process(token);
                    }
                }
            }
            case IN_FRAMESET -> {
                switch (tag) {
                    case "html" -> htmlAgain(token);
                    case "frameset" -> tree.insert(token);
                    case "frame" -> tree.insertClosed(HtmlNode.Space.HTML, token);
                    case "noframes" -> startInHead(token);
                    default -> {
                    }
                }
            }
            case AFTER_FRAMESET, AFTER_AFTER_FRAMESET -> {
                if (tag.equals("html")) htmlAgain(token);
                else if (tag.equals("noframes")) startInHead(token);
            }
            case IN_TABLE_TEXT -> {
                flushTableText();
                start(token);
            }
            case TEMPLATE -> {
                switch (tag) {
                    case "template" -> startTemplate(token);
                    case "base", "basefont", "bgsound", "link", "meta", "noframes", "script", "style", "title" -> startInHead(token);
                    default -> {
                        mode = tag.equals("col") ? Mode.IN_COLUMNS
                                : tag.equals("caption") || tag.equals("colgroup") || section(tag) ? Mode.IN_TABLE
                                : tag.equals("tr") ? Mode.IN_TABLE_BODY : cell(tag) ? Mode.IN_ROW : Mode.IN_BODY;
                        templates.pop();
                        templates.push(mode);
                        start(token);
                    }
                }
            }
            case TEXT -> throw new IllegalStateException("a tag inside " + tree.current());
        }
    }

    private void htmlAgain(HtmlToken token) {
        if (open.topmost("template") < 0 && context == null) tree.merge(token, open.root());
    }

    private boolean startInHead(HtmlToken token) {
        switch (token.name) {
            case "html" -> htmlAgain(token);
            case "base", "basefont", "bgsound", "link", "meta" -> tree.insertClosed(HtmlNode.Space.HTML, token);
            case "title", "noframes", "style", "script" -> startText(token);
            case "noscript" -> {
                if (scripting) startText(token);
                else {
                    tree.insert(token);
                    mode = Mode.IN_HEAD_NOSCRIPT;
                }
            }
            case "template" -> startTemplate(token);
            case "head" -> {
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** An element whose text holds no tags but its own end. */
    private void startText(HtmlToken token) {
        tokenizer.read(textMode(token.name), token.name);
        original = mode;
        mode = Mode.TEXT;
        tree.insert(token);
    }

    private void startTemplate(HtmlToken token) {
        tree.formatting.mark();
        tree.insert(token);
        framesetOk = false;
        mode = Mode.TEMPLATE;
        templates.push(mode);
    }

    private void startInBody(HtmlToken token) {
        String tag = token.name;
        switch (tag) {
            case "html" -> htmlAgain(token);
            case "base", "basefont", "bgsound", "link", "meta", "noframes", "script", "style", "title", "template" -> startInHead(token);
            case "body" -> {
                if (open.body == null || open.depth() == 1 || open.topmost("template") >= 0) return;
                framesetOk = false;
                tree.merge(token, open.body);
            }
            case "frameset" -> {
                if (open.body == null || open.depth() == 1 || !framesetOk) return;
                open.body.remove();
                open.popUntilPopped(open.body);
                tree.insert(token);
                mode = Mode.IN_FRAMESET;
            }
            case "address", "article", "aside", "blockquote", "center", "details", "dialog", "dir", "div", "dl", "fieldset",
                 "figcaption", "figure", "footer", "header", "hgroup", "main", "menu", "nav", "ol", "p", "search", "section",
                 "summary", "ul" -> {
                closeP();
                tree.insert(token);
            }
            case "li", "dd", "dt" -> startItem(token);
            case "input" -> {
                if (context != null && context.is("select")) return;
                if (open.inScope("select")) fakeEnd("select");
                tree.reconstruct();
                tree.insertClosed(HtmlNode.Space.HTML, token);
                if (!"hidden".equalsIgnoreCase(token.attribute("type"))) framesetOk = false;
            }
            case "button" -> {
                if (open.inScope("button")) fakeEnd("button");
                tree.reconstruct();
                tree.insert(token);
                framesetOk = false;
            }
            case "h1", "h2", "h3", "h4", "h5", "h6" -> {
                closeP();
                if (HtmlElementStack.heading(tree.current())) open.pop();
                tree.insert(token);
            }
            case "pre", "listing" -> {
                closeP();
                tree.insert(token);
                skipNewline = true;
                framesetOk = false;
            }
            case "form" -> {
                boolean inTemplate = !templates.isEmpty();
                if (tree.form != null && !inTemplate) return;
                closeP();
                HtmlNode form = tree.insert(token);
                if (!inTemplate) tree.form = form;
            }
            case "plaintext" -> {
                closeP();
                tree.insert(token);
                tokenizer.read(HtmlTokenizer.Mode.PLAINTEXT, tag);
            }
            case "a" -> {
                HtmlNode active = tree.formatting.closest("a");
                if (active != null) {
                    fakeEnd("a");
                    tree.formatting.remove(active);
                    open.remove(active);
                }
                tree.reconstruct();
                tree.insertFormatting(token);
            }
            case "b", "big", "code", "em", "font", "i", "s", "small", "strike", "strong", "tt", "u" -> {
                tree.reconstruct();
                tree.insertFormatting(token);
            }
            case "nobr" -> {
                tree.reconstruct();
                if (open.inScope("nobr")) {
                    fakeEnd("nobr");
                    tree.reconstruct();
                }
                tree.insertFormatting(token);
            }
            case "applet", "object", "marquee" -> {
                tree.reconstruct();
                tree.insert(token);
                tree.formatting.mark();
                framesetOk = false;
            }
            case "table" -> {
                if (!quirks) closeP();
                tree.insert(token);
                framesetOk = false;
                mode = Mode.IN_TABLE;
            }
            case "image", "area", "br", "embed", "img", "keygen", "wbr" -> {
                if (tag.equals("image")) token.name = "img";
                tree.reconstruct();
                tree.insertClosed(HtmlNode.Space.HTML, token);
                framesetOk = false;
            }
            case "param", "source", "track" -> tree.insertClosed(HtmlNode.Space.HTML, token);
            case "hr" -> {
                closeP();
                if (open.inScope("select")) tree.impliedEnds(null);
                tree.insertClosed(HtmlNode.Space.HTML, token);
                framesetOk = false;
            }
            case "textarea" -> {
                startText(token);
                skipNewline = true;
                framesetOk = false;
            }
            case "xmp" -> {
                closeP();
                tree.reconstruct();
                framesetOk = false;
                startText(token);
            }
            case "iframe" -> {
                framesetOk = false;
                startText(token);
            }
            case "noembed" -> startText(token);
            case "noscript" -> {
                if (scripting) startText(token);
                else {
                    tree.reconstruct();
                    tree.insert(token);
                }
            }
            case "select" -> {
                if (context != null && context.is("select")) return;
                if (open.inScope("select")) {
                    fakeEnd("select");
                    return;
                }
                tree.reconstruct();
                tree.insert(token);
                framesetOk = false;
            }
            case "optgroup", "option" -> {
                if (open.inScope("select")) tree.impliedEnds(tag.equals("option") ? "optgroup" : null);
                else if (tree.current().is("option")) fakeEnd("option");
                tree.reconstruct();
                tree.insert(token);
            }
            case "rb", "rtc", "rt", "rp" -> {
                if (open.inScope("ruby")) tree.impliedEnds(tag.equals("rt") || tag.equals("rp") ? "rtc" : null);
                tree.insert(token);
            }
            case "caption", "col", "colgroup", "frame", "head", "tbody", "tfoot", "thead", "th", "td", "tr" -> {
            }
            case "math", "svg" -> {
                tree.reconstruct();
                boolean svg = tag.equals("svg");
                if (svg) HtmlForeign.svgAttributes(token.attributes);
                else HtmlForeign.mathAttributes(token.attributes);
                insertForeign(token, svg ? HtmlNode.Space.SVG : HtmlNode.Space.MATHML);
            }
            default -> {
                tree.reconstruct();
                tree.insert(token);
            }
        }
    }

    private void insertForeign(HtmlToken token, HtmlNode.Space space) {
        HtmlForeign.prefixes(token.attributes);
        if (token.selfClosing) tree.insertClosed(space, token);
        else tree.insert(space, token);
    }

    /** One of a list's, which closes the one before it. */
    private void startItem(HtmlToken token) {
        framesetOk = false;
        for (int i = open.depth() - 1; i >= 0; i--) {
            HtmlNode node = open.get(i);
            if (token.name.equals("li") ? node.is("li") : node.is("dd") || node.is("dt")) {
                fakeEnd(node.name());
                break;
            }
            if (HtmlElementStack.special(node) && !node.is("address") && !node.is("div") && !node.is("p")) break;
        }
        closeP();
        tree.insert(token);
    }

    private void startInTable(HtmlToken token) {
        String tag = token.name;
        switch (tag) {
            case "caption" -> {
                open.popUntil(HtmlElementStack::tableScope);
                tree.formatting.mark();
                tree.insert(token);
                mode = Mode.IN_CAPTION;
            }
            case "colgroup" -> {
                open.popUntil(HtmlElementStack::tableScope);
                tree.insert(token);
                mode = Mode.IN_COLUMNS;
            }
            case "col" -> {
                fakeStart("colgroup");
                start(token);
            }
            case "tbody", "tfoot", "thead" -> {
                open.popUntil(HtmlElementStack::tableScope);
                tree.insert(token);
                mode = Mode.IN_TABLE_BODY;
            }
            case "td", "th", "tr" -> {
                fakeStart("tbody");
                start(token);
            }
            case "table" -> {
                if (endTable()) start(token);
            }
            case "style", "script" -> startInHead(token);
            case "template" -> startTemplate(token);
            case "form" -> {
                boolean inTemplate = !templates.isEmpty();
                if (tree.form != null && !inTemplate) return;
                HtmlNode form = tree.insertClosed(HtmlNode.Space.HTML, token);
                if (!inTemplate) tree.form = form;
            }
            default -> {
                if (tag.equals("input") && "hidden".equalsIgnoreCase(token.attribute("type"))) {
                    tree.insertClosed(HtmlNode.Space.HTML, token);
                    return;
                }
                boolean was = tree.fostering;
                tree.fostering = true;
                startInBody(token);
                tree.fostering = was;
            }
        }
    }

    // ── End tags ────────────────────────────────────────────────────────────────

    private void end(HtmlToken token) {
        String tag = token.name;
        switch (mode) {
            case INITIAL -> {
                defaultInitial();
                end(token);
            }
            case BEFORE_HTML -> {
                if (!opensPage(tag)) return;
                defaultBeforeHtml();
                end(token);
            }
            case BEFORE_HEAD -> {
                if (tag.equals("template")) endTemplate();
                if (!opensPage(tag)) return;
                defaultBeforeHead();
                end(token);
            }
            case IN_HEAD -> {
                if (tag.equals("template")) endTemplate();
                else if (tag.equals("head")) {
                    open.pop();
                    mode = Mode.AFTER_HEAD;
                } else if (opensPage(tag)) {
                    defaultInHead();
                    end(token);
                }
            }
            case AFTER_HEAD -> {
                if (tag.equals("template")) endTemplate();
                if (tag.equals("head") || !opensPage(tag)) return;
                defaultAfterHead();
                end(token);
            }
            case IN_BODY -> endInBody(token);
            case IN_TABLE -> endInTable(token);
            case IN_CAPTION -> {
                if (tag.equals("caption")) endCaption();
                else if (tag.equals("table")) {
                    if (endCaption()) end(token);
                } else if (!tag.equals("body") && !tag.equals("html") && !columnish(tag) && !section(tag) && !cell(tag) && !tag.equals("tr")) {
                    endInBody(token);
                }
            }
            case IN_COLUMNS -> {
                switch (tag) {
                    case "colgroup" -> endColumns();
                    case "col" -> {
                    }
                    case "template" -> endTemplate();
                    default -> {
                        if (endColumns()) end(token);
                    }
                }
            }
            case IN_ROW -> {
                if (tag.equals("tr")) endRow();
                else if (tag.equals("table")) {
                    if (endRow()) end(token);
                } else if (section(tag)) {
                    if (!open.inTableScope(tag)) return;
                    fakeEnd("tr");
                    end(token);
                } else if (!tag.equals("body") && !tag.equals("html") && !columnish(tag) && !cell(tag)) {
                    endInTable(token);
                }
            }
            case IN_CELL -> {
                if (cell(tag)) {
                    if (!open.inTableScope(tag)) return;
                    tree.impliedEnds(null);
                    open.popUntilPopped(tag);
                    tree.formatting.clearToMarker();
                    mode = Mode.IN_ROW;
                } else if (tag.equals("table") || tag.equals("tr") || section(tag)) {
                    if (!open.inTableScope(tag)) return;
                    closeCell();
                    end(token);
                } else if (!tag.equals("body") && !tag.equals("html") && !columnish(tag)) {
                    endInBody(token);
                }
            }
            case IN_TABLE_BODY -> {
                if (section(tag)) {
                    if (!open.inTableScope(tag)) return;
                    open.popUntil(HtmlElementStack::bodyScope);
                    open.pop();
                    mode = Mode.IN_TABLE;
                } else if (tag.equals("table")) {
                    if (!open.sectionInTableScope()) return;
                    open.popUntil(HtmlElementStack::bodyScope);
                    fakeEnd(tree.current().name());
                    end(token);
                } else if (!tag.equals("body") && !tag.equals("html") && !columnish(tag) && !cell(tag) && !tag.equals("tr")) {
                    endInTable(token);
                }
            }
            case AFTER_BODY, AFTER_AFTER_BODY -> {
                if (mode == Mode.AFTER_BODY && tag.equals("html")) {
                    if (context == null) mode = Mode.AFTER_AFTER_BODY;
                    return;
                }
                mode = Mode.IN_BODY;
                end(token);
            }
            case IN_HEAD_NOSCRIPT -> {
                if (tag.equals("noscript")) {
                    open.pop();
                    mode = Mode.IN_HEAD;
                } else if (tag.equals("br")) {
                    defaultInNoscript();
                    process(token);
                }
            }
            case TEXT -> {
                open.pop();
                mode = original;
            }
            case IN_FRAMESET -> {
                if (!tag.equals("frameset") || HtmlElementStack.root(tree.current()) || open.topmost("template") >= 0) return;
                open.pop();
                if (context == null && !tree.current().is("frameset")) mode = Mode.AFTER_FRAMESET;
            }
            case AFTER_FRAMESET -> {
                if (tag.equals("html")) mode = Mode.AFTER_AFTER_FRAMESET;
            }
            case AFTER_AFTER_FRAMESET -> {
            }
            case IN_TABLE_TEXT -> {
                flushTableText();
                end(token);
            }
            case TEMPLATE -> {
                if (tag.equals("template")) endTemplate();
            }
        }
    }

    /** An end tag that makes the page's missing parts, not one that is dropped before them. */
    private static boolean opensPage(String tag) {
        return tag.equals("head") || tag.equals("body") || tag.equals("html") || tag.equals("br");
    }

    private void endInBody(HtmlToken token) {
        String tag = token.name;
        switch (tag) {
            case "body" -> endBody();
            case "html" -> {
                if (endBody()) end(token);
            }
            case "address", "article", "aside", "blockquote", "button", "center", "details", "dialog", "dir", "div", "dl",
                 "fieldset", "figcaption", "figure", "footer", "header", "hgroup", "listing", "main", "menu", "nav", "ol", "pre",
                 "search", "section", "summary", "select", "ul" -> {
                if (open.inScope(tag)) close(tag, null);
            }
            case "form" -> {
                if (!templates.isEmpty()) {
                    if (open.inScope(tag)) close(tag, null);
                    return;
                }
                HtmlNode form = tree.form;
                tree.form = null;
                if (form == null || !open.inScope(form)) return;
                tree.impliedEnds(null);
                open.remove(form);
            }
            case "p" -> {
                if (!open.inButtonScope(tag)) fakeStart("p");
                close(tag, tag);
            }
            case "li" -> {
                if (open.inListScope(tag)) close(tag, tag);
            }
            case "dd", "dt" -> {
                if (open.inScope(tag)) close(tag, tag);
            }
            case "h1", "h2", "h3", "h4", "h5", "h6" -> {
                if (!open.headingInScope()) return;
                tree.impliedEnds(null);
                open.popUntil(HtmlElementStack::heading);
                open.pop();
            }
            case "a", "nobr", "b", "big", "code", "em", "font", "i", "s", "small", "strike", "strong", "tt", "u" -> adopt(token);
            case "applet", "marquee", "object" -> {
                if (!open.inScope(tag)) return;
                close(tag, null);
                tree.formatting.clearToMarker();
            }
            case "br" -> fakeStart("br");
            case "template" -> endTemplate();
            default -> endAnyOther(tag);
        }
    }

    private void close(String tag, @Nullable String except) {
        tree.impliedEnds(except);
        open.popUntilPopped(tag);
    }

    private void endAnyOther(String tag) {
        for (int i = open.depth() - 1; i >= 0; i--) {
            HtmlNode node = open.get(i);
            if (node.is(tag)) {
                tree.impliedEnds(tag);
                open.popUntilPopped(node);
                return;
            }
            if (HtmlElementStack.special(node)) return;
        }
    }

    private boolean endBody() {
        if (!open.inScope("body")) return false;
        mode = Mode.AFTER_BODY;
        return true;
    }

    /**
     * The standard's <i>adoption agency</i>: {@code <b>1<p>2</b>3</p>} closes the {@code b} around the paragraph and opens
     * one inside it.
     */
    private void adopt(HtmlToken token) {
        String tag = token.name;
        if (tree.current().is(tag) && !tree.formatting.contains(tree.current())) {
            open.pop();
            return;
        }
        for (int turn = 0; turn < OUTER_TURNS; turn++) {
            HtmlNode formatting = tree.formatting.closest(tag);
            if (formatting == null) {
                endAnyOther(tag);
                return;
            }
            if (!open.contains(formatting)) {
                tree.formatting.remove(formatting);
                return;
            }
            if (!open.inScope(formatting)) return;
            HtmlNode furthest = open.furthestBlock(formatting);
            if (furthest == null) {
                open.popUntilPopped(formatting);
                tree.formatting.remove(formatting);
                return;
            }
            HtmlNode ancestor = open.get(open.indexOf(formatting) - 1);
            // Where the new one goes among the formatting elements: in the old one's place, or after this one
            HtmlNode after = null;
            HtmlNode last = furthest;
            int at = open.indexOf(furthest);
            for (int inner = 1; ; inner++) {
                HtmlNode node = open.get(--at);
                if (node == formatting) break;
                if (inner > INNER_TURNS) tree.formatting.remove(node);
                if (!tree.formatting.contains(node)) {
                    open.remove(node);
                    continue;
                }
                node = tree.renew(node);
                if (last == furthest) after = node;
                node.append(last);
                last = node;
            }
            last.remove();
            tree.insertParsed(ancestor, last);
            HtmlNode made = tree.copy(formatting);
            furthest.giveChildrenTo(made);
            furthest.append(made);
            if (after == null) {
                tree.formatting.replace(formatting, made);
            } else {
                tree.formatting.insert(tree.formatting.indexOf(after) + 1, made);
                tree.formatting.remove(formatting);
            }
            open.remove(formatting);
            open.insertAbove(made, furthest);
        }
    }

    private boolean endCaption() {
        if (!open.inTableScope("caption")) return false;
        close("caption", null);
        tree.formatting.clearToMarker();
        mode = Mode.IN_TABLE;
        return true;
    }

    private boolean endColumns() {
        if (!tree.current().is("colgroup")) return false;
        open.pop();
        mode = Mode.IN_TABLE;
        return true;
    }

    private boolean endRow() {
        if (!open.inTableScope("tr")) return false;
        open.popUntil(HtmlElementStack::rowScope);
        open.pop();
        mode = Mode.IN_TABLE_BODY;
        return true;
    }

    private boolean endTable() {
        if (!open.inTableScope("table")) return false;
        open.popUntilPopped("table");
        resetMode();
        return true;
    }

    private void closeCell() {
        fakeEnd(open.inTableScope("td") ? "td" : "th");
    }

    private void endInTable(HtmlToken token) {
        switch (token.name) {
            case "table" -> endTable();
            case "body", "caption", "col", "colgroup", "html", "tbody", "tfoot", "thead", "td", "th", "tr" -> {
            }
            default -> {
                boolean was = tree.fostering;
                tree.fostering = true;
                endInBody(token);
                tree.fostering = was;
            }
        }
    }

    private boolean endTemplate() {
        if (open.topmost("template") < 0) return false;
        tree.impliedEnds(null);
        open.popUntilPopped("template");
        tree.formatting.clearToMarker();
        templates.pop();
        resetMode();
        return true;
    }

    private void resetMode() {
        for (int i = open.depth() - 1; i >= 0; i--) {
            boolean last = i == 0;
            HtmlNode node = last && context != null ? context : open.get(i);
            if (html(node)) {
                Mode found = switch (node.name()) {
                    case "td", "th" -> last ? null : Mode.IN_CELL;
                    case "tr" -> Mode.IN_ROW;
                    case "tbody", "thead", "tfoot" -> Mode.IN_TABLE_BODY;
                    case "caption" -> Mode.IN_CAPTION;
                    case "colgroup" -> Mode.IN_COLUMNS;
                    case "table" -> Mode.IN_TABLE;
                    case "template" -> templates.peek();
                    case "head" -> last ? null : Mode.IN_HEAD;
                    case "body" -> Mode.IN_BODY;
                    case "frameset" -> Mode.IN_FRAMESET;
                    case "html" -> tree.head != null ? Mode.AFTER_HEAD : Mode.BEFORE_HEAD;
                    default -> null;
                };
                if (found != null) {
                    mode = found;
                    return;
                }
            }
        }
        mode = Mode.IN_BODY;
    }

    // ── Text ────────────────────────────────────────────────────────────────────

    private static int spaces(String text) {
        int end = 0;
        while (end < text.length() && HtmlTokenizer.space(text.charAt(end))) end++;
        return end;
    }

    private void characters(String text) {
        if (skipNewline) {
            skipNewline = false;
            if (text.startsWith("\n")) text = text.substring(1);
        }
        // A null in a page is nothing; in a script or a style the tokenizer has replaced it
        if (text.indexOf('\0') >= 0) text = text.replace("\0", "");
        while (!text.isEmpty()) {
            int spaces = spaces(text);
            switch (mode) {
                case INITIAL, BEFORE_HTML, BEFORE_HEAD -> {
                    text = text.substring(spaces);
                    if (text.isEmpty()) return;
                    if (mode == Mode.INITIAL) defaultInitial();
                    else if (mode == Mode.BEFORE_HTML) defaultBeforeHtml();
                    else defaultBeforeHead();
                }
                case IN_HEAD, AFTER_HEAD, IN_HEAD_NOSCRIPT, IN_COLUMNS -> {
                    tree.text(text.substring(0, spaces));
                    text = text.substring(spaces);
                    if (text.isEmpty()) return;
                    switch (mode) {
                        case IN_HEAD -> defaultInHead();
                        case AFTER_HEAD -> defaultAfterHead();
                        case IN_HEAD_NOSCRIPT -> defaultInNoscript();
                        default -> {
                            if (endColumns()) continue;
                            int word = 0;
                            while (word < text.length() && !HtmlTokenizer.space(text.charAt(word))) word++;
                            text = text.substring(word);
                        }
                    }
                }
                case IN_BODY, IN_CAPTION, TEMPLATE, IN_CELL -> {
                    textInBody(text);
                    return;
                }
                case IN_TABLE, IN_TABLE_BODY, IN_ROW -> {
                    HtmlNode node = tree.current();
                    if (node.is("table") || node.is("tr") || HtmlElementStack.section(node)) {
                        original = mode;
                        mode = Mode.IN_TABLE_TEXT;
                        tableText.append(text);
                    } else {
                        tree.fostering = true;
                        textInBody(text);
                        tree.fostering = false;
                    }
                    return;
                }
                case IN_TABLE_TEXT -> {
                    tableText.append(text);
                    return;
                }
                case AFTER_BODY, AFTER_AFTER_BODY -> {
                    if (spaces > 0) textInBody(text.substring(0, spaces));
                    text = text.substring(spaces);
                    if (!text.isEmpty()) mode = Mode.IN_BODY;
                }
                case TEXT -> {
                    tree.text(text);
                    return;
                }
                case IN_FRAMESET, AFTER_FRAMESET, AFTER_AFTER_FRAMESET -> {
                    StringBuilder kept = new StringBuilder();
                    for (int i = 0; i < text.length(); i++) if (HtmlTokenizer.space(text.charAt(i))) kept.append(text.charAt(i));
                    if (mode == Mode.AFTER_AFTER_FRAMESET && kept.length() > 0) tree.reconstruct();
                    tree.text(kept.toString());
                    return;
                }
            }
        }
    }

    private void textInBody(String text) {
        tree.reconstruct();
        tree.text(text);
        if (spaces(text) < text.length()) framesetOk = false;
    }

    private void flushTableText() {
        String text = tableText.toString();
        tableText.setLength(0);
        mode = original;
        if (spaces(text) == text.length()) {
            tree.text(text);
            return;
        }
        tree.fostering = true;
        tree.reconstruct();
        tree.text(text);
        tree.fostering = false;
        framesetOk = false;
    }

    private void eof() {
        while (true) {
            switch (mode) {
                case INITIAL -> defaultInitial();
                case BEFORE_HTML -> defaultBeforeHtml();
                case BEFORE_HEAD -> defaultBeforeHead();
                case IN_HEAD -> defaultInHead();
                case AFTER_HEAD -> defaultAfterHead();
                case IN_HEAD_NOSCRIPT -> defaultInNoscript();
                case IN_TABLE_TEXT -> flushTableText();
                case TEXT -> {
                    open.pop();
                    mode = original;
                }
                case IN_COLUMNS -> {
                    if (!endColumns() && !(templates.isEmpty() ? false : endTemplate())) return;
                }
                case AFTER_BODY, AFTER_AFTER_BODY, AFTER_FRAMESET, AFTER_AFTER_FRAMESET -> {
                    return;
                }
                default -> {
                    if (templates.isEmpty() || !endTemplate()) return;
                }
            }
        }
    }

    // ── SVG and MathML ──────────────────────────────────────────────────────────

    private boolean inForeign(HtmlToken token) {
        if (open.isEmpty() || token.type == HtmlToken.Type.EOF) return false;
        HtmlNode node = adjusted();
        if (html(node)) return false;
        boolean start = token.type == HtmlToken.Type.START, text = token.type == HtmlToken.Type.TEXT;
        if (HtmlElementStack.textIntegration(node) && (text || start && !token.name.equals("mglyph") && !token.name.equals("malignmark"))) return false;
        if (node.space() == HtmlNode.Space.MATHML && node.name().equals("annotation-xml") && token.starts("svg")) return false;
        return !(HtmlElementStack.htmlIntegration(node) && (start || text));
    }

    private void foreign(HtmlToken token) {
        switch (token.type) {
            case TEXT -> {
                String text = token.data;
                tree.text(text.replace('\0', '\uFFFD'));
                for (int i = 0; i < text.length(); i++) {
                    if (!HtmlTokenizer.space(text.charAt(i)) && text.charAt(i) != 0) framesetOk = false;
                }
            }
            case COMMENT, INSTRUCTION -> tree.comment(token, null);
            case START -> {
                if (HtmlForeign.leaves(token)) {
                    open.popToForeignMarker();
                    start(token);
                    return;
                }
                HtmlNode.Space space = adjusted().space();
                if (space == HtmlNode.Space.MATHML) {
                    HtmlForeign.mathAttributes(token.attributes);
                } else {
                    token.name = HtmlForeign.svgTag(token.name);
                    HtmlForeign.svgAttributes(token.attributes);
                }
                insertForeign(token, space);
            }
            case END -> {
                String tag = token.name;
                if (tag.equals("br") || tag.equals("p")) {
                    open.popToForeignMarker();
                    end(token);
                    return;
                }
                for (int i = open.depth() - 1; i > 0 && !html(open.get(i)); i--) {
                    if (open.get(i).name().toLowerCase(Locale.ROOT).equals(tag)) {
                        open.popUntilPopped(open.get(i));
                        return;
                    }
                }
                end(token);
            }
            default -> {
            }
        }
    }
}
