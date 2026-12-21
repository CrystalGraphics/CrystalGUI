package com.example.pages;

import com.crystalgui.application.AppContext;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/** The same gem, big, and a button back. */
final class DetailPage extends UIElement {

    DetailPage(AppContext app) {
        addClass("detail-page");
        UIElement gem = new UIElement();
        gem.addClass("gem");
        UIText name = new UIText("Emerald");
        name.addClass("name");
        Button back = new Button("Back");
        back.onPressed.connect(() -> app.nav().back());
        append(gem, name, back);
    }
}
