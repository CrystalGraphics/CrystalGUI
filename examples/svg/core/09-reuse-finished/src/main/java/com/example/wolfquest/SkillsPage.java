package com.example.wolfquest;

import com.crystalgraphics.svg.element.SvgGroup;
import com.crystalgraphics.svg.element.SvgUse;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

public final class SkillsPage extends UIElement {

    private final SvgElement tree = new SvgElement("wolfquest:textures/gui/skills.svg");

    public SkillsPage() {
        addClass("page");
        tree.addClass("tree");
        append(tree);

        skill("heart", 160, 178, "done");
        skill("blade", 96, 142, "done");
        skill("flame", 160, 122, "done");
        skill("shield", 224, 142, "ready");
        skill("bolt", 108, 92, "ready");
        skill("blade", 52, 104, "done");
        skill("blade", 52, 60, "ready");
        skill("heart", 212, 92, "locked");
        skill("shield", 268, 104, "locked");
        skill("shield", 268, 60, "locked");
        skill("star", 160, 40, "locked").resize(1.7f);
    }

    // Puts one skill on the tree: its node, and its picture in front
    private SvgGroup skill(String picture, float x, float y, String state) {
        SvgGroup skill = new SvgGroup();
        skill.append(new SvgUse("node"));
        skill.append(new SvgUse(picture).at(-8, -8).size(16, 16).addClass("icon"));
        skill.addClass(state);
        skill.moveTo(x, y);
        tree.append(skill);
        return skill;
    }
}
