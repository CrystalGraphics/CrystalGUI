package com.crystalgui.style.sheet;

import com.crystalgui.style.property.CssWideValue;
import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.ViewportValue;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import com.crystalgui.style.variable.DeferredValue;
import com.crystalgui.style.variable.StyleEnvironment;
import com.crystalgui.style.variable.VarText;
import com.crystalgui.ui.dom.UIElementRegistry;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertTrue;

/**
 * <b>Every declaration a shipped sheet writes is one the parser takes.</b>
 *
 * <p>A declaration the parser does not take is dropped with a warning, which reads as a style that
 * silently does nothing: an unknown or misspelt property, a longhand only its shorthand may write, a
 * shorthand whose parts do not parse, or a value that does not compute, such as a length written
 * without its unit. Variables resolve against every shipped sheet's, as the themes supply them.</p>
 */
public class ShippedSheetsParseTest {

    @Test
    public void everyShippedDeclarationParses() {
        UIElementRegistry.bootstrap();
        Map<String, List<CssSyntax.Rule>> sheets = new LinkedHashMap<>();
        Map<String, VarText> definitions = new HashMap<>();
        for (String path : sheets()) {
            String css = CgIO.loadSource(path);
            if (css == null) continue;
            List<CssSyntax.Rule> rules = CssSyntax.rules(css);
            sheets.put(path, rules);
            for (CssSyntax.Rule rule : rules) {
                // A registered property has a value before any rule declares one, as one Java sets does
                if (rule.atRule() != null && rule.atRule().equalsIgnoreCase("@property")) {
                    String name = css.substring(rule.start() + rule.atRule().length(), rule.bodyStart() - 1).trim();
                    PropertyRule.parse(name, rule.declarations(), SourcePlace.INLINE)
                            .filter(read -> read.initial() != null)
                            .ifPresent(read -> definitions.putIfAbsent(read.name(), read.initial()));
                }
                for (CssSyntax.Declaration each : rule.declarations()) {
                    if (each.isCustom()) definitions.put(each.name(), VarText.parse(measured(each.value())));
                }
            }
        }
        assertTrue("the shipped sheets are not being read: " + sheets.keySet(), sheets.size() >= 15);
        // Java sets these, on each taskbar button
        for (String index : List.of("--taskbar-rise-index")) {
            definitions.putIfAbsent(index, VarText.parse("1"));
        }
        StyleEnvironment environment = StyleEnvironment.EMPTY.with(definitions);

        List<String> failures = new ArrayList<>();
        int checked = 0;
        for (Map.Entry<String, List<CssSyntax.Rule>> sheet : sheets.entrySet()) {
            for (CssSyntax.Rule rule : sheet.getValue()) {
                if (rule.atRule() != null) {
                    // An @font-face's declarations are its descriptors, which no property parses
                    if (rule.atRule().equalsIgnoreCase("@font-face")
                            && FontFaceRule.parse(rule.declarations(), SourcePlace.INLINE, null).isEmpty()) {
                        failures.add("an @font-face is skipped  (" + sheet.getKey() + ")");
                    }
                    continue;
                }
                for (CssSyntax.Declaration each : rule.declarations()) {
                    if (each.isCustom()) continue;
                    checked++;
                    List<StyleRule.Declaration> out = new ArrayList<>();
                    DeclarationParser.parse(out, new CssSyntax.Declaration(each.name(), measured(each.value()),
                            each.important(), each.start(), each.end(), each.nameStart(), each.nameEnd(),
                            each.valueStart(), each.valueEnd(), each.valueLimit()), SourcePlace.INLINE);
                    String where = each.name() + ": " + each.value() + "  (" + sheet.getKey() + ")";
                    if (out.isEmpty()) failures.add("dropped  " + where);
                    for (StyleRule.Declaration d : out) {
                        StyleValue<?> value = d.value() instanceof DeferredValue<?> deferred
                                ? deferred.resolve(environment) : d.value();
                        // `inherit` and its kin hold no value of their own
                        if (value == null || !(value instanceof CssWideValue) && value.compute() == null) {
                            failures.add(d.property().name + " does not parse  " + where);
                        }
                    }
                }
            }
        }
        assertTrue("only " + checked + " declarations read", checked > 1000);
        assertTrue(failures.size() + " shipped declarations the parser does not take:" + System.lineSeparator() + "  "
                        + String.join(System.lineSeparator() + "  ", failures.subList(0, Math.min(40, failures.size()))),
                failures.isEmpty());
    }

    /* A size measured against the screen or a container has no number until there is one: read against a stand-in */
    private static String measured(String value) {
        return ViewportValue.uses(value) ? ViewportValue.inPixels(value, 1280f, 720f, 10f, 640f, 480f) : value;
    }

    /** The user-agent parts, the themes, and the app sheets, as ShippedStyleRoundTripTest reads them. */
    private static List<String> sheets() {
        List<String> paths = new ArrayList<>(StyleSheet.DEFAULT.importedFiles());
        paths.add("crystalgui:ui/themes/base.css");
        paths.add("crystalgui:ui/themes/crystal-dark.css");
        paths.add("crystalgui:ui/schemes/base.css");
        paths.add("crystalgui:ui/schemes/islands-dark.css");
        paths.addAll(StyleSheetRegistry.of("crystalgui:ore").importedFiles());
        return paths;
    }
}
