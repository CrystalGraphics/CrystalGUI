package com.example.lands;

import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

public final class CurvePage extends UIElement {

    private final SvgShape arms = SvgShape.path("");
    private final SvgShape curve = SvgShape.path("");
    private final SvgShape handle = SvgShape.circle(0, 0, 9);

    public CurvePage() {
        addClass("curve-page");
        arms.addClass("arms");
        curve.addClass("curve");
        handle.addClass("handle");

        SvgElement graph = new SvgElement().viewBox(0, 0, 240, 160);
        graph.addClass("graph");
        graph.append(arms).append(curve).append(handle);
        graph.onDrag(handle, this::bend);                    // each time the handle's dragged somewhere

        append(graph);
        bend(60, 50);
    }

    private void bend(float x, float y) {
        float hx = Math.max(10, Math.min(230, x));           // no further than the graph's edges
        float hy = Math.max(10, Math.min(150, y));
        handle.moveTo(hx, hy);
        arms.d(p -> p.move(20, 140).line(hx, hy).line(220, 20));
        curve.d(p -> p.move(20, 140).quad(hx, hy, 220, 20));
    }
}
