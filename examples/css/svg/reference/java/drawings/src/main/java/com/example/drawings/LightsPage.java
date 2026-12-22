package com.example.drawings;

import com.crystalgraphics.svg.SvgGeometry;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;

import java.util.ArrayList;
import java.util.List;

public final class LightsPage extends UIElement {

    private final SvgElement picture = new SvgElement().viewBox(0, 0, 360, 140);
    private final SvgShape rope = SvgShape.path("M10 20 Q95 150 180 40 Q265 150 350 20");
    private final List<SvgShape> lights = new ArrayList<>();

    public LightsPage() {
        addClass("lights-page");
        picture.addClass("picture");
        rope.addClass("rope");
        picture.append(rope);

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

        float length = SvgGeometry.totalLength(rope);
        for (int i = 0; i < lights.size(); i++) {
            float[] spot = SvgGeometry.pointAtLength(rope, length * (i + 1) / (lights.size() + 1));
            lights.get(i).cx(spot[0]).cy(spot[1]);             // spot[2] is the rope's angle there
        }
    }
}
