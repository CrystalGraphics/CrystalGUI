// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.parser.delimiter;

import com.crystalgui.markdown.node.Text;

/**
 * Custom delimiter processor for additional delimiters besides {@code _} and {@code *}.
 *
 * <p>Note that implementations of this need to be thread-safe, the same instance may be used by
 * multiple parsers.
 *
 * @see com.crystalgui.markdown.parser.inline.InlineContentParserFactory
 */
public interface DelimiterProcessor {

    /**
     * @return the character that marks the beginning of a delimited node, must not clash with any
     *     built-in special characters
     */
    char getOpeningCharacter();

    /**
     * @return the character that marks the the ending of a delimited node, must not clash with any
     *     built-in special characters. Note that for a symmetric delimiter such as "*", this is the
     *     same as the opening.
     */
    char getClosingCharacter();

    /**
     * Minimum number of delimiter characters that are needed to activate this. Must be at least 1.
     */
    int getMinLength();

    /**
     * Process the delimiter runs.
     *
     * <p>The processor can examine the runs and the nodes and decide if it wants to process or not.
     * If not, it should not change any nodes and return 0. If yes, it should do the processing
     * (wrapping nodes, etc) and then return how many delimiters were used.
     *
     * <p>Note that removal (unlinking) of the used delimiter {@link Text} nodes is done by the
     * caller.
     *
     * <p>When a node is created, it is expected to be inserted directly after {@link
     * DelimiterRun#getOpener()}, which is what {@link Text#insertAfter} on that node does. The
     * parser looks for the created node there to know how deeply nested it is, so that {@link
     * com.crystalgui.markdown.parser.Parser.Builder#maxInlineNesting} can limit it (without this, input such
     * as a long run of delimiters around a single character nests deeply enough to break recursive
     * consumers of the tree, e.g. renderers). A processor that inserts the node elsewhere still
     * works, but its nodes are not counted towards that limit.
     *
     * @param openingRun the opening delimiter run
     * @param closingRun the closing delimiter run
     * @return how many delimiters were used; must not be greater than length of either opener or
     *     closer
     */
    int process(DelimiterRun openingRun, DelimiterRun closingRun);
}
