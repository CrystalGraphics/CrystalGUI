// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.parser.inline;

public interface InlineParserState {

    /**
     * Return a scanner for the input for the current position (on the trigger character that the
     * inline parser was added for).
     *
     * <p>Note that this always returns the same instance, if you want to backtrack you need to use
     * {@link Scanner#position()} and {@link Scanner#setPosition(Position)}.
     */
    Scanner scanner();
}
