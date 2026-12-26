package com.crystalgui.conformance;

import static org.junit.Assume.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.BitSet;
import java.util.function.Function;

import org.junit.Test;

import com.crystalgui.text.Graphemes;
import com.crystalgui.text.WordClassifier;

/**
 * The editor's characters and words against Unicode's own test files, after
 * {@code python -I tools/conformance/unicode.py}. Order and line breaks are CrystalGraphics', in its
 * {@code UnicodeConformanceTest}.
 */
public class TextConformanceTest {

    /** Where the caret stops and Backspace deletes. */
    @Test
    public void characters() throws IOException {
        play("text-characters", "GraphemeBreakTest.txt", text -> {
            BitSet at = new BitSet();
            for (int i = 0; i < text.length(); i = Graphemes.next(text, i)) at.set(i);
            return at;
        });
    }

    /**
     * Ctrl+arrow and double-click know no boundaries as such, only each character's class: a word, a separator or a
     * space. A run of one class is what they step over, so a boundary is scored wherever the class changes.
     */
    @Test
    public void words() throws IOException {
        play("text-words", "WordBreakTest.txt", text -> {
            BitSet at = new BitSet();
            for (int i = 1; i < text.length(); i++) {
                if (WordClassifier.DEFAULT.classify(text.charAt(i - 1)) != WordClassifier.DEFAULT.classify(text.charAt(i))) {
                    at.set(i);
                }
            }
            return at;
        });
    }

    /** A file of {@code × 0061 ÷ 0062 ÷} lines: ÷ is a boundary. Only those between two characters are compared. */
    private static void play(String suite, String file, Function<String, BitSet> ours) throws IOException {
        Path data = Paths.get(System.getProperty("user.home"), ".cache", "crystalgui", "unicode", "18.0.0", file);
        assumeTrue("Not run: python -I tools/conformance/unicode.py downloads " + file, Files.isRegularFile(data));
        Score score = new Score(suite);
        for (String line : Files.readAllLines(data, StandardCharsets.UTF_8)) {
            int hash = line.indexOf('#');
            String marks = (hash < 0 ? line : line.substring(0, hash)).trim();
            if (marks.isEmpty()) continue;
            StringBuilder text = new StringBuilder();
            BitSet expected = new BitSet();
            for (String token : marks.split("\\s+")) {
                if (token.equals("÷")) expected.set(text.length());
                else if (!token.equals("×")) text.appendCodePoint(Integer.parseInt(token, 16));
            }
            score.check(file, marks, () -> {
                BitSet found = ours.apply(text.toString());
                BitSet between = new BitSet();
                for (int i = 1; i < text.length(); i++) between.set(i, found.get(i));
                BitSet wanted = expected.get(0, text.length());
                wanted.clear(0);
                return between.equals(wanted) ? null : "breaks at " + between + ", not " + wanted;
            });
        }
        score.hold();
    }
}
