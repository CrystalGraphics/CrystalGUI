package com.crystalgui.language.grammar;

import static org.junit.Assert.assertEquals;

import com.crystalgui.text.Rope;
import java.util.stream.Collectors;
import org.junit.Assume;
import org.junit.Test;

/** What is in a block under a range is coloured as it is under the older spelling, which the grammar knows. */
public class CssRangesTest {

    private static final String BLOCK = " { .wolf:hover { color: #d9a93f; transition: color 0.2s ease; } }";

    private static String block(String prelude) {
        TreeSitterTokenizer css;
        try {
            css = Grammar.CSS.newTokenizer(null);
        } catch (Throwable nativeUnavailable) {
            Assume.assumeNoException(nativeUnavailable);
            return "";
        }
        String text = prelude + BLOCK;
        return css.tokenize(Rope.of(text), 0, text.length()).stream().filter(each -> each.start() >= prelude.length())
                .map(each -> each.name() + "=" + text.substring(each.start(), each.end())).collect(Collectors.joining("|"));
    }

    @Test
    public void aBlockUnderARangeIsColoured() {
        String usual = block("@media (min-width: 600px)");
        for (String range : new String[] {"@media (width > 600px)", "@media (400px <= width <= 700px)", "@media screen and (height >= 20em)",
                "@container card (width = 300px)", "@media (600px < width)"}) {
            assertEquals(range, usual, block(range));
        }
    }

    @Test
    public void theTextIsAsLong() {
        assertEquals("@media (         width :  700px) {} a > b {}", CssRanges.older("@media (400px <= width <= 700px) {} a > b {}"));
    }
}
