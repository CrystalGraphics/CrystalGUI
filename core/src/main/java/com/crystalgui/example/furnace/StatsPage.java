package com.crystalgui.example.furnace;

import com.crystalgui.application.AppContext;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/** The furnace's second page, over the same state: pages are the client's, and moving between them sends nothing. */
final class StatsPage extends UIElement {

    final UIText smelted = new UIText("");
    final Button back = new Button("Back");

    StatsPage(AppContext app) {
        addClass("furnace-stats");
        smelted.bind(UIText.TEXT, app.state(FurnaceApp.STATE).value(f -> f.smelted + " items smelted"));
        back.onPressed.connect(() -> app.nav().back());
        append(smelted, back);
    }
}
