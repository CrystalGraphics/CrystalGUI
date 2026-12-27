// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.parser.block;

import java.util.Collections;
import java.util.List;
import com.crystalgui.markdown.node.Block;
import com.crystalgui.markdown.node.DefinitionMap;
import com.crystalgui.markdown.node.SourceSpan;
import com.crystalgui.markdown.parser.InlineParser;
import com.crystalgui.markdown.parser.SourceLine;

public abstract class AbstractBlockParser implements BlockParser {

    @Override
    public boolean isContainer() {
        return false;
    }

    @Override
    public boolean canHaveLazyContinuationLines() {
        return false;
    }

    @Override
    public boolean canContain(Block childBlock) {
        return false;
    }

    @Override
    public void addLine(SourceLine line) {}

    @Override
    public void addSourceSpan(SourceSpan sourceSpan) {
        getBlock().addSourceSpan(sourceSpan);
    }

    @Override
    public List<DefinitionMap<?>> getDefinitions() {
        return Collections.emptyList();
    }

    @Override
    public void closeBlock() {}

    @Override
    public void parseInlines(InlineParser inlineParser) {}
}
