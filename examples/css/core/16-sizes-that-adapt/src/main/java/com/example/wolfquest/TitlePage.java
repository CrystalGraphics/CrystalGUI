package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class TitlePage extends UIElement {

    public TitlePage() {
        addClass("night");

        UIElement moon = new UIElement();
        moon.addClass("moon");

        UIElement news = new UIElement();
        news.addClass("news");
        news.append(text("news-text", "New: the frozen den is open"));

        append(moon, text("logo", "WOLF QUEST"), text("tagline", "The frozen den"),
                choice("Play"), choice("Options"), choice("Quit"), news);
    }

    private static Button choice(String words) {
        Button choice = new Button(words);
        choice.addClass("choice");
        return choice;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }
}
