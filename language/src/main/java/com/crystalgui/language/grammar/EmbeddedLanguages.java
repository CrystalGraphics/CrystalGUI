package com.crystalgui.language.grammar;

import com.crystalgui.text.Change;
import com.crystalgui.text.ChangeSet;
import com.crystalgui.text.syntax.SyntaxToken;
import org.treesitter.TSLanguage;
import org.treesitter.TSNode;
import org.treesitter.TSQuery;
import org.treesitter.TSQueryCapture;
import org.treesitter.TSQueryCursor;
import org.treesitter.TSQueryMatch;
import org.treesitter.TSTree;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The other languages inside a file, such as the CSS in an HTML page's {@code <style>}, as {@code injections.scm} finds them.
 *
 * <p>{@link #read} runs where the file is parsed, so a long script never costs a frame. What it returns belongs to the
 * caller, and {@link #edited} moves it with the text until the next parse:</p>
 *
 * <pre>{@code
 * List<Block> blocks = embedded.read(tree, offsets, List.of());        // on the parsing thread
 * blocks = EmbeddedLanguages.edited(blocks, change);                   // on the editor's, at each keystroke
 * blocks = embedded.read(nextTree, nextOffsets, blocks);               // only a block whose text changed is parsed again
 * }</pre>
 *
 * <p>One level deep: a language inside an embedded one isn't looked for.</p>
 */
final class EmbeddedLanguages {

    /** One embedded piece: where it is, its language and text, and its tokens, counted from its own start. */
    record Block(int from, int to, String language, String text, List<SyntaxToken> tokens) {
    }

    private static final String CONTENT = "injection.content";

    private final TSQuery query;
    private final String[] captureNames;
    private final Map<Integer, Map<String, Pattern>> filters;
    private final Map<String, TreeSitterTokenizer> languages = new LinkedHashMap<>();

    /** A query file changed, so the next {@link #read} loads them again: only the parsing thread may touch a language. */
    private volatile boolean reload;

    EmbeddedLanguages(TSLanguage language, Queries.Prepared injections, Grammar host) {
        this.query = new TSQuery(language, injections.text());
        this.filters = Queries.filtersByPattern(query, injections);
        this.captureNames = new String[query.getCaptureCount()];
        for (int i = 0; i < captureNames.length; i++) captureNames[i] = query.getCaptureNameForId(i);
        for (Grammar child : host.injectedGrammars()) languages.put(child.directory(), child.newTokenizer(null));
    }

    boolean has(@Nullable String directory) {
        return directory == null || languages.containsKey(directory);
    }

    void reloadOnNextRead() {
        reload = true;
    }

    /** Every embedded piece of a file, reusing the tokens of the {@code last} ones whose text is the same. */
    List<Block> read(TSTree tree, Utf8Offsets offsets, List<Block> last) {
        if (reload) {
            reload = false;
            last = List.of();
            for (TreeSitterTokenizer language : languages.values()) language.reloadHighlights(null);
        }
        List<Block> blocks = new ArrayList<>();
        TSQueryCursor cursor = new TSQueryCursor();
        cursor.exec(query, tree.getRootNode());
        TSQueryMatch match = new TSQueryMatch();
        while (cursor.nextMatch(match)) {
            String name = match.getMetadata() == null ? null : match.getMetadata().get("injection.language");
            TreeSitterTokenizer language = name == null ? null : languages.get(name);
            if (language == null || !Queries.filtersHold(match, filters, captureNames, node -> textOf(node, offsets))) continue;
            for (TSQueryCapture capture : match.getCaptures()) {
                if (!CONTENT.equals(captureNames[capture.getIndex()])) continue;
                TSNode node = capture.getNode();
                int from = offsets.toUtf16(node.getStartByte());
                int to = offsets.toUtf16(node.getEndByte());
                if (to <= from) continue;
                String text = offsets.text().substring(from, to);
                List<SyntaxToken> tokens = null;
                for (Block old : last) {
                    if (old.language().equals(name) && old.text().equals(text)) tokens = old.tokens();
                }
                blocks.add(new Block(from, to, name, text, tokens != null ? tokens : language.tokenizeAlone(text)));
            }
        }
        return blocks;
    }

    private static String textOf(TSNode node, Utf8Offsets offsets) {
        return offsets.text().substring(offsets.toUtf16(node.getStartByte()), offsets.toUtf16(node.getEndByte()));
    }

    /** Adds the tokens that touch {@code from} to {@code to}, counted from the start of the file. */
    static void append(List<Block> blocks, List<SyntaxToken> tokens, int from, int to) {
        for (Block block : blocks) {
            if (block.to() <= from || block.from() >= to) continue;
            for (SyntaxToken token : block.tokens()) {
                int start = block.from() + token.start();
                int end = block.from() + token.end();
                if (end > from && start < to) tokens.add(new SyntaxToken(start, end, token.name()));
            }
        }
    }

    /** The blocks where an edit leaves them. A block typed in keeps no text, so the next read parses it. */
    static List<Block> edited(List<Block> blocks, ChangeSet set) {
        List<Block> moved = blocks;
        List<Change> changes = set.changes();
        // Last first: each change is written against the text before any of them.
        for (int i = changes.size() - 1; i >= 0; i--) {
            Change change = changes.get(i);
            List<Block> next = new ArrayList<>(moved.size());
            for (Block block : moved) {
                if (change.from() > block.to()) {
                    next.add(block);
                } else if (change.to() < block.from()) {
                    next.add(new Block(block.from() + change.delta(), block.to() + change.delta(), block.language(),
                            block.text(), block.tokens()));
                } else if (change.from() >= block.from() && change.to() <= block.to()) {
                    next.add(new Block(block.from(), block.to() + change.delta(), block.language(), "",
                            shifted(block.tokens(), change, block.from())));
                }
                // One that an edit runs over the edge of is dropped until the next parse says where it is.
            }
            moved = next;
        }
        return moved;
    }

    private static List<SyntaxToken> shifted(List<SyntaxToken> tokens, Change change, int blockStart) {
        int from = change.from() - blockStart;
        int to = change.to() - blockStart;
        List<SyntaxToken> moved = new ArrayList<>(tokens.size());
        for (SyntaxToken token : tokens) {
            if (token.end() <= from) {
                moved.add(token);
            } else if (token.start() >= to) {
                moved.add(new SyntaxToken(token.start() + change.delta(), token.end() + change.delta(), token.name()));
            } else if (token.start() <= from && token.end() >= to && token.end() + change.delta() > token.start()) {
                moved.add(new SyntaxToken(token.start(), token.end() + change.delta(), token.name()));
            }
        }
        return moved;
    }

    /** From the first to the last place whose colours differ between two readings, or null when none do. */
    @Nullable
    static int[] difference(List<Block> before, List<Block> after) {
        int low = Integer.MAX_VALUE;
        int high = -1;
        for (Block block : after) {
            Block same = null;
            for (Block old : before) {
                if (old.from() == block.from() && old.language().equals(block.language())) same = old;
            }
            if (same != null && same.to() == block.to() && same.tokens().equals(block.tokens())) continue;
            low = Math.min(low, block.from());
            high = Math.max(high, block.to());
        }
        return high < 0 ? null : new int[] {low, high};
    }

    void close() {
        for (TreeSitterTokenizer language : languages.values()) language.close();
        languages.clear();
    }
}
