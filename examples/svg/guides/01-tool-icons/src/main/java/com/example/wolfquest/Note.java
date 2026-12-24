package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.text.UIText;

/** One recording: a big play button, its name and length, and two small tools. */
final class Note extends UIElement {

    final String name;
    final String length;

    Note(NotesPage page, String name, String length) {
        this.name = name;
        this.length = length;
        addClass("note");

        UIText title = new UIText(name);
        title.addClass("title");
        UIText time = new UIText(length);
        time.addClass("time");

        append(tool("play", "Play or pause", () -> page.play(this)),
                title, time,
                tool("copy", "Copy", () -> page.copy(this)),
                tool("delete", "Delete", () -> page.delete(this)));
    }

    // A button with no words. Its class chooses its icon, and the tooltip says what it does
    private static Button tool(String icon, String does, Runnable action) {
        Button button = new Button();
        button.addClass("tool");
        button.addClass(icon);
        Tooltip.attach(button, does);
        button.onPressed.connect(action::run);
        return button;
    }
}
