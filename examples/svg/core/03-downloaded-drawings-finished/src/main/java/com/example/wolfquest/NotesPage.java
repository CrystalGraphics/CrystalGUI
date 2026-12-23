package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class NotesPage extends UIElement {

    public NotesPage() {
        addClass("page");

        UIElement toolbar = new UIElement();
        toolbar.addClass("toolbar");
        toolbar.append(tool("save"), tool("undo"), tool("search"), tool("settings"), heart());

        UIText title = new UIText("Saturday");
        title.addClass("title");
        UIText note = new UIText("Mend the fence before the wolves notice. Then find out who keeps eating the pumpkins.");

        Checkbox light = new Checkbox("Light theme");
        light.attachListener(on -> setTheme(on ? "crystalgui:crystal-light" : "crystalgui:crystal-dark"));

        append(toolbar, title, note, light);
    }

    // A button with an empty element in it. The stylesheet gives that element its picture
    private Button tool(String name) {
        UIElement picture = new UIElement();
        picture.addClass("icon");
        picture.addClass(name);

        Button button = new Button();
        button.addClass("tool");
        button.append(picture);
        return button;
    }

    // The heart is on the page itself, so the stylesheet can reach its shapes
    private Button heart() {
        SvgElement picture = new SvgElement("wolfquest:textures/gui/heart.svg");
        picture.addClass("icon");

        Button button = new Button();
        button.addClass("tool");
        button.append(picture);
        button.onPressed.connect(() -> button.toggleClass("liked", !button.hasClass("liked")));
        return button;
    }
}
