package com.crystalgui.conformance;

import java.io.IOException;
import java.util.List;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.config.Configurator;
import org.junit.Test;

import com.crystalgui.style.property.CssWideValue;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.sheet.DeclarationParser;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.variable.DeferredValue;

/**
 * Whether CrystalGUI takes and refuses the CSS that a browser does: every value in web-platform-tests' parsing pages,
 * read as a stylesheet reads it. The cases are theirs, Copyright web-platform-tests contributors, BSD-3-Clause.
 */
public class ReadingConformanceTest {

    @Test
    public void takesAndRefusesWhatChromeDoes() throws IOException {
        // Each refused value is a warning, and thousands are meant to be refused
        Configurator.setRootLevel(Level.OFF);
        Configurator.setAllLevels("", Level.OFF);
        Score score = new Score("reading");
        Recording.open("reading").forEach((page, test) -> {
            boolean valid = test.kind().equals("valid");
            if (!valid && !test.kind().equals("invalid")) {
                score.leaveOut("not played yet: " + test.kind());
            } else if (valid ? "".equals(test.text("is")) : !test.chrome()) {
                score.leaveOut("Chrome fails it too");
            } else {
                String css = test.property() + ": " + test.value();
                score.check(page.path(), (valid ? "takes " : "refuses ") + css, () -> {
                    boolean took = takes(css);
                    return took == valid ? null : took ? "taken" : "refused";
                });
            }
        });
        score.hold();
    }

    /** A value no property reads is kept as a declaration that comes to nothing, so each is asked. */
    private static boolean takes(String css) {
        List<StyleRule.Declaration> declared = DeclarationParser.parseBlock(css);
        for (StyleRule.Declaration each : declared) {
            StyleValue<?> value = each.value();
            // var() and the CSS-wide keywords come to something only on an element
            if (!(value instanceof DeferredValue<?>) && !(value instanceof CssWideValue<?>) && value.compute() == null) return false;
        }
        return !declared.isEmpty();
    }
}
