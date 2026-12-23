package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class TicketsPage extends UIElement {

    public TicketsPage() {
        addClass("page");

        UIText words = new UIText("2 tickets for the harbour lights");
        words.addClass("words");
        SvgElement checkout = new SvgElement("wolfquest:textures/gui/checkout.svg");
        checkout.addClass("checkout");

        append(words, checkout);
    }
}
