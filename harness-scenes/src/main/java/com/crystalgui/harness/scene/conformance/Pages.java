package com.crystalgui.harness.scene.conformance;

import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** What the page builders share. */
final class Pages {

    private Pages() {
    }

    /** {@code root} in {@code document}, filling it. */
    static void fill(UIDocument document, UIElement root) {
        StyleGroup.defaultPipeline(root.getStyle().getLayoutGroup(), l -> l.widthPercent(100f).heightPercent(100f));
        document.append(root);
    }
}
