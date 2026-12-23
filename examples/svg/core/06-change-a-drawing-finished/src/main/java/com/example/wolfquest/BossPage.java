package com.example.wolfquest;

import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

import java.util.ArrayList;
import java.util.List;

public final class BossPage extends UIElement {

    private final SvgElement boss = new SvgElement("wolfquest:textures/gui/boss.svg");
    private int health = 200;
    private final List<SvgShape> cracks = new ArrayList<>();

    public BossPage() {
        addClass("page");
        boss.addClass("boss");

        UIText name = new UIText("Vael of the Ashen Peak");
        name.addClass("name");

        UIElement buttons = new UIElement();
        buttons.addClass("buttons");

        append(name, boss, buttons);

        Button hit = new Button("Hit it");
        hit.onPressed.connect(() -> hurt(30));
        Button rest = new Button("Let it rest");
        rest.onPressed.connect(() -> rest());
        buttons.append(hit, rest);
        show();
    }

    private void hurt(int damage) {
        health = Math.max(0, health - damage);
        addCrack();
        show();
    }

    // Makes the drawing match the health
    private void show() {
        boss.shape("health").width(health);
        boss.shape("lost").width(health);
        boss.toggleClass("low", health <= 50);
        boss.setVariable("--rage", "" + (200 - health) / 200f);
    }

    // A crack in the bar, where the last hit stopped
    private void addCrack() {
        int x = 20 + health;
        SvgShape crack = SvgShape.path("M" + x + " 138 l-3 4 l4 3 l-3 5");
        crack.addClass("crack");
        boss.append(crack);
        cracks.add(crack);
    }

    private void rest() {
        health = 200;
        for (SvgShape crack : cracks) {
            boss.remove(crack);
        }
        cracks.clear();
        show();
    }
}
