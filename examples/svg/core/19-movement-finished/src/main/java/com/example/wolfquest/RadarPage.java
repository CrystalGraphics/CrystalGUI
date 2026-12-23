package com.example.wolfquest;

import com.crystalgraphics.svg.anim.SvgAnimation;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class RadarPage extends UIElement {

    private final SvgElement radar = new SvgElement("wolfquest:textures/gui/radar.svg");

    public RadarPage() {
        addClass("page");
        radar.addClass("radar");

        append(radar, new UIText("Looking for boats nearby"));

        ship("M36 104 C36 60 104 56 100 96 S36 148 36 104 Z", "8s");
        ship("M196 150 C214 196 120 214 118 184 S178 104 196 150 Z", "8s");
    }

    // A ship that sails along a route, again and again
    private void ship(String route, String time) {
        SvgShape ship = SvgShape.path("M-6 -5 L8 0 L-6 5 L-3 0 Z");
        ship.addClass("ship");
        ship.append(SvgAnimation.animateMotion(route)
                .rotate("auto").dur(time).repeatIndefinitely());
        radar.append("found", ship);
    }
}
