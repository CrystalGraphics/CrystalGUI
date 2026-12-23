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

        checkout.onClick("pay", () -> {
            checkout.remove("pay");
            words.setText("Asking your bank...");
            checkout.play("wait");
        });
        // In a real app: when the bank's answer is here
        checkout.animation("wait").onEnd(() -> checkout.play("ring"));
        checkout.animation("burst").onEnd(() -> words.setText("Thank you! See you at seven."));
    }
}
