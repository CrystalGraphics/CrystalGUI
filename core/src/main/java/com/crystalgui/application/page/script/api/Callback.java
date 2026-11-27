package com.crystalgui.application.page.script.api;

/**
 * A script's handler: an event's payload, a changed value, an answer.
 *
 * <pre>{@code
 * page.on("deposit", "activate", v -> page.log("pressed"));
 * }</pre>
 */
@FunctionalInterface
public interface Callback {

    void run(Object value);
}
