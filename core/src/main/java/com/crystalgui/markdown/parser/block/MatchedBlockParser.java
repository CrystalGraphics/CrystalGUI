// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.parser.block;

import com.crystalgui.markdown.parser.SourceLines;

/**
 * Open block parser that was last matched during the continue phase. This is different from the
 * currently active block parser, as an unmatched block is only closed when a new block is started.
 *
 * <p><em>This interface is not intended to be implemented by clients.</em>
 */
public interface MatchedBlockParser {

    BlockParser getMatchedBlockParser();

    /**
     * Returns the current paragraph lines if the matched block is a paragraph. If you want to use
     * some or all of the lines for starting a new block instead, use {@link
     * BlockStart#replaceParagraphLines(int)}.
     *
     * @return paragraph content or an empty list
     */
    SourceLines getParagraphLines();
}
