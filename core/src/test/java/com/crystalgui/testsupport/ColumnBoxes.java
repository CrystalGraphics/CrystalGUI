package com.crystalgui.testsupport;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;

/**
 * The boxes a geometry fixture is built from: a flex column that neither shrinks nor grows past its content's say,
 * sized to its border, holding its absolute children, with its spaces kept and nothing rounded to whole pixels.
 *
 * <pre>{@code
 * ColumnBoxes.install(document);                          // before StyleSheet.DEFAULT, so its rules win
 * document.styles().addStylesheet(StyleSheet.DEFAULT);
 * }</pre>
 *
 * <p>In a layer of its own at the engine's origin, so any rule that says otherwise beats it. A test of what the web's
 * starting values do removes it with {@link #remove}.</p>
 */
public final class ColumnBoxes {

    private static final StyleSheet SHEET = StyleSheet.userAgent("@layer test-boxes {\n"
            + "  * { display: flex; flex-direction: column; box-sizing: border-box; position: relative;\n"
            + "      flex-shrink: 0; min-width: 0; min-height: 0; }\n"
            + "  :root { white-space-collapse: preserve; overflow-wrap: break-word; pixel-snap: none; }\n"
            + "}", "test:column-boxes");

    private ColumnBoxes() {
    }

    public static void install(UIDocument document) {
        document.styles().addStylesheet(SHEET);
    }

    public static void remove(UIDocument document) {
        document.styles().removeStylesheet(SHEET);
    }
}
