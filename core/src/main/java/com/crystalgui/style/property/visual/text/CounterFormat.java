package com.crystalgui.style.property.visual.text;

/** How a counter's number is written: a predefined {@link CounterStyle}, or a {@code @counter-style} the sheets name. */
public interface CounterFormat {

    /** {@code value} as text. */
    String format(int value);

    /** The name a sheet writes it by. */
    String css();
}
