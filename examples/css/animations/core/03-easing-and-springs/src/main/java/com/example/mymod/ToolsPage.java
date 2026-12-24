package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;

/** Eight tools in a row. Each springs up as the pointer passes. */
public final class ToolsPage extends UIElement {

    public ToolsPage() {
        addClass("table");
        UIElement row = new UIElement();
        row.addClass("tools");
        for (String name : new String[] {"edit", "cut", "copy", "paste", "search", "link", "undo", "settings"}) {
            UIElement tool = new UIElement();
            tool.addClass("tool");
            tool.addClass(name);

            // The place catches the pointer, and the tool in it moves
            UIElement place = new UIElement();
            place.addClass("place");
            place.append(tool);
            row.append(place);
        }
        append(row);
    }
}
