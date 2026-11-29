package com.example.bank.ui;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.text.UIText;

/** Minecraft's gold ingot and a number beside it. */
final class GoldAmount extends UIElement {

    final UIText number = new UIText("");

    GoldAmount() {
        addClass("gold-amount");
        ItemView ingot = new ItemView(CgItemStack.of("minecraft:gold_ingot", 1));
        ingot.addClass("ingot");
        ingot.setHitTest(false);        // only a picture: it has no tooltip
        number.addClass("number");
        append(ingot, number);
    }

    GoldAmount(int amount) {
        this();
        number.setText(String.valueOf(amount));
    }
}
