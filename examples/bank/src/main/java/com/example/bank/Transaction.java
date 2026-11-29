package com.example.bank;

import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.serialization.CgObjectCodec;

/** One deposit or withdrawal, and how much gold was in each place afterwards. */
public final class Transaction {

    /** Sends and saves every field below, by its name. */
    public static final CgObjectCodec<Transaction> CODEC = CgCodecs.fieldsOf(Transaction.class).build();

    /** {@code deposit} or {@code withdraw}. */
    public String kind = "deposit";
    public int amount;
    public int wallet;
    public int banked;

    /** For the codec, which makes an empty one and fills it in. */
    public Transaction() {
    }

    public Transaction(String kind, int amount, int wallet, int banked) {
        this.kind = kind;
        this.amount = amount;
        this.wallet = wallet;
        this.banked = banked;
    }

    public boolean isDeposit() {
        return kind.equals("deposit");
    }
}
