package com.crystalgui.application.nav;

import com.google.gson.JsonElement;
import com.crystalgraphics.serialization.format.CgJsonOps;
import com.crystalgraphics.serialization.CgStateMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import java.util.Objects;
import java.util.function.Function;
import javax.annotation.Nullable;

import com.crystalgraphics.job.reply.CgPendingReply;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.application.AppContext;
import com.crystalgui.style.sheet.NavigationState;
import com.crystalgui.style.sheet.ViewTransitionRule;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.ui.dom.ViewTransition;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.data.DataContext;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.core.nav.NavigationHistory;
import com.crystalgui.template.UiTemplates;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * An application's place, and its pages: a stack of routes moved through as a browser's session history, with dialogs
 * on a layer above. The application's view is its root navigator; {@link AppContext#nav()} answers it.
 *
 * <pre>{@code
 * app.nav().push(new Offer(3));          // a page on the stack
 * app.nav().back();                      // Escape and the back key do this; at the root, a screen closes
 * app.nav().forward();                   // to what Back left; the next push discards it
 * app.nav().replace(Route.named("offers"));   // no way back to what it replaced
 * app.nav().dialog(new Confirm("@sell.all")).then(yes -> { if (Boolean.TRUE.equals(yes)) sell(); });
 * Navigator recipes = app.nav().nested("recipes", Route.named("list"));   // a tab's own stack, placed in a page
 * }</pre>
 *
 * <h3>The rules, a browser's</h3>
 * <ul>
 *   <li>A push discards everything ahead; pushing the current route does nothing; {@link #replace} leaves no entry.</li>
 *   <li>A page left by Back is kept, out of the tree, until a push discards it or the history's bound drops it, so
 *       Forward returns to its scroll and its typed text, and focus to where it was.</li>
 *   <li>A dialog is never an entry: Back closes the top dialog before it moves a page.</li>
 *   <li>A page registered {@code .once()} leaves the history when it is left; an entry no page is declared for is
 *       skipped.</li>
 *   <li>The innermost navigator that can move takes Back and Forward; Escape goes back and never forward.</li>
 * </ul>
 *
 * <p>Built on the application's thread, and used there. Reference: the HTML Standard's session history (push,
 * replace, traverse), Chromium's back/forward cache (a page kept alive while it can be returned to), Android
 * Navigation's multiple back stacks (a nested navigator's own history).</p>
 */
public final class Navigator extends UIElement implements DataProvider {

    /** The innermost navigator over an element: what Back and Forward move. */
    public static final DataKey<Navigator> DATA_KEY = DataKey.create("navigator", Navigator.class);

    static final String CLASS = "navigator-view";
    static final String FRAME_CLASS = "navigator-frame";
    static final String PAGES_CLASS = "navigator-pages";
    static final String DIALOGS_CLASS = "navigator-dialogs";
    static final String DIALOG_CLASS = "navigator-dialog";

    private final AppContext app;
    private final Routes routes;
    @Nullable
    private final Navigator parent;
    private final NavigationHistory<Entry> history;
    /** The page of each entry still in the history. */
    private final Map<Entry, UIElement> pages = new IdentityHashMap<>();
    /** Saved state for an entry whose page is not built yet: applied as it is. */
    private final Map<Entry, CgStateMap<JsonElement>> pending = new IdentityHashMap<>();
    /** What had focus on each page when it was hidden. */
    private final Map<Entry, UIElement> focus = new IdentityHashMap<>();
    private final Map<String, Navigator> nested = new HashMap<>();
    private final Object start;
    private final UIElement pageLayer = new UIElement();
    private final UIElement dialogLayer = new UIElement();
    private final List<Dialog> dialogs = new ArrayList<>();
    @Nullable
    private Entry shown;

    /**
     * The root navigator of {@code app}, at {@code start}. The kind makes it for an application that declares routes.
     *
     * @param limit how many entries the history keeps; the oldest page past it is dropped
     */
    public Navigator(AppContext app, Routes routes, Object start, int limit) {
        this(app, routes, null, start, limit);
    }

    private Navigator(AppContext app, Routes routes, @Nullable Navigator parent, Object start, int limit) {
        this.app = app;
        this.routes = routes;
        this.parent = parent;
        this.start = start;
        this.history = new NavigationHistory<>(limit);
        NavCommands.register();
        addClass(CLASS);
        pageLayer.addClass(PAGES_CLASS);
        dialogLayer.addClass(DIALOGS_CLASS);
        dialogLayer.setDisplayed(false);
        append(pageLayer, dialogLayer);
        // MOUSE 4 AND 5, back and forward, as a browser takes them
        onMouseDown.attachListener((element, event) -> {
            int button = event.getButtonId();
            if (button == 3 && innermostBack()) event.stopPropagation();
            else if (button == 4 && innermostForward()) event.stopPropagation();
        }, false, true);
        if (parent == null) {
            whileConnected(() -> {
                UIDocument document = document();
                if (document != null) UiTemplates.installSheets(document, app.kind().sheets());
                // The page shown before it was in a document is where it is now, for @navigation
                if (document != null && shown != null) announce(shown, document);
                return () -> { };
            });
        }
        go(new Entry(start), false);
    }

    /**
     * Puts what {@code frame} answers round the pages, under the dialogs. Once, before it is shown; a kind's is
     * {@code ApplicationKind.Builder.frame}.
     *
     * @param frame handed the element the pages show in, which it must place somewhere inside its answer
     * @throws IllegalStateException when it did not, or there is a frame already
     */
    public void useFrame(Function<UIElement, ? extends UIElement> frame) {
        if (pageLayer.parentElement() != this) throw new IllegalStateException("'" + app.kind().id() + "' has a frame already");
        remove(pageLayer);
        UIElement around = frame.apply(pageLayer);
        if (around == null || around == pageLayer || !around.contains(pageLayer)) {
            throw new IllegalStateException("the frame of '" + app.kind().id() + "' does not place the pages it is handed");
        }
        around.addClass(FRAME_CLASS);
        insertAt(0, around);
    }

    /** The navigator over {@code element}, the innermost; null outside an application's view. */
    @Nullable
    public static Navigator of(@Nullable UIElement element) {
        return element == null ? null : DataContext.from(element).get(DATA_KEY);
    }

    @Override
    @Nullable
    public Object getData(DataKey<?> key) {
        if (key == DATA_KEY) return this;
        if (key == AppContext.DATA_KEY) return app;
        return null;
    }

    // ── Moving ──────────────────────────────────────────────────────────────────────────────────────────────────

    /** Shows {@code route}'s page on top, discarding everything ahead; nothing when it is the current route. */
    public void push(Object route) {
        Entry next = new Entry(named(route));
        if (shown != null && shown.equals(next)) return;
        if (!history.visit(next)) return;
        prune();
        show(next);
    }

    /** Shows {@code route}'s page in place of the current one, leaving no way back to what it replaced. */
    public void replace(Object route) {
        Entry next = new Entry(named(route));
        Entry was = history.current();
        history.replace(next);
        if (was != null && was != next) drop(was);
        show(next);
    }

    /**
     * Closes the top dialog, else shows the previous page: what Escape, Alt+Left and mouse 4 do.
     *
     * @return whether anything moved; false at the root with no dialog open
     */
    public boolean back() {
        if (!dialogs.isEmpty()) {
            dialogs.get(dialogs.size() - 1).answer(null);
            return true;
        }
        Entry leaving = history.current();
        Entry to = null;
        while (history.canGoBack()) {
            Entry candidate = history.back();
            if (routes.find(candidate.route) != null) {
                to = candidate;
                break;
            }
        }
        if (to == null) return false;
        leave(leaving);
        moving = "back";
        show(to);
        return true;
    }

    /**
     * Back to where it opened: every dialog dismissed, every page dropped, its start shown, built fresh. What an idle
     * screen and {@code AppContext.reset()} do.
     */
    public void reset() {
        while (!dialogs.isEmpty()) dialogs.get(dialogs.size() - 1).answer(null);
        for (Navigator inner : nested.values()) inner.reset();
        shown = null;
        for (Entry entry : new ArrayList<>(pages.keySet())) drop(entry);
        history.clear();
        moving = "reload";
        go(new Entry(start), false);
    }

    /** Shows the page Back left; false with nothing ahead. Escape never goes forward. */
    public boolean forward() {
        Entry leaving = history.current();
        Entry to = null;
        while (history.canGoForward()) {
            Entry candidate = history.forward();
            if (routes.find(candidate.route) != null) {
                to = candidate;
                break;
            }
        }
        if (to == null) return false;
        leave(leaving);
        moving = "forward";
        show(to);
        return true;
    }

    public boolean canGoBack() {
        return !dialogs.isEmpty() || history.canGoBack();
    }

    public boolean canGoForward() {
        return dialogs.isEmpty() && history.canGoForward();
    }

    /** The route on top. */
    public Object current() {
        Entry at = history.current();
        return at == null ? null : at.route;
    }

    /** The routes of the history, oldest first. */
    public List<Object> routes() {
        List<Object> out = new ArrayList<>();
        for (Entry entry : history.entries()) out.add(entry.route);
        return out;
    }

    /** The page on top. */
    @Nullable
    public UIElement page() {
        return shown == null ? null : pages.get(shown);
    }

    // ── The snapshot ────────────────────────────────────────────────────────────────────────────────────────────

    /**
     * Writes its stack: each route a codec can write, with its page's state (built or still pending), and which is
     * current. Dialogs are not kept. Its document's thread.
     */
    public void save(CgStateMap<JsonElement> out) {
        List<Entry> held = history.entries();
        Entry current = history.current();
        List<Object[]> kept = new ArrayList<>();
        int at = 0;
        for (Entry entry : held) {
            Routes.Registered declared = routes.find(entry.route);
            if (declared == null || declared.encode == null) continue;
            if (entry == current) at = kept.size();
            UIElement page = pages.get(entry);
            CgStateMap<JsonElement> state = page != null ? PageState.save(page) : pending.get(entry);
            kept.add(new Object[] {declared.key, declared.encode.apply(entry.route), state});
        }
        out.putList("stack", kept, (map, one) -> {
            map.putString("k", (String) one[0]).putString("v", (String) one[1]);
            @SuppressWarnings("unchecked")
            CgStateMap<JsonElement> state = (CgStateMap<JsonElement>) one[2];
            if (state != null && !state.isEmpty()) map.putRaw("state", state.encode());
        });
        out.putInt("at", at);
    }

    /**
     * Replaces its stack with what {@link #save} wrote: the current page built and given its state, the others as
     * they are visited. An entry no page declares any more is left out. Its document's thread.
     */
    public void restore(CgStateMap<JsonElement> in) {
        List<Object[]> saved = in.getList("stack", map -> new Object[] {
                map.getString("k", ""), map.getString("v", ""), map.getRaw("state")});
        List<Entry> entries = new ArrayList<>();
        List<JsonElement> states = new ArrayList<>();
        int at = in.getInt("at", 0), kept = -1;
        for (int i = 0; i < saved.size(); i++) {
            Object[] one = saved.get(i);
            Routes.Registered declared = routes.byKey((String) one[0]);
            if (declared == null || declared.decode == null) continue;
            Object route;
            try {
                route = declared.decode.apply((String) one[1]);
            } catch (RuntimeException unreadable) {
                continue;
            }
            if (route == null) continue;
            entries.add(new Entry(route));
            states.add((JsonElement) one[2]);
            if (i <= at) kept = entries.size() - 1;
        }
        if (entries.isEmpty()) return;
        while (!dialogs.isEmpty()) dialogs.get(dialogs.size() - 1).answer(null);
        if (shown != null) hide(shown);
        shown = null;
        for (Entry entry : new ArrayList<>(pages.keySet())) drop(entry);
        history.clear();
        for (int i = 0; i < entries.size(); i++) {
            history.visit(entries.get(i));
            if (states.get(i) != null) pending.put(entries.get(i), new CgStateMap<>(CgJsonOps.INSTANCE, states.get(i)));
        }
        for (int back = entries.size() - 1 - Math.max(0, kept); back > 0; back--) history.back();
        show(history.current());
    }

    // ── Dialogs ─────────────────────────────────────────────────────────────────────────────────────────────────

    /**
     * Shows {@code route}'s page as a dialog over the pages, modal to this navigator, and answers what it closes with:
     * {@link #answer} from inside it, or null when Back closes it. Never a history entry.
     *
     * <pre>{@code
     * app.nav().dialog(new Confirm("@sell.all")).then(yes -> { if (Boolean.TRUE.equals(yes)) sell(); });
     * // in the dialog's page:
     * yes.onPressed.connect(() -> Navigator.of(this).answer(true));
     * }</pre>
     */
    public CgReply<Object> dialog(Object route) {
        CgPendingReply<Object> reply = new CgPendingReply<>(null);
        UIElement page = build(named(route));
        UIElement holder = new UIElement();
        holder.addClass(DIALOG_CLASS);
        if (page != null) holder.append(page);
        Dialog dialog = new Dialog(holder, reply);
        dialogs.add(dialog);
        dialogLayer.append(holder);
        dialogLayer.setDisplayed(true);
        return reply;
    }

    /** Closes the top dialog, answering {@code value} to whoever opened it. Nothing with no dialog open. */
    public void answer(@Nullable Object value) {
        if (!dialogs.isEmpty()) dialogs.get(dialogs.size() - 1).answer(value);
    }

    /** Whether a dialog is open over the pages. */
    public boolean hasDialog() {
        return !dialogs.isEmpty();
    }

    // ── Nesting ─────────────────────────────────────────────────────────────────────────────────────────────────

    /**
     * A stack of its own for a part of a page (a tab, a pane), on the same routes, at {@code start} the first time it
     * is asked; place it in that page. Its Back moves before this one's.
     */
    public Navigator nested(String name, Object start) {
        return nested.computeIfAbsent(name, n -> new Navigator(app, routes, this, start, history.limit()));
    }

    /** The navigator this one is nested in, or null for the root. */
    @Nullable
    public Navigator parentNavigator() {
        return parent;
    }

    /** Back from the innermost navigator that can move, outward. */
    boolean innermostBack() {
        for (Navigator at = this; at != null; at = at.parent) if (at.back()) return true;
        return false;
    }

    boolean innermostForward() {
        for (Navigator at = this; at != null; at = at.parent) if (at.forward()) return true;
        return false;
    }

    /** Whether this or a navigator it is nested in can move back. */
    boolean anyCanGoBack() {
        for (Navigator at = this; at != null; at = at.parent) if (at.canGoBack()) return true;
        return false;
    }

    boolean anyCanGoForward() {
        for (Navigator at = this; at != null; at = at.parent) if (at.canGoForward()) return true;
        return false;
    }

    // ── Pages ───────────────────────────────────────────────────────────────────────────────────────────────────

    private void go(Entry entry, boolean replacing) {
        if (replacing) history.replace(entry);
        else history.visit(entry);
        show(entry);
    }

    /** How the move being made goes through the history: what {@code @navigation (history: ...)} asks. */
    @Nullable
    private String moving;
    /** The location last shown: the next navigation's {@code from}. */
    @Nullable
    private String lastLocation;
    /** Whether the page shown is a preview: what {@code @navigation (preview)} asks. */
    private boolean previewing;

    /**
     * Where a route is, as a path: a named page {@code offers} is {@code /offers}, a record {@code Offer(index=3)}
     * {@code /offer/3}, an enum constant {@code /type/CONSTANT}. What {@code @navigation} matches its patterns to.
     */
    public static String location(Object route) {
        if (route instanceof Route.Named named) return "/" + named.name();
        String text = String.valueOf(route);
        int open = text.indexOf('['), close = text.lastIndexOf(']');
        if (open > 0 && close == text.length() - 1) {
            StringBuilder path = new StringBuilder("/").append(kebab(text.substring(0, open)));
            String inside = text.substring(open + 1, close);
            if (!inside.isEmpty()) {
                for (String each : inside.split(", ")) {
                    int equals = each.indexOf('=');
                    path.append('/').append(equals < 0 ? each : each.substring(equals + 1));
                }
            }
            return path.toString();
        }
        if (route instanceof Enum<?> constant) return "/" + kebab(constant.getDeclaringClass().getSimpleName()) + "/" + constant.name();
        return "/" + kebab(text);
    }

    private static String kebab(String name) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (Character.isUpperCase(c)) {
                if (i > 0) out.append('-');
                out.append(Character.toLowerCase(c));
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    /**
     * Marks the page being shown as a preview, or not: a peek before the player commits to it, which
     * {@code @navigation (preview)} rules style.
     *
     * <pre>{@code
     * nav.preview(true);      // the page is a glance
     * nav.preview(false);     // the player went there
     * }</pre>
     */
    public void preview(boolean on) {
        if (previewing == on) return;
        previewing = on;
        UIDocument document = document();
        if (document != null && shown != null && lastLocation != null) {
            document.styles().navigation(new NavigationState(lastLocation, null, null, null, true, on));
        }
    }

    /** Tells the document's style where the navigator is now, which {@code @navigation} rules are answered against. */
    private void announce(Entry entry, @Nullable UIDocument document) {
        String at = location(entry.route);
        if (document != null) {
            // The first page has nowhere it came from; a later one is under way, and settles into at
            document.styles().navigation(lastLocation == null || lastLocation.equals(at)
                    ? new NavigationState(at, null, null, null, true, previewing)
                    : new NavigationState(lastLocation, lastLocation, at, moving, false, previewing));
        }
        lastLocation = at;
        moving = null;
    }

    /** Fires as a move between pages leaves the old one: inside its view transition, when it has one. */
    public final Signal.Value<PageTransition> onPageSwap = new Signal.Value<>();
    /** Fires as the new page is on the screen: inside its view transition, when it has one. */
    public final Signal.Value<PageTransition> onPageReveal = new Signal.Value<>();

    /**
     * Shows {@code entry}'s page. With {@code @view-transition { navigation: auto; }} the move is a view transition:
     * the old page is kept as a picture first, and the new one arrives a frame or two later.
     */
    private void show(Entry entry) {
        UIDocument document = document();
        ViewTransitionRule rule = document == null || shown == null || shown == entry ? null
                : document.styles().navigationViewTransition();
        String from = lastLocation, to = location(entry.route), type = moving == null ? "push" : moving;
        if (rule == null || !rule.auto()) {
            reveal(entry);
            if (shown == entry && from != null && !from.equals(to)) {
                PageTransition move = new PageTransition(from, to, type, null);
                onPageSwap.emit(move);
                onPageReveal.emit(move);
            }
            return;
        }
        ViewTransition[] running = new ViewTransition[1];
        running[0] = document.startViewTransition(() -> {
            reveal(entry);
            onPageReveal.emit(new PageTransition(from, to, type, running[0]));
        }, rule.types().toArray(new String[0]));
        onPageSwap.emit(new PageTransition(from, to, type, running[0]));
    }

    /** Hides what is shown and puts {@code entry}'s page on top, building it the first time. */
    private void reveal(Entry entry) {
        if (shown != null && shown != entry) hide(shown);
        UIElement page = pages.get(entry);
        boolean kept = page != null && page.parentElement() != pageLayer;
        if (page == null) {
            page = build(entry.route);
            if (page == null) page = new UIElement();
            pages.put(entry, page);
            CgStateMap<JsonElement> saved = pending.remove(entry);
            if (saved != null) PageState.restore(page, saved);
        }
        shown = entry;
        if (page.parentElement() != pageLayer) pageLayer.append(page);
        // Kept out of the tree, it has no style to transition from: it arrives as a page just built does
        if (kept && document() != null) document().styles().arriving(page);
        if (page instanceof Page hooks) hooks.shown();
        UIElement was = focus.remove(entry);
        UIDocument document = document();
        if (was != null && document != null && was.isConnected()) document.focus().requestFocus(was);
        announce(entry, document);
    }

    /** Takes {@code entry}'s page out of the tree, kept, remembering its focus. */
    private void hide(Entry entry) {
        UIElement page = pages.get(entry);
        if (page == null) return;
        UIDocument document = document();
        UIElement focused = document == null ? null : document.focus().focused();
        if (focused != null && page.contains(focused)) focus.put(entry, focused);
        if (page.parentElement() == pageLayer) pageLayer.remove(page);
        if (page instanceof Page hooks) hooks.hidden();
    }

    /** {@code leaving} is no longer on top; a once page leaves the history with it. */
    private void leave(@Nullable Entry leaving) {
        if (leaving == null) return;
        Routes.Registered declared = routes.find(leaving.route);
        if (declared != null && declared.once) {
            history.removeIf(entry -> entry == leaving);
            drop(leaving);
        }
    }

    /** Drops the page of every entry the history no longer holds: those a push discarded, or the bound did. */
    private void prune() {
        List<Entry> held = history.entries();
        for (Entry entry : new ArrayList<>(pages.keySet())) {
            boolean kept = false;
            for (Entry in : held) {
                if (in == entry) {
                    kept = true;
                    break;
                }
            }
            if (!kept) drop(entry);
        }
    }

    private void drop(Entry entry) {
        UIElement page = pages.remove(entry);
        focus.remove(entry);
        pending.remove(entry);
        // ONE ELEMENT MAY BE SEVERAL ROUTES' PAGE (a tabbed panel): it leaves only with the last of them
        if (page != null && !pages.containsValue(page) && page.parentElement() == pageLayer) pageLayer.remove(page);
    }

    @Nullable
    private UIElement build(Object route) {
        Routes.Registered declared = routes.find(route);
        if (declared == null) {
            CrystalGuiCore.LOGGER.warn("[cgui] no page is declared for the route {} of '{}'", route, app.kind().id());
            return null;
        }
        return declared.factory.build(app, route);
    }

    /** A name the routes declare a page under, as that page's route ({@code "history"}, as a command sends it); else as is. */
    private Object named(Object route) {
        return route instanceof String name && routes.byKey("@" + name) != null ? Route.named(name) : route;
    }

    /** One place in the history: equal routes are one place, but each visit is its own entry. */
    private static final class Entry {
        final Object route;

        Entry(Object route) {
            this.route = route;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Entry entry && Objects.equals(route, entry.route);
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(route);
        }
    }

    /** An open dialog and whom it answers. */
    private final class Dialog {
        final UIElement holder;
        final CgPendingReply<Object> reply;

        Dialog(UIElement holder, CgPendingReply<Object> reply) {
            this.holder = holder;
            this.reply = reply;
        }

        void answer(@Nullable Object value) {
            dialogs.remove(this);
            dialogLayer.remove(holder);
            if (dialogs.isEmpty()) dialogLayer.setDisplayed(false);
            reply.resolve(value);
        }
    }
}
