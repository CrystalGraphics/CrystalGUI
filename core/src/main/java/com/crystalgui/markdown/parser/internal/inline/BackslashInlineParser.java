// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.parser.internal.inline;

import java.util.Collections;
import java.util.Set;
import java.util.regex.Pattern;
import com.crystalgui.markdown.parser.internal.util.Escaping;
import com.crystalgui.markdown.node.HardLineBreak;
import com.crystalgui.markdown.node.Text;
import com.crystalgui.markdown.parser.inline.*;

/**
 * Parse a backslash-escaped special character, adding either the escaped character, a hard line
 * break (if the backslash is followed by a newline), or a literal backslash to the block's
 * children.
 */
public class BackslashInlineParser implements InlineContentParser {

    private static final Pattern ESCAPABLE = Pattern.compile('^' + Escaping.ESCAPABLE);

    @Override
    public ParsedInline tryParse(InlineParserState inlineParserState) {
        Scanner scanner = inlineParserState.scanner();
        // Backslash
        scanner.next();

        char next = scanner.peek();
        if (next == '\n') {
            scanner.next();
            return ParsedInline.of(new HardLineBreak(), scanner.position());
        } else if (ESCAPABLE.matcher(String.valueOf(next)).matches()) {
            scanner.next();
            return ParsedInline.of(new Text(String.valueOf(next)), scanner.position());
        } else {
            return ParsedInline.of(new Text("\\"), scanner.position());
        }
    }

    public static class Factory implements InlineContentParserFactory {
        @Override
        public Set<Character> getTriggerCharacters() {
            return Collections.singleton('\\');
        }

        @Override
        public InlineContentParser create() {
            return new BackslashInlineParser();
        }
    }
}
