package com.example.mymod;

import com.crystalgraphics.easing.CgSpringEasing;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.style.animation.AnimatedValue;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

/** A needle that's sent somewhere new all the time, and a flag that never arrives anywhere. */
public final class WindPage extends UIElement {

    private final UIElement needle = new UIElement();
    private final AnimatedValue wind = new AnimatedValue(needle, now -> needle.setVariable("--turn", now.value() + "deg"), 0)
            .threshold(0.1f);
    private final SvgShape flag = SvgShape.polyline();
    private float seconds;

    public WindPage() {
        addClass("page");
        needle.addClass("needle");
        UIElement dial = new UIElement();
        dial.addClass("dial");
        dial.append(needle);

        flag.addClass("flag");
        SvgElement drawing = new SvgElement().viewBox(0, 0, 180, 180);
        drawing.addClass("drawing");
        drawing.append(SvgShape.line(12, 10, 12, 176).addClass("pole"));
        drawing.append(flag);
        append(dial, drawing);
        wave();
    }

    @Override
    protected void connected() {
        super.connected();
        document().scheduler().repeat(this, 0.4, () -> {
            float gust = (float) (Math.random() * 180 - 90);
            wind.animateTo(CgSpringEasing.visual(0.3, 0.7, 0), gust);
        });
        document().scheduler().every(this, delta -> {
            seconds += delta;
            wave();
        });
    }

    /** The flag at this moment. It swings more the further it is from the pole. */
    private void wave() {
        float[] points = new float[60];
        for (int i = 0; i < 30; i++) {
            points[2 * i] = 14 + 5 * i;
            points[2 * i + 1] = (float) (60 + i * 0.7 * Math.sin(i * 0.3 - seconds * 6));
        }
        flag.points(points);
    }
}
