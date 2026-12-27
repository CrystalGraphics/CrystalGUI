// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.parser.internal;

import java.util.Collections;
import java.util.List;
import com.crystalgui.markdown.node.*;
import com.crystalgui.markdown.parser.InlineParser;
import com.crystalgui.markdown.parser.SourceLine;
import com.crystalgui.markdown.parser.SourceLines;
import com.crystalgui.markdown.parser.block.AbstractBlockParser;
import com.crystalgui.markdown.parser.block.BlockContinue;
import com.crystalgui.markdown.parser.block.ParserState;

public class ParagraphParser extends AbstractBlockParser {

    private final Paragraph block = new Paragraph();
    private final LinkReferenceDefinitionParser linkReferenceDefinitionParser =
            new LinkReferenceDefinitionParser();

    @Override
    public boolean canHaveLazyContinuationLines() {
        return true;
    }

    @Override
    public Block getBlock() {
        return block;
    }

    @Override
    public BlockContinue tryContinue(ParserState state) {
        if (!state.isBlank()) {
            return BlockContinue.atIndex(state.getIndex());
        } else {
            return BlockContinue.none();
        }
    }

    @Override
    public void addLine(SourceLine line) {
        linkReferenceDefinitionParser.parse(line);
    }

    @Override
    public void addSourceSpan(SourceSpan sourceSpan) {
        // Some source spans might belong to link reference definitions, others to the paragraph.
        // The parser will handle that.
        linkReferenceDefinitionParser.addSourceSpan(sourceSpan);
    }

    @Override
    public List<DefinitionMap<?>> getDefinitions() {
        var map = new DefinitionMap<>(LinkReferenceDefinition.class);
        for (var def : linkReferenceDefinitionParser.getDefinitions()) {
            map.putIfAbsent(def.getLabel(), def);
        }
        return Collections.singletonList(map);
    }

    @Override
    public void closeBlock() {
        for (var def : linkReferenceDefinitionParser.getDefinitions()) {
            block.insertBefore(def);
        }

        if (linkReferenceDefinitionParser.getParagraphLines().isEmpty()) {
            block.unlink();
        } else {
            block.setSourceSpans(linkReferenceDefinitionParser.getParagraphSourceSpans());
        }
    }

    @Override
    public void parseInlines(InlineParser inlineParser) {
        SourceLines lines = linkReferenceDefinitionParser.getParagraphLines();
        if (!lines.isEmpty()) {
            inlineParser.parse(lines, block);
        }
    }

    public SourceLines getParagraphLines() {
        return linkReferenceDefinitionParser.getParagraphLines();
    }

    public List<SourceSpan> removeLines(int lines) {
        return linkReferenceDefinitionParser.removeLines(lines);
    }
}
