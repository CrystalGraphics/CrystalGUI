package com.crystalgui.harness.scene.conformance;

import com.crystalgui.style.StyleGroup;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** What the page builders share. */
final class Pages {

    /** The index in cells, read back from the picture: a wrong picture shows another number. */
    static final int BITS = 16;
    /** Where the cells are: a row from here, {@code CELL} wide each. */
    static final int BITS_X = 640, BITS_Y = 596, CELL = 9;

    private Pages() {
    }

    private static final String STAGE = """
            .wpt-stage { width: 800px; height: 600px; background-color: #FFFFFF; overflow: hidden; display: block;
                         pointer-events: none; isolation: isolate; }
            .wpt-bits { position: fixed !important; left: 640px !important; top: 596px !important; flex-direction: row !important; height: 4px !important; z-index: 2147483647 !important; display: flex !important; }
            .wpt-bit { width: 9px !important; height: 4px !important; display: block !important; }
            .wpt-on { background-color: #000000 !important; }
            .wpt-off { background-color: #FFFFFF !important; }
            """;

    /** An 800 by 600 {@code .wpt-stage}, and the cells of {@link #bits}. */
    static final StyleSheet STAGE_SHEET = StyleSheet.parse(STAGE, "the wpt css stage");

    /** {@code index} in cells below the page, read back from its picture. */
    static UIElement bits(int index) {
        UIElement bits = new UIElement().addClass("wpt-bits");
        for (int b = 0; b < BITS; b++) {
            bits.append(new UIElement().addClass("wpt-bit").addClass((index >> b & 1) == 1 ? "wpt-on" : "wpt-off"));
        }
        return bits;
    }

    /** {@code root} in {@code document}, filling it. */
    static void fill(UIDocument document, UIElement root) {
        StyleGroup.defaultPipeline(root.getStyle().getLayoutGroup(), l -> l.widthPercent(100f).heightPercent(100f));
        document.append(root);
    }
}
