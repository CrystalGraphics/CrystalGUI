// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.parser.inline;

import java.util.Set;

/**
 * A factory for extending inline content parsing.
 *
 * <p>See {@link com.crystalgui.markdown.parser.Parser.Builder#customInlineContentParserFactory} for how to
 * register it.
 */
public interface InlineContentParserFactory {

    /**
     * An inline content parser needs to have a special "trigger" character which activates it. When
     * this character is encountered during inline parsing, {@link InlineContentParser#tryParse} is
     * called with the current parser state. It can also register for more than one trigger
     * character.
     */
    Set<Character> getTriggerCharacters();

    /**
     * Create an {@link InlineContentParser} that will do the parsing. Create is called once per
     * text snippet of inline content inside block structures, and then called each time a trigger
     * character is encountered.
     */
    InlineContentParser create();
}
