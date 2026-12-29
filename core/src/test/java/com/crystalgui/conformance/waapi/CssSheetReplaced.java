package com.crystalgui.conformance.waapi;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-style-element-replaced-with-keyframes-rule-of-same-name.html}. */
final class CssSheetReplaced extends CssPage {

    CssSheetReplaced() {
        super("css/css-animations/animation-style-element-replaced-with-keyframes-rule-of-same-name.html",
                "");
        css("Replacing a <style> element with a new <style> element while both containing the different @keyframes rule with the same name dynamically updates running animations.", () -> {
            UIElement div = addDiv();
            StyleSheet original = StyleSheet.parse("@keyframes anim-custom { from, to { left: 100px } }");
            document.styles().addStylesheet(original);
            style(div, "animation", "anim-custom 100s");
            assertStyle(div, "left", "100px");
            document.styles().removeStylesheet(original);
            document.styles().addStylesheet(StyleSheet.parse("@keyframes anim-custom { from, to { left: 200px } }"));
            assertStyle(div, "left", "200px");
        });
    }
}
