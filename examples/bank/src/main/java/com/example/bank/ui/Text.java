package com.example.bank.ui;

import com.crystalgraphics.platform.service.CgI18n;

/** The bank's words, in the player's language: {@code assets/bank/lang}. */
final class Text {

    private Text() {
    }

    /** {@code key}'s text, each {@code %s} in it replaced by one of {@code values}. */
    static String of(String key, Object... values) {
        String text = CgI18n.translate(key, key);
        return values.length == 0 ? text : String.format(text, values);
    }
}
