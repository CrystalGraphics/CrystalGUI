package com.example.drawings;

import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;

public final class CompassPage extends UIElement {

    private int facing;                                        // in degrees

    public CompassPage() {
        addClass("compass-page");

        SvgShape rim = SvgShape.circle(60, 60, 52);
        rim.addClass("rim");
        SvgShape needle = SvgShape.path("M60 18 L70 60 L60 102 L50 60 Z");
        needle.addClass("needle");
        SvgShape tip = SvgShape.path("M60 18 L70 60 H50 Z");
        tip.addClass("needle");
        tip.addClass("tip");

        SvgElement compass = new SvgElement().viewBox(0, 0, 120, 120);
        compass.addClass("compass");
        compass.append(rim).append(needle).append(tip);

        Button left = new Button("Turn left");
        left.onPressed.connect(() -> face(facing - 45));
        Button right = new Button("Turn right");
        right.onPressed.connect(() -> face(facing + 45));
        UIElement buttons = new UIElement();
        buttons.addClass("buttons");
        buttons.append(left, right);

        append(compass, buttons);
        face(0);
    }

    private void face(int degrees) {
        facing = degrees;
        setVariable("--north", -degrees + "deg");              // the needle's CSS uses this
    }
}
