package com.crystalgui.application.page.script.api;

import java.util.List;
import java.util.Map;

/**
 * What a server's page script reaches: its own application's page, and nothing else. The same surface in JavaScript
 * ({@code page.*}) and in Java ({@code start(Page page)}).
 *
 * <pre>{@code
 * // interest.js
 * page.on('rate', 'change', function () {
 *     var gold = page.state('gold'), rate = Number(page.slot('rate', 'value')) / 100;
 *     page.set('interest', 'text', page.t('cguibank.interest', Math.round(gold * rate)));
 * });
 * }</pre>
 * <pre>{@code
 * // Interest.java
 * public class Interest implements PageScript {
 *     public void start(Page page) {
 *         page.on("rate", "change", v -> page.set("interest", "text", "" + Math.round(page.number("gold") * 0.05)));
 *     }
 * }
 * }</pre>
 *
 * <ul>
 *   <li>Values are {@code null}, {@link Boolean}, {@link Double} (every number), {@link String}, {@link List} and
 *       {@link Map} of those.</li>
 *   <li>Ids are the page's own widgets'; a slot is one its widget's contract declares, or {@code disabled},
 *       {@code visible}, {@code label}.</li>
 *   <li>Every handler runs on the application's thread under the script's budget; one over it stops the script
 *       for the session and the player is told.</li>
 * </ul>
 */
public interface Page {

    /** A widget's slot ({@code page.slot("amount", "value")}); null for an id or slot the page lacks. */
    Object slot(String id, String slot);

    /** Writes a widget's slot, as a document's {@code bind} would. */
    void set(String id, String slot, Object value);

    /** A state's key ({@code page.state("gold")}): its value as the client has it now. */
    Object state(String key);

    /** {@link #state} as a number, 0 for none. */
    double number(String key);

    /** A value the page holds ({@code set('name', v)} in a document); null for none. */
    Object local(String name);

    /** Sets a value the page holds; bindings that read it run again. */
    void local(String name, Object value);

    /** Runs {@code handler} on a widget's event (its contract's: {@code activate}, {@code change}...). */
    void on(String id, String event, Callback handler);

    /** Runs {@code handler} each time a state's key or a page value changes, with its new value. */
    void watch(String name, Callback handler);

    /** Sends a command of the application's state ({@code page.send("deposit", 10)}). */
    void send(String command, Object value);

    /** Asks a call of the application's state; {@code answered} gets the answer. */
    void call(String name, Object value, Callback answered);

    /** Shows the page {@code name} with {@code values}. */
    void push(String name, Map<String, Object> values);

    /** Back through the application's history. */
    void back();

    /** Forward through it. */
    void forward();

    /** Runs {@code handler} once, {@code ticks} game ticks from now. */
    void after(int ticks, Callback handler);

    /** Runs {@code handler} every {@code ticks} game ticks, until the page closes. */
    void every(int ticks, Callback handler);

    /** Redraws a {@code canvas} widget with {@code painter}; kept and replayed until the next call. */
    void draw(String id, Painter painter);

    /** Names {@code worklet} for CSS's {@code paint(name)}: any sheet may then write {@code background: paint(name)}. */
    void registerPaint(String name, PaintWorklet worklet);

    /** The player's text for {@code key}, its {@code %s} filled with {@code args}. */
    String t(String key, List<Object> args);

    /** Plays an engine sound by id. */
    void sound(String id);

    /** A line in the console the player can open. */
    void log(Object line);
}
