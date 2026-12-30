package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.sheet.StyleSheet;

/** {@code css/css-transitions/parsing/starting-style-parsing.html}. */
final class CssStartingParsing extends CssPage {

    CssStartingParsing() {
        super("css/css-transitions/parsing/starting-style-parsing.html",
                "");
        css("@starting-style is valid", () -> {
            assertEquals(1, StyleSheet.parse("@starting-style { .a { opacity: 0 } }").getRules().size());
        });
        css("@starting-style div is not valid", () -> {
            assertEquals(0, StyleSheet.parse("@starting-style div { .a { opacity: 0 } }").getRules().size());
        });
        css("@starting-style () is not valid", () -> {
            assertEquals(0, StyleSheet.parse("@starting-style () { .a { opacity: 0 } }").getRules().size());
        });
        css("@starting-style ( {} is not valid", () -> {
            assertEquals(0, StyleSheet.parse("@starting-style ( {} { .a { opacity: 0 } }").getRules().size());
        });
        css("@starting-style } is not valid", () -> {
            assertEquals(0, StyleSheet.parse("@starting-style } { .a { opacity: 0 } }").getRules().size());
        });
    }
}
