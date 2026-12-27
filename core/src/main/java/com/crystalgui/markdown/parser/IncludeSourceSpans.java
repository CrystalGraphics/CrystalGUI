// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.parser;

/**
 * Whether to include {@link com.crystalgui.markdown.node.SourceSpan} or not while parsing, see {@link
 * Parser.Builder#includeSourceSpans(IncludeSourceSpans)}.
 *
 * @since 0.16.0
 */
public enum IncludeSourceSpans {
    /** Do not include source spans. */
    NONE,
    /** Include source spans on {@link com.crystalgui.markdown.node.Block} nodes. */
    BLOCKS,
    /** Include source spans on block nodes and inline nodes. */
    BLOCKS_AND_INLINES,
}
