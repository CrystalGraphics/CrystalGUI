package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

public final class SkillsPage extends UIElement {

    private final SvgElement tree = new SvgElement("wolfquest:textures/gui/skills.svg");

    public SkillsPage() {
        addClass("page");
        tree.addClass("tree");
        append(tree);
    }
}
