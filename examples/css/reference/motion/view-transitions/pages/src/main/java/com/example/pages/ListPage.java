package com.example.pages;

import com.crystalgui.application.AppContext;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/** A small gem with a name, and a button that opens its page. */
final class ListPage extends UIElement {

    ListPage(AppContext app) {
        addClass("list-page");
        UIElement gem = new UIElement();
        gem.addClass("gem");
        UIElement row = new UIElement();
        row.addClass("row");
        row.append(gem, new UIText("Emerald"));
        Button open = new Button("Open");
        open.onPressed.connect(() -> app.nav().push("detail"));
        append(row, open);
    }
}
