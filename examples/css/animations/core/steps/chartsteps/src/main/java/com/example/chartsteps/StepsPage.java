package com.example.chartsteps;

import com.crystalgraphics.easing.CgEasings;
import com.crystalgraphics.easing.CgSpringEasing;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.style.animation.AnimatedValue;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

import java.util.Arrays;
import java.util.Locale;

/** How far somebody walked: a total, a scale and a line. */
public final class StepsPage extends UIElement {

    /** Steps on each day of a week, on each day of a month, and in each month of a year. */
    private static final int[] WEEK = {6200, 9800, 7400, 11300, 8100, 5200, 9500};
    private static final int[] MONTH = {8900, 10600, 10200, 11500, 6000, 6500, 9000, 7500, 12300, 15000,
            8800, 7400, 7700, 6800, 9900, 9800, 10500, 8600, 7800, 8100,
            7400, 10200, 10700, 12400, 8500, 7400, 7100, 7900, 8900, 12780};
    private static final int[] YEAR = {183000, 209000, 199000, 229000, 262000, 273000,
            254000, 253000, 257000, 243000, 230000, 192950};

    /** How many points the line has, whatever it shows. */
    private static final int POINTS = 30;
    private static final CgSpringEasing GLIDE = CgSpringEasing.visual(0, 0.6, 0);

    private final int step;
    private final UIText total = text("total", "0");
    private final AnimatedValue average = new AnimatedValue(total, now -> write(now.value()), 0);
    private final UIText topLabel = text("label", "0");
    private final UIText middleLabel = text("label", "0");
    private final SvgShape line = SvgShape.polyline();
    private final SvgShape under = SvgShape.polygon();
    private final SvgElement chart = new SvgElement().viewBox(0, 0, 440, 200);
    private final AnimatedValue shape = new AnimatedValue(chart, now -> {
        if (step() == 5) {
            drawScale(now.value(POINTS));
        }
        drawLine(all(now), step() == 5 ? now.value(POINTS) : 15000);
    }, new float[POINTS + 1]);

    public StepsPage(int step) {
        this.step = step;
        addClass("page");
        line.addClass("line");
        under.addClass("under");
        chart.addClass("chart");
        chart.append(under);
        chart.append(line);

        append(box("ranges", range("Week", WEEK, 8214, 15000), range("Month", MONTH, 9106, 15000),
                        range("Year", YEAR, 7630, 300000)),
                box("sum", total, text("label", "steps a day")),
                box("plot", box("scale", topLabel, middleLabel, text("label", "0")), chart));
        show(WEEK, 8214, 15000, true);
    }

    private int step() {
        return step;
    }

    private void write(float steps) {
        total.setText(step == 1 ? "" + Math.round(steps) : String.format(Locale.US, "%,d", Math.round(steps)));
    }

    private void show(int[] steps, int perDay, int top, boolean glide) {
        if (step < 3) {
            average.animateTo(0.6, CgEasings.EASE_OUT, perDay);
        } else {
            average.animateTo(GLIDE, perDay);
        }
        if (step < 4) {
            drawScale(top);
            drawLine(spread(steps), top);
            return;
        }
        float[] goal = Arrays.copyOf(spread(steps), POINTS + 1);
        goal[POINTS] = top;
        if (step == 4) {
            drawScale(top);
        }
        shape.animateTo(GLIDE, goal);
    }

    private Button range(String name, int[] steps, int perDay, int top) {
        Button button = new Button(name);
        button.onPressed.connect(() -> show(steps, perDay, top, true));
        return button;
    }

    private void drawScale(float top) {
        topLabel.setText(hundreds(top));
        middleLabel.setText(hundreds(top / 2));
    }

    private static String hundreds(float steps) {
        return String.format(Locale.US, "%,d", Math.round(steps / 100) * 100);
    }

    /** Draws the line through these heights, from left to right. One that's as high as `top` touches the top. */
    private void drawLine(float[] heights, float top) {
        float[] points = new float[2 * POINTS];
        for (int i = 0; i < POINTS; i++) {
            points[2 * i] = 440f * i / (POINTS - 1);
            points[2 * i + 1] = 200 - 200 * heights[i] / top;
        }
        line.points(points);

        float[] filled = Arrays.copyOf(points, points.length + 4);
        filled[points.length] = 440;
        filled[points.length + 1] = 200;
        filled[points.length + 3] = 200;
        under.points(filled);
    }

    /** Any number of steps as 30 heights, with the ones between two days filled in. */
    private static float[] spread(int[] steps) {
        float[] heights = new float[POINTS];
        for (int i = 0; i < POINTS; i++) {
            float at = (steps.length - 1f) * i / (POINTS - 1);
            int before = (int) at;
            int after = Math.min(before + 1, steps.length - 1);
            heights[i] = steps[before] + (steps[after] - steps[before]) * (at - before);
        }
        return heights;
    }

    /** All the numbers in it, as they are now. */
    private static float[] all(AnimatedValue now) {
        float[] numbers = new float[now.size()];
        for (int i = 0; i < numbers.length; i++) {
            numbers[i] = now.value(i);
        }
        return numbers;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }

    private static UIElement box(String name, UIElement... inside) {
        UIElement box = new UIElement();
        box.addClass(name);
        box.append(inside);
        return box;
    }
}
