// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.parser;

import com.crystalgui.markdown.node.Node;
import com.crystalgui.markdown.parser.block.BlockParserFactory;
import com.crystalgui.markdown.parser.inline.InlineContentParserFactory;
import com.crystalgui.markdown.parser.delimiter.DelimiterProcessor;
import com.crystalgui.markdown.parser.inline.LinkProcessor;
import com.crystalgui.markdown.parser.internal.DocumentParser;

import java.util.List;

/**
 * Reads Markdown into its own tree: CommonMark, and whatever it is given on top. {@link com.crystalgui.markdown.MarkdownHtml}
 * has GitHub's set of it, and makes a page of the tree.
 *
 * <pre>{@code
 * Parser plain = new Parser(List.of(), List.of(), List.of(), List.of(), List.of(), IncludeSourceSpans.NONE);
 * Node document = plain.parse("**Bold** words");
 * }</pre>
 *
 * <p>One can be used by any number of threads at once.</p>
 *
 * @param blocks     kinds of block it adds, asked before CommonMark's own
 * @param inlines    what a character in a line can start, asked before CommonMark's own
 * @param delimiters kinds of emphasis it adds, such as {@code ~~}
 * @param links      what a pair of brackets can be besides a link
 * @param after      what the whole tree goes through at the end, in order
 */
public record Parser(List<BlockParserFactory> blocks, List<InlineContentParserFactory> inlines, List<DelimiterProcessor> delimiters, List<LinkProcessor> links,
                     List<PostProcessor> after, IncludeSourceSpans places) {

    /** Quotes and lists deeper than this are text, and so is emphasis: neither can fill the stack. */
    public static final int DEEPEST = 100;

    public Node parse(String text) {
        Node document = new DocumentParser(this).parse(text);
        for (PostProcessor each : after) document = each.process(document);
        return document;
    }
}
