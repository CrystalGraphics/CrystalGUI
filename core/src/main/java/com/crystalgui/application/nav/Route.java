package com.crystalgui.application.nav;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Where an application can be: any value whose equality says when two are one place. A record is the usual route; a
 * page with nothing to say but which page it is takes a name.
 *
 * <pre>{@code
 * app.nav().push(Route.named("history"));
 * app.nav().push(Route.named("history", Map.of("filter", "deposits")));   // a document page's values
 * app.nav().push(new Offer(3));             // record Offer(int index) { }
 * }</pre>
 */
public final class Route {

    private Route() {
    }

    /** The route of a page known by name, as a document names one. */
    public static Named named(String name) {
        return new Named(name, Map.of());
    }

    /**
     * The page {@code name} with {@code values}, which its document reads by name: plain values (numbers, strings,
     * booleans, lists and maps of them), kept in the instance's snapshot.
     */
    public static Named named(String name, Map<String, Object> values) {
        return new Named(name, Collections.unmodifiableMap(new LinkedHashMap<>(values)));
    }

    /** A route that is a name, and the values its page is opened with. */
    public record Named(String name, Map<String, Object> values) {
        @Override
        public String toString() {
            return values.isEmpty() ? name : name + values;
        }
    }
}
