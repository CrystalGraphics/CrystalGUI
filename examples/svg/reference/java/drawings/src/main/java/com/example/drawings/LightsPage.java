package com.example.drawings;

import com.crystalgraphics.svg.SvgPoint;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;

import java.util.ArrayList;
import java.util.List;

public final class LightsPage extends UIElement {

    private final SvgElement picture = new SvgElement().viewBox(0, 0, 360, 140);
    private final List<SvgShape> lights = new ArrayList<>();

    public LightsPage() {
        addClass("lights-page");
        picture.addClass("picture");
        picture.append(SvgShape.path("M10 20 Q95 150 180 40 Q265 150 350 20").id("rope"));

        Button another = new Button("Another light");
        another.onPressed.connect(this::hangOne);

        append(picture, another);
        for (int i = 0; i < 5; i++) {
            hangOne();
        }
    }

    private void hangOne() {
        SvgShape light = SvgShape.circle(180, 40, 9);
        light.addClass("light");
        lights.add(light);
        picture.append(light);

        float gap = picture.lengthOf("rope") / (lights.size() + 1);
        for (int i = 0; i < lights.size(); i++) {
            SvgPoint spot = picture.pointAt("rope", gap * (i + 1));
            lights.get(i).cx(spot.x()).cy(spot.y());
        }
    }
}
