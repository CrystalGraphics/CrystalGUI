package com.crystalgui.application.nav;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import javax.annotation.Nullable;

import com.crystalgui.application.AppContext;
import com.crystalgui.ui.dom.UIElement;

/**
 * An application's pages: each route, a value, and the element its page is built from. Declared on the kind.
 *
 * <pre>{@code
 * record Offer(int index) { }
 *
 * ApplicationKind.define("mymod:trader")
 *         .routes(r -> r
 *                 .page("offers", app -> new OffersView(app))                  // a named page
 *                 .page(Offer.class, (app, offer) -> new OfferView(app, offer.index()))
 *                 .page(Receipt.class, (app, r) -> new ReceiptView(r)).once()) // left, it leaves the history
 *         .start(Route.named("offers"))
 *         .build();
 * }</pre>
 *
 * <ul>
 *   <li>A route is a value: two equal routes are one place. A record is the usual shape; a page from a document is a
 *       name ({@link Route#named}).</li>
 *   <li>A page is an ordinary element; one that implements {@link Page} hears when it is shown and hidden.</li>
 * </ul>
 */
public final class Routes {

    /** Builds the page of a route of type {@code R}. */
    @FunctionalInterface
    public interface Factory<R> {
        UIElement build(AppContext app, R route);
    }

    private final List<Registered> pages = new ArrayList<>();

    /** A page for every route of {@code type}. */
    public <R> Routes page(Class<R> type, Factory<? super R> factory) {
        pages.add(new Registered(route -> type.isInstance(route),
                (app, route) -> factory.build(app, type.cast(route))));
        return this;
    }

    /** A page for {@code Route.named(name)}. */
    public Routes page(String name, Function<AppContext, ? extends UIElement> factory) {
        Route.Named named = Route.named(name);
        pages.add(new Registered(named::equals, (app, route) -> factory.apply(app)));
        return this;
    }

    /**
     * The page declared last is the result of an action: once left, by Back or Forward, it leaves the history, so moving
     * through it never shows it again.
     */
    public Routes once() {
        if (pages.isEmpty()) throw new IllegalStateException("once() follows a page");
        pages.get(pages.size() - 1).once = true;
        return this;
    }

    /** The page {@code route} is built from, or null when none is declared for it. */
    @Nullable
    Registered find(Object route) {
        for (Registered page : pages) if (page.matches.test(route)) return page;
        return null;
    }

    /** One declared page. */
    static final class Registered {
        final java.util.function.Predicate<Object> matches;
        final Factory<Object> factory;
        boolean once;

        Registered(java.util.function.Predicate<Object> matches, Factory<Object> factory) {
            this.matches = matches;
            this.factory = factory;
        }
    }
}
