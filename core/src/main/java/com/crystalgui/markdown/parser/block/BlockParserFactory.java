// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.parser.block;

/**
 * Parser factory for a block node for determining when a block starts.
 *
 * <p>Implementations should subclass {@link AbstractBlockParserFactory} instead of implementing
 * this directly.
 */
public interface BlockParserFactory {

    BlockStart tryStart(ParserState state, MatchedBlockParser matchedBlockParser);
}
