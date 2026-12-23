package com.example.wolfquest;

import com.crystalgraphics.svg.paint.SvgGradient;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class LevelPage extends UIElement {

    private final SvgElement bar = new SvgElement("wolfquest:textures/gui/level.svg");

    public LevelPage() {
        addClass("page");
        bar.addClass("bar");

        UIText level = new UIText("Level 12");
        level.addClass("level");
        UIText next = new UIText("500 to go, and a bonus of 200");
        next.addClass("next");

        append(level, bar, next);

        UIElement choices = new UIElement();
        choices.addClass("choices");
        choices.append(
                choice("Ember", 0xFFFF2E63, 0xFFFFD84D),
                choice("Ocean", 0xFF2F6BFF, 0xFF3DF5D0),
                choice("Meadow", 0xFF1F9E5A, 0xFFE4F76B));
        append(choices);
    }

    // A button that changes the bar's colours
    private Button choice(String name, int from, int to) {
        Button button = new Button(name);
        button.onPressed.connect(() -> sweep(from, to));
        return button;
    }

    // Lays a new sweep of colour over the bar
    private void sweep(int from, int to) {
        bar.remove("sweep");
        bar.append(SvgGradient.linear().id("sweep")
                .userSpace(true).line(0, 0, 300, 0)
                .stop(0, from).stop(1, to));
    }
}
