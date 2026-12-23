package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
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
    }
}
