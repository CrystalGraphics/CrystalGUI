// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.parser.internal;

import com.crystalgui.markdown.parser.InlineParserContext;
import com.crystalgui.markdown.parser.Parser;
import com.crystalgui.markdown.parser.delimiter.DelimiterProcessor;
import com.crystalgui.markdown.parser.inline.InlineContentParserFactory;
import com.crystalgui.markdown.parser.inline.LinkProcessor;

import java.util.List;

record InlineParserContextImpl(Parser parser, Definitions definitions) implements InlineParserContext {

    @Override
    public List<InlineContentParserFactory> getCustomInlineContentParserFactories() {
        return parser.inlines();
    }

    @Override
    public List<DelimiterProcessor> getCustomDelimiterProcessors() {
        return parser.delimiters();
    }

    @Override
    public List<LinkProcessor> getCustomLinkProcessors() {
        return parser.links();
    }

    @Override
    public <D> D getDefinition(Class<D> type, String label) {
        return definitions.getDefinition(type, label);
    }
}
