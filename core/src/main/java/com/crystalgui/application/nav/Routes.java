package com.crystalgui.application.nav;

import java.util.function.Predicate;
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

    /** A page for every route of {@code type}. An enum's routes are kept in a snapshot by their constant's name. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <R> Routes page(Class<R> type, Factory<? super R> factory) {
        Registered page = new Registered(type.getName(), route -> type.isInstance(route),
                (app, route) -> factory.build(app, type.cast(route)));
        if (type.isEnum()) {
            page.encode = route -> ((Enum<?>) route).name();
            page.decode = text -> Enum.valueOf((Class) type, text);
        }
        pages.add(page);
        return this;
    }

    /** A page for {@code Route.named(name)}. */
    public Routes page(String name, Function<AppContext, ? extends UIElement> factory) {
        Route.Named named = Route.named(name);
        Registered page = new Registered("@" + name, named::equals, (app, route) -> factory.apply(app));
        page.encode = route -> "";
        page.decode = text -> named;
        pages.add(page);
        return this;
    }

    /**
     * How the routes of the page declared last are written in the instance's snapshot, so an eviction or a restart
     * brings them back; a route of a type with none is left out of it.
     *
     * <pre>{@code
     * .page(Offer.class, (app, offer) -> new OfferView(app, offer)).codec(o -> "" + o.index(), s -> new Offer(Integer.parseInt(s)))
     * }</pre>
     */
    @SuppressWarnings("unchecked")
    public <R> Routes codec(Function<R, String> encode, Function<String, R> decode) {
        if (pages.isEmpty()) throw new IllegalStateException("codec(...) follows a page");
        Registered page = pages.get(pages.size() - 1);
        page.encode = route -> encode.apply((R) route);
        page.decode = decode::apply;
        return this;
    }

    /** The page declared under {@code key}, or null. */
    @Nullable
    Registered byKey(String key) {
        for (Registered page : pages) if (page.key.equals(key)) return page;
        return null;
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
        final String key;
        final Predicate<Object> matches;
        final Factory<Object> factory;
        boolean once;
        @Nullable
        Function<Object, String> encode;
        @Nullable
        Function<String, Object> decode;

        Registered(String key, Predicate<Object> matches, Factory<Object> factory) {
            this.key = key;
            this.matches = matches;
            this.factory = factory;
        }
    }
}
