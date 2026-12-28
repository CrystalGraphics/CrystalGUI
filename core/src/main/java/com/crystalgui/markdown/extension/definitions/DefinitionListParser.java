package com.crystalgui.markdown.extension.definitions;

import com.crystalgui.markdown.node.Block;
import com.crystalgui.markdown.node.Node;
import com.crystalgui.markdown.node.Paragraph;
import com.crystalgui.markdown.parser.InlineParser;
import com.crystalgui.markdown.parser.SourceLine;
import com.crystalgui.markdown.parser.SourceLines;
import com.crystalgui.markdown.parser.block.AbstractBlockParser;
import com.crystalgui.markdown.parser.block.AbstractBlockParserFactory;
import com.crystalgui.markdown.parser.block.BlockContinue;
import com.crystalgui.markdown.parser.block.BlockStart;
import com.crystalgui.markdown.parser.block.MatchedBlockParser;
import com.crystalgui.markdown.parser.block.ParserState;

import java.util.List;

/**
 * Definition lists, as PHP Markdown Extra writes them and IntelliJ shows them. A blank line can come between the term and what
 * it means.
 *
 * <pre>
 * Wolf
 * : An animal that howls.
 * : It eats first.
 * </pre>
 */
public final class DefinitionListParser extends AbstractBlockParser {

    private final DefinitionList list = new DefinitionList();
    private final List<SourceLine> terms;

    private DefinitionListParser(List<SourceLine> terms) {
        this.terms = terms;
    }

    @Override
    public Block getBlock() {
        return list;
    }

    @Override
    public boolean isContainer() {
        return true;
    }

    @Override
    public boolean canContain(Block child) {
        return child instanceof DefinitionList.Definition;
    }

    @Override
    public BlockContinue tryContinue(ParserState state) {
        return state.isBlank() || state.getIndent() >= 2 || isMark(state) ? BlockContinue.atIndex(state.getIndex()) : BlockContinue.none();
    }

    @Override
    public void parseInlines(InlineParser inlines) {
        Node first = list.getFirstChild();
        for (SourceLine line : terms) {
            DefinitionList.Term term = new DefinitionList.Term();
            inlines.parse(SourceLines.of(line), term);
            if (line.getSourceSpan() != null) term.setSourceSpans(List.of(line.getSourceSpan()));
            first.insertBefore(term);
        }
    }

    /** Whether a line is {@code : words}. */
    private static boolean isMark(ParserState state) {
        CharSequence line = state.getLine().getContent();
        int at = state.getNextNonSpaceIndex();
        return state.getIndent() < 4 && at + 1 < line.length() && line.charAt(at) == ':' && (line.charAt(at + 1) == ' ' || line.charAt(at + 1) == '\t');
    }

    private static final class Item extends AbstractBlockParser {

        private final DefinitionList.Definition definition = new DefinitionList.Definition();

        @Override
        public Block getBlock() {
            return definition;
        }

        @Override
        public boolean isContainer() {
            return true;
        }

        @Override
        public boolean canContain(Block child) {
            return true;
        }

        @Override
        public BlockContinue tryContinue(ParserState state) {
            if (state.isBlank()) return definition.getFirstChild() == null ? BlockContinue.none() : BlockContinue.atIndex(state.getNextNonSpaceIndex());
            return state.getIndent() >= 2 ? BlockContinue.atColumn(state.getColumn() + Math.min(4, state.getIndent())) : BlockContinue.none();
        }
    }

    public static final class Factory extends AbstractBlockParserFactory {

        @Override
        public BlockStart tryStart(ParserState state, MatchedBlockParser matched) {
            if (!isMark(state)) return BlockStart.none();
            int from = state.getNextNonSpaceIndex() + 2;
            Block in = matched.getMatchedBlockParser().getBlock();
            if (in instanceof DefinitionList) return BlockStart.of(new Item()).atIndex(from);
            SourceLines words = matched.getParagraphLines();
            if (!words.isEmpty()) return BlockStart.of(new DefinitionListParser(words.getLines()), new Item()).atIndex(from).replaceActiveBlockParser();
            // With a blank line between them, the paragraph above is the term
            if (!(in.getLastChild() instanceof Paragraph above)) return BlockStart.none();
            above.unlink();
            DefinitionListParser made = new DefinitionListParser(List.of());
            DefinitionList.Term term = new DefinitionList.Term();
            term.setSourceSpans(above.getSourceSpans());
            term.appendChild(above);
            made.list.appendChild(term);
            return BlockStart.of(made, new Item()).atIndex(from);
        }
    }
}
