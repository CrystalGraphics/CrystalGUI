package com.crystalgui.ui.dom;

import com.crystalgui.text.PageWords;

import java.util.ArrayList;
import java.util.List;

/**
 * The words around a place: everything in its block as one string, so a word cut by bold or a link is one word.
 * What a second and a third press take.
 *
 * <pre>{@code
 * TextBlock block = TextBlock.of(place);
 * TextPlace[] word = block.word(place, true);    // with the spaces after it, as a double click on Windows takes it
 * TextPlace[] paragraph = block.paragraph(place); // to the next block or line break
 * }</pre>
 */
public final class TextBlock {

    private record Segment(UIElement node, int start, int length) {
    }

    private final UIElement block;
    private final List<Segment> segments = new ArrayList<>();
    private final StringBuilder text = new StringBuilder();

    private TextBlock(UIElement block) {
        this.block = block;
    }

    public static TextBlock of(TextPlace at) {
        TextBlock out = new TextBlock(blockOf(at.node()));
        out.gather(out.block);
        return out;
    }

    /** The element whose text {@link #of} gathers for a place in {@code node}. */
    public static UIElement blockOf(UIElement node) {
        UIElement block = node;
        while (block.composedParent() != null && TextReader.inline(block)) block = block.composedParent();
        return block;
    }

    /** The block's words as one string, with {@code \n} where a line is broken. */
    public String text() {
        return text.toString();
    }

    private void gather(UIElement node) {
        if (TextReader.absent(node)) {
            // A picture or a control is no word, and keeps the spaces on its two sides apart
            if (TextReader.atomicTag(node)) text.append('\uFFFC');
            return;
        }
        if (node instanceof TextPlace.Text words) {
            String read = words.readText();
            segments.add(new Segment(node, text.length(), read.length()));
            text.append(read);
            return;
        }
        boolean breaks = node != block && !TextReader.inline(node);
        if (breaks) text.append('\n');
        for (UIElement child : node.composedChildren()) gather(child);
        if (breaks) text.append('\n');
    }

    /** The word at {@code at}: its two ends, the second past the spaces after it where {@code spaces}. */
    public TextPlace[] word(TextPlace at, boolean spaces) {
        if (at.node() instanceof TextPlace.Text words) {
            int[] own = words.wordAt(at.offset());
            if (own != null) return new TextPlace[] {TextPlace.of(at.node(), own[0]), TextPlace.of(at.node(), own[1])};
        }
        if (text.length() == 0) return new TextPlace[] {at, at};
        String all = text.toString();
        int[] word = PageWords.wordAt(all, Math.min(all.length() - 1, offset(at)));
        int end = word[1];
        // The word finder takes them itself on Windows, so they are trimmed where not wanted
        while (spaces && end < all.length() && all.charAt(end) == ' ') end++;
        while (!spaces && end > word[0] + 1 && all.charAt(end - 1) == ' ') end--;
        return new TextPlace[] {start(word[0]), end(end)};
    }

    /** The paragraph at {@code at}: from a line break or the block's start to after the next, or to after the block. */
    public TextPlace[] paragraph(TextPlace at) {
        String all = text.toString();
        int here = offset(at);
        int from = all.lastIndexOf('\n', here - 1) + 1, to = all.indexOf('\n', here);
        TextPlace end;
        UIElement after = to >= 0 || !TextReader.outOfFlow(block) ? null : TextReader.next(block);
        if (to >= 0) {
            end = start(to + 1);
        } else if (after != null) {
            // Nothing in the flow ends a float's line, so its paragraph runs to what comes next
            end = TextPlace.of(after, 0);
        } else {
            UIElement parent = block.composedParent();
            end = parent == null ? TextPlace.of(block, block.composedChildren().size())
                    : TextPlace.of(parent, parent.composedChildren().indexOf(block) + 1);
        }
        return new TextPlace[] {start(from), end};
    }

    /** Where {@code at} is in {@link #text}. */
    public int offset(TextPlace at) {
        for (Segment segment : segments) {
            if (segment.node == at.node()) return segment.start + Math.min(segment.length, at.offset());
        }
        return 0;
    }

    /** The place before the character at {@code offset}. */
    public TextPlace start(int offset) {
        Segment found = null;
        for (Segment segment : segments) {
            found = segment;
            if (offset < segment.start + segment.length) break;
        }
        return found == null ? TextPlace.of(block, 0)
                : TextPlace.of(found.node, Math.max(0, Math.min(found.length, offset - found.start)));
    }

    /** The place after the character before {@code offset}. */
    public TextPlace end(int offset) {
        Segment found = null;
        for (Segment segment : segments) {
            if (found != null && offset <= segment.start) break;
            found = segment;
            if (offset <= segment.start + segment.length) break;
        }
        return found == null ? TextPlace.of(block, 0)
                : TextPlace.of(found.node, Math.max(0, Math.min(found.length, offset - found.start)));
    }
}
