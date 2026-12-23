package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;

public final class BadgePage extends UIElement {

    private final SvgElement badge = new SvgElement("wolfquest:textures/gui/badge.svg");

    public BadgePage() {
        addClass("page");
        badge.addClass("badge");

        UIElement people = new UIElement();
        people.addClass("people");
        people.append(
                person("12", "MASTER BAKER", "Mira"),
                person("31", "CLOCK DOCTOR", "Kofi"),
                person("7", "KEEPER OF THE KEYS", "Bartholomew Fitzgerald-Jones"));

        append(badge, people);
        badge.text("name").fitWithin(164);
    }

    // A button that shows somebody's badge
    private Button person(String level, String title, String name) {
        Button button = new Button(name.split(" ")[0]);
        button.onPressed.connect(() -> show(level, title, name));
        return button;
    }

    private void show(String level, String title, String name) {
        badge.text("rank").content(level);
        badge.text("title").content(title);
        badge.text("name").content(name);
    }
}
