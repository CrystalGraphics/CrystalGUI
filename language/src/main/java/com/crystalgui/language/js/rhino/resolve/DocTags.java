package com.crystalgui.language.js.rhino.resolve;

import com.crystalgui.markdown.node.Link;
import com.crystalgui.markdown.node.Text;
import com.crystalgui.markdown.parser.inline.InlineContentParser;
import com.crystalgui.markdown.parser.inline.InlineContentParserFactory;
import com.crystalgui.markdown.parser.inline.InlineParserState;
import com.crystalgui.markdown.parser.inline.ParsedInline;
import com.crystalgui.markdown.parser.inline.Position;
import com.crystalgui.markdown.parser.inline.Scanner;

import java.util.Set;

/**
 * JSDoc's tags inside a line: {@code {@link name}}, {@code {@link name words}} and {@code {@link name|words}} are links.
 * A name's address starts with {@code js:}, for the popup to ask the engine about.
 */
final class DocTags implements InlineContentParserFactory, InlineContentParser {

    private static final Set<String> LINKS = Set.of("link", "linkplain", "linkcode", "tutorial");

    @Override
    public Set<Character> getTriggerCharacters() {
        return Set.of('{');
    }

    @Override
    public InlineContentParser create() {
        return this;
    }

    @Override
    public ParsedInline tryParse(InlineParserState state) {
        Scanner scanner = state.scanner();
        scanner.next();
        if (!scanner.next('@')) return ParsedInline.none();
        Position from = scanner.position();
        if (scanner.find('}') < 0) return ParsedInline.none();
        String tag = scanner.getSource(from, scanner.position()).getContent().replace('\n', ' ');
        scanner.next();
        int space = tag.indexOf(' ');
        if (space < 0 || !LINKS.contains(tag.substring(0, space))) return ParsedInline.none();
        String body = tag.substring(space + 1).trim();
        int split = body.indexOf('|') >= 0 ? body.indexOf('|') : body.indexOf(' ');
        String target = split < 0 ? body : body.substring(0, split).trim(), words = split < 0 ? "" : body.substring(split + 1).trim();
        if (target.isEmpty()) return ParsedInline.none();
        boolean web = target.startsWith("http://") || target.startsWith("https://");
        Link link = new Link(web ? target : "js:" + target, null);
        link.appendChild(new Text(words.isEmpty() ? target : words));
        return ParsedInline.of(link, scanner.position());
    }
}
