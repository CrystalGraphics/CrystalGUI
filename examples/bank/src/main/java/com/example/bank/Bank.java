package com.example.bank;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.net.object.CgNetCall;
import com.crystalgraphics.net.object.CgNetField;
import com.crystalgraphics.net.object.CgNetObject;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgui.application.ApplicationKind;
import com.example.bank.ui.BankPage;
import com.example.bank.ui.TransactionPage;

import java.util.ArrayList;
import java.util.List;

/**
 * A bank: each player's gold, in their wallet and in the bank. The server keeps both amounts and decides every deposit
 * and withdrawal; the app only asks.
 *
 * <pre>{@code
 * Bank.APP.open().show();                          // a client asks to open it: a key, a menu or the launcher
 * Bank.open(player);                               // the server opens it for a player
 * int banked = Bank.ACCOUNT.of(player).getInt(Bank.BANKED);
 * }</pre>
 *
 * <p>The gold is only a number. No ingots leave anyone's inventory.</p>
 */
public final class Bank {

    /** How many transactions the history keeps. */
    static final int HISTORY_LIMIT = 50;

    // What the server keeps for each player
    public static final CgNetField<Integer> WALLET = CgNetField.ofInt("wallet").fallback(100);
    public static final CgNetField<Integer> BANKED = CgNetField.ofInt("banked");
    public static final CgNetField<List<Transaction>> HISTORY =
            CgNetField.of("history", CgCodecs.listOf(Transaction.CODEC)).fallback(new ArrayList<>());

    // What the app may ask for. It sends how much gold; the answer is how much gold was moved.
    public static final CgNetCall<Integer, Integer> DEPOSIT = CgNetCall.of("deposit", CgCodecs.INT, CgCodecs.INT);
    public static final CgNetCall<Integer, Integer> WITHDRAW = CgNetCall.of("withdraw", CgCodecs.INT, CgCodecs.INT);

    /** One account for each player, saved with the world and kept when they die. Sent to them while they have it open. */
    public static final CgNetType<CgNetObject> ACCOUNT = CgNetType.define("bank:account")
            .fields(WALLET, BANKED, HISTORY)
            .calls(DEPOSIT, WITHDRAW)
            .perHolder().watched().persisted().copyOnDeath()
            .build();

    public static final ApplicationKind APP = ApplicationKind.define("bank:bank")
            .title("@bank.title")
            .icon(CgItemStack.of("minecraft:gold_block", 1))
            .window(w -> w.size(440, 620).minSize(400, 620).glass())
            .sheet("bank:bank")
            .state(ACCOUNT)
            .routes(r -> r.page("main", BankPage::new).page(Transaction.class, TransactionPage::new))
            .start("main")
            .server(Bank::serve)
            .build();

    private Bank() {
    }

    /** Opens the bank for {@code player} (a player or their id). Server. */
    public static void open(Object player) {
        APP.open(player).on(ACCOUNT.of(player)).show();
    }

    /** The server's half. A changed client could send anything, so everything is checked here. */
    private static void serve(ApplicationKind app) {
        app.onAsk(ask -> ask.open().on(ACCOUNT.of(ask.player().id())).show());

        ACCOUNT.onCall(DEPOSIT, (account, player, amount, reply) -> {
            if (amount == null || amount <= 0) reply.fail("bank.choose_more");
            else if (amount > account.getInt(WALLET)) reply.fail("bank.wallet_too_low");
            else reply.ok(move(account, "deposit", amount, amount));
        });
        ACCOUNT.onCall(WITHDRAW, (account, player, amount, reply) -> {
            if (amount == null || amount <= 0) reply.fail("bank.choose_more");
            else if (amount > account.getInt(BANKED)) reply.fail("bank.bank_too_low");
            else reply.ok(move(account, "withdraw", amount, -amount));
        });
    }

    /** Puts {@code intoBank} gold in the bank (or takes it out, below zero) and remembers it. Answers {@code amount}. */
    private static int move(CgNetObject account, String kind, int amount, int intoBank) {
        int wallet = account.getInt(WALLET) - intoBank;
        int banked = account.getInt(BANKED) + intoBank;
        account.setInt(WALLET, wallet);
        account.setInt(BANKED, banked);

        List<Transaction> history = new ArrayList<>(account.get(HISTORY));
        history.add(0, new Transaction(kind, amount, wallet, banked));      // newest first
        if (history.size() > HISTORY_LIMIT) history.remove(history.size() - 1);
        account.set(HISTORY, history);          // a new list, so the account sees that it changed
        return amount;
    }
}
