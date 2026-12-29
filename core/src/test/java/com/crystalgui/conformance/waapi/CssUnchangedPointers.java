package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/no-transition-for-unchanged-pointer-valued-properties.html}. */
final class CssUnchangedPointers extends CssPage {

    CssUnchangedPointers() {
        super("css/css-transitions/no-transition-for-unchanged-pointer-valued-properties.html",
                "#target { transition: 100s allow-discrete; transition-property: scrollbar-color, quotes, list-style-type, font-feature-settings, font-variant-alternates; scrollbar-color: red blue; quotes: \"<\" \">\"; list-style-type: square; font-feature-settings: 'liga' 0; font-variant-alternates: historical-forms }");
        css("Restyling without changing computed values starts no transitions", () -> {
            UIElement div = addDiv();
            div.setId("target");
            styleOf(div, "color");
            assertEquals(0, div.getAnimations().size());
            style(div, "--unused", "1");
            styleOf(div, "scrollbar-color");
            assertEquals(0, div.getAnimations().size());
        });
    }
}
