package com.crystalgui.application.nav;

/**
 * Where an application can be: any value whose equality says when two are one place. A record is the usual route; a
 * page with nothing to say but which page it is takes a name.
 *
 * <pre>{@code
 * app.nav().push(Route.named("history"));
 * app.nav().push(new Offer(3));             // record Offer(int index) { }
 * }</pre>
 */
public final class Route {

    private Route() {
    }

    /** The route of a page known by name, as a document names one. */
    public static Named named(String name) {
        return new Named(name);
    }

    /** A route that is a name. */
    public record Named(String name) {
        @Override
        public String toString() {
            return name;
        }
    }
}
