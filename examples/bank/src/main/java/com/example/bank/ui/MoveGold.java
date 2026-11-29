package com.example.bank.ui;

import com.crystalgraphics.net.object.CgNetCall;
import com.crystalgraphics.net.object.CgNetObject;
import com.crystalgui.application.state.Replica;
import com.crystalgui.core.property.Property;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;
import com.example.bank.Bank;

/** The Bank tab: how much gold is where, and an amount to move. */
final class MoveGold extends UIElement {

    private final Replica<CgNetObject> account;
    private final TextField amount = new TextField();
    private final UIText message = new UIText("");
    private final Button withdraw = new Button(Text.of("bank.withdraw"));
    private final Button deposit = new Button(Text.of("bank.deposit"));

    /** Whether the server has been asked and has not answered yet. */
    private boolean waiting;
    /** What the server answered, until the amount changes; null before that. */
    private String answer;
    private boolean refused;

    MoveGold(Replica<CgNetObject> account) {
        this.account = account;
        addClass("move-gold");
        Property<Integer> banked = account.value(Bank.BANKED);

        // These follow the account: when the server changes it, they change too
        Places places = new Places();
        places.wallet.number.bind(UIText.TEXT, account.value(Bank.WALLET).map(String::valueOf));
        places.bank.number.bind(UIText.TEXT, banked.map(String::valueOf));

        UIText howMuch = new UIText(Text.of("bank.how_much"));
        howMuch.addClass("caption");
        amount.setId("amount");
        amount.addClass("amount");
        amount.setMode(TextField.Mode.INTEGER);
        amount.setText("10");
        message.setId("message");
        message.addClass("message");
        UIElement asking = new UIElement();
        asking.addClass("asking");
        asking.append(howMuch, amount, message);

        // Each button is under the place its gold goes to
        withdraw.setId("withdraw");
        withdraw.addClass("action");
        withdraw.setPreIcon(new UIElement());       // its arrow is in bank.css
        deposit.setId("deposit");
        deposit.addClass("action");
        deposit.setPostIcon(new UIElement());
        UIElement buttons = new UIElement();
        buttons.addClass("buttons");
        buttons.append(withdraw, deposit);

        append(new GoldPile(banked), places, asking, buttons);

        withdraw.onPressed.connect(() -> ask(Bank.WITHDRAW, "bank.withdrew"));
        deposit.onPressed.connect(() -> ask(Bank.DEPOSIT, "bank.deposited"));
        amount.onTextChanged.connect(typed -> {
            if (!waiting) answer = null;
            refresh();
        });
        refresh();
    }

    /** Asks the server to move the gold. It sends only the amount, and the server decides. */
    private void ask(CgNetCall<Integer, Integer> call, String done) {
        waiting = true;
        refresh();
        account.call(call, Integer.parseInt(amount.getText())).reply()
                .then(moved -> answered(Text.of(done, moved), false))
                .onError(error -> answered(reason(error.code()), true));
    }

    private void answered(String text, boolean no) {
        waiting = false;
        answer = text;
        refused = no;
        refresh();
    }

    /** The server's reason is the key of its text. A lost connection's reason is not one of ours. */
    private static String reason(String code) {
        return Text.of(code.startsWith("bank.") ? code : "bank.try_again");
    }

    /** What is wrong with the amount, as its text's key; null when the server can be asked. */
    private static String problem(String typed) {
        if (typed.isEmpty()) return "bank.type_amount";
        if (typed.contains("-")) return "bank.whole_number";
        if (typed.length() > 9) return "bank.too_big";      // any nine digits fit in an int
        return null;
    }

    private void refresh() {
        String problem = problem(amount.getText());
        withdraw.setEnabled(!waiting && problem == null);
        deposit.setEnabled(!waiting && problem == null);

        message.removeClass("yes");
        message.removeClass("no");
        if (waiting) {
            message.setText(Text.of("bank.asking"));
        } else if (answer != null) {
            message.setText(answer);
            message.addClass(refused ? "no" : "yes");
        } else {
            message.setText(Text.of(problem != null ? problem : "bank.hint"));
        }
    }
}
