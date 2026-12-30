package com.crystalgui.headless;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;

/**
 * The boxes a geometry fixture is built from: a flex column that neither shrinks nor grows past its content's say,
 * sized to its border, holding its absolute children, with its spaces kept and nothing rounded to whole pixels.
 * {@code core/src/test}'s {@code testsupport.ColumnBoxes} is the same rules for the other source set.
 *
 * <pre>{@code
 * ColumnBoxes.install(document);   // before any sheet of the test's own
 * }</pre>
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
}
