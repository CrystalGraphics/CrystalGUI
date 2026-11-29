package com.example.bank.ui;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** The two places gold can be, side by side: the player's wallet and the bank. */
final class Places extends UIElement {

    final GoldAmount wallet = new GoldAmount();
    final GoldAmount bank = new GoldAmount();

    Places() {
        addClass("places");
        UIElement bankPlace = place("bank.bank", bank);
        bankPlace.addClass("bank");
        append(place("bank.wallet", wallet), bankPlace);
    }

    private static UIElement place(String name, GoldAmount gold) {
        UIElement place = new UIElement();
        place.addClass("place");
        UIText caption = new UIText(Text.of(name));
        caption.addClass("caption");
        place.append(caption, gold);
        return place;
    }
}
