package com.example.bank.ui;

import com.crystalgui.application.AppContext;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;
import com.example.bank.Transaction;

/** One transaction: how much gold it moved, and how much was in each place afterwards. */
public final class TransactionPage extends UIElement {

    public TransactionPage(AppContext app, Transaction transaction) {
        addClass("page");
        addClass("transaction");

        Button back = new Button(Text.of("bank.back"));
        back.setId("back");
        back.addClass("back");
        back.setPreIcon(new UIElement());           // its arrow is in bank.css
        back.onPressed.connect(() -> app.nav().back());

        UIText what = new UIText(Text.of(transaction.isDeposit() ? "bank.deposited_in_bank" : "bank.withdrawn_to_wallet"));
        what.addClass("caption");
        UIElement moved = new UIElement();
        moved.addClass("moved");
        moved.append(what, new GoldAmount(transaction.amount));

        UIText afterwards = new UIText(Text.of("bank.afterwards"));
        afterwards.addClass("caption");
        Places places = new Places();
        places.wallet.number.setText(String.valueOf(transaction.wallet));
        places.bank.number.setText(String.valueOf(transaction.banked));

        append(back, moved, afterwards, places);
    }
}
