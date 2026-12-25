package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/** The main menu of a game. */
public final class MenuPage extends UIElement {

    private final Button resume = button("resume", "Continue: Day 12", box("arrow"));
    private final UIElement erase = box("erase", new Button("Erase this save"));
    private final UIElement levels = box("levels", level("Calm", "No storms"), level("Fair", "As it's meant"), level("Harsh", "One life"));

    public MenuPage() {
        addClass("page");
        append(box("layer sky"), box("layer far"), box("layer mid"), box("layer water"), box("layer near"), box("layer shade"),
                box("menu",
                        text("name", "The Frozen"), text("name", "Harbour"),
                        button("play", "Play"),
                        resume,
                        box("plain", new Button("Settings")),
                        box("plain", new Button("Credits")),
                        levels,
                        erase));
    }

    /** One of the three difficulties. */
    private UIElement level(String name, String about) {
        UIElement level = box("level", text("label", name), text("about", about));
        level.onMouseDown.connect(press -> choose(level));
        return level;
    }

    private void choose(UIElement level) {
        for (UIElement other : levels.children()) {
            other.removeClass("chosen");
        }
        level.addClass("chosen");
    }

    private static Button button(String name, String words, UIElement... inside) {
        Button button = new Button(words);
        button.addClass(name);
        button.append(inside);
        return button;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }

    /** An element with these classes, with a space between them. */
    private static UIElement box(String names, UIElement... inside) {
        UIElement box = new UIElement();
        for (String name : names.split(" ")) {
            box.addClass(name);
        }
        box.append(inside);
        return box;
    }
}
