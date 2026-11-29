package com.example.bank.ui;

import com.crystalgraphics.net.object.CgNetObject;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.state.Replica;
import com.crystalgui.core.property.Property;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.text.UIText;
import com.example.bank.Bank;
import com.example.bank.Transaction;

import java.util.List;

/** The History tab: every transaction, newest first. Each opens a page of its own. */
final class History extends UIElement {

    private final AppContext app;
    private final ScrollerView rows = new ScrollerView();
    private final UIText nothing = new UIText(Text.of("bank.nothing"));
    private List<Transaction> shown;

    History(AppContext app, Replica<CgNetObject> account) {
        this.app = app;
        addClass("history");
        rows.setId("rows");
        rows.addClass("rows");
        nothing.setId("nothing");
        nothing.addClass("nothing");
        append(rows, nothing);

        Property<List<Transaction>> history = account.value(Bank.HISTORY);
        // Followed while this tab is in the window. It leaves when another page opens and is back after Back
        whileConnected(() -> {
            show(history.get());
            return history.changed.connect((before, now) -> show(now));
        });
    }

    private void show(List<Transaction> history) {
        if (history == shown) return;       // the same rows, so Back finds the one it came from
        shown = history;
        rows.removeAll();
        for (Transaction transaction : history) rows.append(row(transaction));
        rows.setDisplayed(!history.isEmpty());
        nothing.setDisplayed(history.isEmpty());
    }

    private Button row(Transaction transaction) {
        UIElement arrow = new UIElement();
        arrow.addClass("arrow");
        UIText what = new UIText(Text.of(transaction.isDeposit() ? "bank.deposit_row" : "bank.withdrawal_row"));
        UIText where = new UIText(Text.of(transaction.isDeposit() ? "bank.to_bank" : "bank.to_wallet"));
        where.addClass("where");
        UIElement words = new UIElement();
        words.addClass("words");
        words.append(what, where);

        UIElement inside = new UIElement();
        inside.addClass("inside");
        inside.setHitTest(false);           // a click anywhere on it is a click on the row
        inside.append(arrow, words, new GoldAmount(transaction.amount));

        Button row = new Button();
        row.addClass("entry");
        row.addClass(transaction.isDeposit() ? "to-bank" : "to-wallet");
        row.append(inside);
        row.onPressed.connect(() -> app.nav().push(transaction));
        return row;
    }
}
