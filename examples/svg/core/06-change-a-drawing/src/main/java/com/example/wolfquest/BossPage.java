package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class BossPage extends UIElement {

    private final SvgElement boss = new SvgElement("wolfquest:textures/gui/boss.svg");

    public BossPage() {
        addClass("page");
        boss.addClass("boss");

        UIText name = new UIText("Vael of the Ashen Peak");
        name.addClass("name");

        UIElement buttons = new UIElement();
        buttons.addClass("buttons");

        append(name, boss, buttons);
    }
}
