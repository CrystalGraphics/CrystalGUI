// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.parser.internal.inline;

import java.util.Collections;
import java.util.Set;
import java.util.regex.Pattern;
import com.crystalgui.markdown.node.Link;
import com.crystalgui.markdown.node.Text;
import com.crystalgui.markdown.parser.SourceLines;
import com.crystalgui.markdown.parser.inline.*;
import com.crystalgui.markdown.text.AsciiMatcher;
import com.crystalgui.markdown.text.CharMatcher;

/** Attempt to parse an autolink (URL or email in pointy brackets). */
public class AutolinkInlineParser implements InlineContentParser {

    private static final CharMatcher ANGLE_BRACKETS = AsciiMatcher.builder().c('<').c('>').build();

    private static final Pattern URI =
            Pattern.compile("^[a-zA-Z][a-zA-Z0-9.+-]{1,31}:[^<>\u0000-\u0020]*$");

    private static final Pattern EMAIL =
            Pattern.compile(
                    "^[a-zA-Z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(?:\\.[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*+$");

    @Override
    public ParsedInline tryParse(InlineParserState inlineParserState) {
        Scanner scanner = inlineParserState.scanner();
        scanner.next();
        Position textStart = scanner.position();
        if (scanner.find(ANGLE_BRACKETS) > 0) {
            if (scanner.peek() != '>') {
                return ParsedInline.none();
            }

            SourceLines textSource = scanner.getSource(textStart, scanner.position());
            String content = textSource.getContent();
            scanner.next();

            String destination = null;
            if (URI.matcher(content).matches()) {
                destination = content;
            } else if (EMAIL.matcher(content).matches()) {
                destination = "mailto:" + content;
            }

            if (destination != null) {
                Link link = new Link(destination, null);
                Text text = new Text(content);
                text.setSourceSpans(textSource.getSourceSpans());
                link.appendChild(text);
                return ParsedInline.of(link, scanner.position());
            }
        }
        return ParsedInline.none();
    }

    public static class Factory implements InlineContentParserFactory {
        @Override
        public Set<Character> getTriggerCharacters() {
            return Collections.singleton('<');
        }

        @Override
        public InlineContentParser create() {
            return new AutolinkInlineParser();
        }
    }
}
