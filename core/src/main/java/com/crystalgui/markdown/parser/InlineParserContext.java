// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.parser;

import com.crystalgui.markdown.parser.delimiter.DelimiterProcessor;
import com.crystalgui.markdown.parser.inline.InlineContentParserFactory;
import com.crystalgui.markdown.parser.inline.LinkProcessor;

import java.util.List;

/** What a line's text is read with: what the {@link Parser} adds, and everything the document defines. */
public interface InlineParserContext {

    List<InlineContentParserFactory> getCustomInlineContentParserFactories();

    List<DelimiterProcessor> getCustomDelimiterProcessors();

    List<LinkProcessor> getCustomLinkProcessors();

    /** What the document defines as {@code label}, a link reference or a footnote, or null. */
    <D> D getDefinition(Class<D> type, String label);
}
