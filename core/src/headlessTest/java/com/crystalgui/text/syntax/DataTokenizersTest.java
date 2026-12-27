package com.crystalgui.text.syntax;

import static org.junit.Assert.assertEquals;

import com.crystalgui.text.Rope;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Test;

/** What {@link JsonTokenizer} and {@link YamlTokenizer} call each piece, and that a part of a file is as the whole says. */
public class DataTokenizersTest {

    private static String read(SyntaxTokenizer tokenizer, String text, int from, int to) {
        return tokenizer.tokenize(Rope.of(text), from, to).stream()
                .filter(each -> !each.name().startsWith("punctuation") && !each.name().equals("operator"))
                .map(each -> each.name() + "=" + text.substring(each.start(), each.end())).collect(Collectors.joining("|"));
    }

    private static void whole(SyntaxTokenizer tokenizer, String text, String expected) {
        assertEquals(expected, read(tokenizer, text, 0, text.length()));
        // Asked line by line, as an editor does
        int at = 0;
        for (String line : text.split("\n")) {
            List<SyntaxToken> all = tokenizer.tokenize(Rope.of(text), 0, text.length());
            int from = at, to = at + line.length();
            assertEquals(line, in(all, from, to), in(tokenizer.tokenize(Rope.of(text), from, to), from, to));
            at = to + 1;
        }
    }

    /** Those in a range, cut to it: one that goes on past it is asked for again there. */
    private static List<SyntaxToken> in(List<SyntaxToken> tokens, int from, int to) {
        return tokens.stream().filter(each -> each.end() > from && each.start() < to)
                .map(each -> new SyntaxToken(Math.max(from, each.start()), Math.min(to, each.end()), each.name())).toList();
    }

    @Test
    public void json() {
        whole(new JsonTokenizer(), "{\n  \"a\\n\": \"b\\u00e9\", // note\n  key: [1, -2.5e+3, true, null],\n  /* two\n  \"lines\": 1 */ 'x': 0\n}",
                "variable.member=\"a\\n\"|string.escape=\\n|string=\"b\\u00e9\"|string.escape=\\u00e9|comment=// note|variable.member=key"
                        + "|number=1|number=-2.5e+3|boolean=true|constant.builtin=null|comment=/* two\n  \"lines\": 1 */|variable.member='x'|number=0");
    }

    @Test
    public void yaml() {
        whole(new YamlTokenizer(), "---\n# note\nname: it's plain # why\n\"quoted key\": 'it''s'\nlist:\n  - a: 1\n  - &one b c: http://x.y/#z\n"
                        + "text: |\n  not: a key\n  # nor a comment\nflow: {a: [1, \"two\"], b: *one}\nlong: \"starts\n  key: ends\"\nlast: 2",
                "comment.doc=# note|keyword=name|comment.doc=# why|keyword=\"quoted key\"|string='it''s'|keyword=list|keyword=a|keyword=b c"
                        + "|keyword=text|keyword=flow|keyword=a|string=\"two\"|keyword=b|keyword=long|string=\"starts|string=  key: ends\"|keyword=last");
    }
}
