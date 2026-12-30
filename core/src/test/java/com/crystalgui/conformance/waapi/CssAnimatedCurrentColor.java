package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.visual.svg.SvgProperties;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/svg-color-visited-currentcolor.html}: no link is visited here, so only the colour. */
final class CssAnimatedCurrentColor extends CssPage {

    CssAnimatedCurrentColor() {
        super("css/css-animations/svg-color-visited-currentcolor.html",
                ".link { color: rgb(0, 255, 0) } @keyframes anim-flood { from, to { flood-color: currentColor } } @keyframes anim-lighting { from, to { lighting-color: currentColor } } @keyframes anim-stop { from, to { stop-color: currentColor } } .probe-flood { color: inherit; animation: anim-flood 1s paused } .probe-lighting { color: inherit; animation: anim-lighting 1s paused } .probe-stop { color: inherit; animation: anim-stop 1s paused }");
        for (StyleProperty<StyleColor> property : List.of(SvgProperties.FLOOD_COLOR, SvgProperties.LIGHTING_COLOR,
                SvgProperties.STOP_COLOR)) {
            String each = property.name.substring(0, property.name.indexOf('-'));
            css(property.name + " currentColor animation resolves to unvisited link color", () -> {
                UIElement link = addDiv();
                link.addClass("link");
                UIElement probe = new UIElement();
                probe.addClass("probe-" + each);
                link.append(probe);
                frame(0);
                assertEquals(0xFF00FF00, probe.computedStyle().argb(property));
            });
        }
    }
}
