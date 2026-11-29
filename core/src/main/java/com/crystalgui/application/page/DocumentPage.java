package com.crystalgui.application.page;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import javax.annotation.Nullable;

import com.crystalgraphics.job.reply.CgReplyError;
import com.crystalgraphics.net.object.CgNetCall;
import com.crystalgraphics.net.object.CgNetCommand;
import com.crystalgraphics.net.object.CgNetField;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.platform.service.CgI18n;
import com.crystalgraphics.serialization.CgCodec;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.nav.Route;
import com.crystalgui.application.page.expr.Expr;
import com.crystalgui.application.page.expr.ExprEnv;
import com.crystalgui.application.page.expr.ExprException;
import com.crystalgui.application.state.Replica;
import com.crystalgui.application.state.StateKey;
import com.crystalgui.core.property.Property;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.template.mirror.DocumentExtras;
import com.crystalgui.template.UiTemplate;
import com.crystalgui.template.UiTemplates;
import com.crystalgui.ui.contract.Event;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.crystalgui.application.nav.Navigator;
import com.crystalgraphics.serialization.format.CgJsonOps;
import java.util.Collections;
import java.util.HashSet;
import java.util.IllegalFormatException;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.Arrays;

/**
 * A page laid out by a {@code .cgui} document, live: its {@code bind}, {@code on}, {@code each} and {@code when} over the
 * application's states, its route's values, values the page sets and its own widgets. Once built it is an ordinary
 * element; nothing in the engine asks whether a page came from a document.
 *
 * <pre>{@code
 * { "kind": "text", "id": "balance", "bind": { "text": "t('bank.balance', num(gold))" } }
 * { "kind": "button", "state": { "text": "@bank.deposit" },
 *   "bind": { "disabled": "amount.value > carried" },
 *   "on":   { "activate": "call('deposit', int(amount.value))" } }
 * { "kind": "element", "each": "line in history", "key": "line", "children": [ { "kind": "text", "bind": { "text": "line" } } ] }
 * }</pre>
 * <pre>{@code
 * .routes(r -> r.page("main", "mybank:ui/bank"))        // the usual way: a route builds it
 * UIElement page = DocumentPage.build(app, "mybank:ui/bank", Map.of());
 * }</pre>
 *
 * <ul>
 *   <li>{@code bind}: a slot of the widget's contract, or {@code disabled} or {@code visible}, from an expression
 *       ({@link Expr}). A bare state key or page value is bound both ways, a change sent as an edit. A binding re-runs
 *       only when a value it read changed.</li>
 *   <li>{@code on}: an event of the widget's contract, running actions in order: {@code send}, {@code call},
 *       {@code notify}, {@code set}, {@code push}, {@code replace}, {@code dialog}, {@code answer}, {@code back},
 *       {@code forward}, {@code close}, {@code focus}. A {@code call} holds its control disabled until it is answered;
 *       its own {@code disabled} then decides.</li>
 *   <li>{@code call('deposit', 10, 'moved', 'refused')}: the answer goes to the page's {@code moved}, a refusal's code
 *       to its {@code refused}, which is null from when it is asked. Either name may be left out, or null.</li>
 *   <li>An object in a state or an answer is read by its codec's keys, as the wire has them: a {@code Transaction} in
 *       {@code history} by {@code entry.amount}.</li>
 *   <li>A value the page sets is null until then: {@code refused == null ? '' : t(refused)}.</li>
 *   <li>{@code each}: {@code item in list}, the node's children repeated once a value, keyed by {@code key} (Flutter's
 *       Remote Flutter Widgets' {@code ...for}, BSD-3). {@code when}: the node shows while true.</li>
 *   <li>A text slot written {@code @key} is the player's text for the key.</li>
 *   <li>Names, nearest first: a row's value, a value the page set, a widget's id, a state's key, the route's value.</li>
 *   <li>An action, command or key the type lacks is refused, logged once and counted ({@link #refused()}); the
 *       validator ({@link PageValidator}) refuses most of them before the page is ever built.</li>
 * </ul>
 */
public final class DocumentPage {

    /**
     * Pseudo-slots every element has. {@code label} is what a narrator will call the element: held, read by nothing
     * yet, and reserved so no widget's own slot takes the name.
     */
    public static final String DISABLED = "disabled", VISIBLE = "visible", LABEL = "label";

    private static final Map<UIElement, String> LABELS = Collections.synchronizedMap(new WeakHashMap<>());

    /** The label a document gave {@code node}, or null. */
    @Nullable
    public static String label(UIElement node) {
        return LABELS.get(node);
    }
    /** The actions an {@code on} handler may run. */
    public static final List<String> ACTIONS = List.of("send", "call", "notify", "set", "push", "replace", "dialog",
            "answer", "back", "forward", "close", "focus");

    private static final AtomicLong REFUSED = new AtomicLong(), FAILED = new AtomicLong();

    private final AppContext app;
    private final UiTemplate.Live live;
    private final String origin;
    /** The namespace of its document, whose language table answers a key the host does not know. */
    @Nullable
    private final String namespace;
    private final Map<String, Object> routeValues;
    private final Map<String, Property<Object>> locals = new HashMap<>();
    /** What changes each widget's slots: its contract's events, its backing properties, this page's own sets. */
    private final Map<UIElement, Signal.Action> widgetChanges = new IdentityHashMap<>();
    private final List<Binding> bindings = new ArrayList<>();
    private final List<Replica<?>> replicas = new ArrayList<>();
    /** What each control's own {@code disabled} last said, and how many unanswered calls hold it. */
    private final Map<UIElement, Boolean> disabled = new WeakHashMap<>();
    private final Map<UIElement, Integer> held = new IdentityHashMap<>();
    /** The page's own scope: names as its root's bindings read them. */
    private Scope rootScope;

    private DocumentPage(AppContext app, String origin, UiTemplate.Live live, Map<String, Object> routeValues) {
        this.app = app;
        this.origin = origin;
        this.namespace = origin.indexOf(':') > 0 ? origin.substring(0, origin.indexOf(':')) : null;
        this.live = live;
        this.routeValues = routeValues;
        for (StateKey<?> key : app.kind().states()) replicas.add(app.state(key));
    }

    /**
     * The page {@code documentAsset} for {@code app}, opened with {@code routeValues}. Its bindings run while it is in a
     * document and stop when it leaves. On the application's document.
     */
    public static UIElement build(AppContext app, String documentAsset, Map<String, Object> routeValues) {
        UiTemplate template = UiTemplates.load(documentAsset);
        DocumentPage page = new DocumentPage(app, documentAsset, template.inflateLive(Map.of()), routeValues);
        UIElement root = page.live.root();
        Scope scope = page.new Scope(null, List.of(root), Map.of());
        page.rootScope = scope;
        page.declareLocals(root);
        page.wire(root, scope, page.bindings);
        page.captureAuthored(root);
        PAGES.put(root, page);
        JsonElement script = page.live.extras().of(root).get(DocumentExtras.SCRIPT);
        if (script != null) ScriptedPage.attach(page, root, script.getAsString());
        root.whileConnected(() -> {
            UIDocument doc = root.document();
            if (doc != null) {
                UiTemplates.installSheets(doc, app.kind().sheets());
                template.installSheets(doc);
            }
            for (Binding b : page.bindings) b.start();
            Connection reloads = liveReload() && doc != null
                    ? UiTemplates.onDidReload.subscribe(() -> doc.execute(() -> redraw(root))) : null;
            return () -> {
                for (Binding b : page.bindings) b.stop();
                if (reloads != null) reloads.disconnect();
            };
        });
        return root;
    }

    /** Whether a shown page redraws from its document when the document is read anew: a development run's. */
    public static boolean liveReload() {
        return Boolean.getBoolean(LIVE_RELOAD);
    }

    /** The flag for {@link #liveReload}. */
    public static final String LIVE_RELOAD = "crystalgui.pages.liveReload";

    // The navigator's snapshot round-tripped, its pages built again from the new documents. A slot the player changed
    // keeps the snapshot's value; every other takes the new document's, and bindings run again over both
    private static void redraw(UIElement root) {
        Navigator nav = Navigator.of(root);
        DocumentPage was = PAGES.get(root);
        if (nav == null || nav.page() != root || was == null) return;
        Map<String, Set<String>> edited = was.edited();
        CgStateMap<JsonElement> snapshot = new CgStateMap<>(CgJsonOps.INSTANCE);
        nav.save(snapshot);
        nav.restore(snapshot);
        DocumentPage now = PAGES.get(nav.page());
        if (now != null) now.restored(edited);
    }

    /** Each page's own, by its root: what a redraw reads the old page's edits from. */
    private static final Map<UIElement, DocumentPage> PAGES = Collections.synchronizedMap(new WeakHashMap<>());

    /** The slots of each widget with an id as its document left them, before a binding or the player wrote one. */
    private final Map<String, JsonObject> authored = new HashMap<>();

    private void captureAuthored(UIElement node) {
        if (!node.id().isEmpty()) {
            CgStateMap<JsonElement> slots = new CgStateMap<>(CgJsonOps.INSTANCE);
            WidgetContracts.writeState(node, slots);
            JsonElement encoded = slots.encode();
            authored.put(node.id(), encoded.isJsonObject() ? encoded.getAsJsonObject() : new JsonObject());
        }
        for (UIElement child : node.children()) captureAuthored(child);
    }

    // by id, the slots whose value is no longer the document's
    private Map<String, Set<String>> edited() {
        Map<String, Set<String>> out = new HashMap<>();
        for (Map.Entry<String, JsonObject> e : authored.entrySet()) {
            UIElement node = live.root().id().equals(e.getKey()) ? live.root() : live.root().getElementById(e.getKey());
            if (node == null) continue;
            CgStateMap<JsonElement> now = new CgStateMap<>(CgJsonOps.INSTANCE);
            WidgetContracts.writeState(node, now);
            JsonElement encoded = now.encode();
            JsonObject current = encoded.isJsonObject() ? encoded.getAsJsonObject() : new JsonObject();
            Set<String> keys = new HashSet<>();
            for (Map.Entry<String, JsonElement> k : current.entrySet()) keys.add(k.getKey());
            for (Map.Entry<String, JsonElement> k : e.getValue().entrySet()) keys.add(k.getKey());
            Set<String> changed = new HashSet<>();
            for (String k : keys) if (!Objects.equals(current.get(k), e.getValue().get(k))) changed.add(k);
            out.put(e.getKey(), changed);
        }
        return out;
    }

    // after a snapshot was restored over this page: the document's values back where the player changed nothing
    private void restored(Map<String, Set<String>> edited) {
        for (Map.Entry<String, JsonObject> e : authored.entrySet()) {
            UIElement node = live.root().id().equals(e.getKey()) ? live.root() : live.root().getElementById(e.getKey());
            if (node == null) continue;
            Set<String> keep = edited.getOrDefault(e.getKey(), Set.of());
            // whole: a slot the map leaves out is read as its fallback
            CgStateMap<JsonElement> restoredSlots = new CgStateMap<>(CgJsonOps.INSTANCE);
            WidgetContracts.writeState(node, restoredSlots);
            JsonElement encoded = restoredSlots.encode();
            JsonObject apply = new JsonObject();
            if (encoded.isJsonObject()) {
                for (Map.Entry<String, JsonElement> slot : encoded.getAsJsonObject().entrySet()) {
                    if (keep.contains(slot.getKey())) apply.add(slot.getKey(), slot.getValue());
                }
            }
            for (Map.Entry<String, JsonElement> slot : e.getValue().entrySet()) if (!keep.contains(slot.getKey())) apply.add(slot.getKey(), slot.getValue());
            WidgetContracts.readState(node, new CgStateMap<>(CgJsonOps.INSTANCE, apply));
        }
        for (Binding b : bindings) b.run();
    }

    // ── What a page's script reaches, through ScriptedPage ──────────────────────────────────────

    AppContext app() {
        return app;
    }

    @Nullable
    String namespace() {
        return namespace;
    }

    Scope rootScope() {
        return rootScope;
    }

    List<Replica<?>> replicas() {
        return replicas;
    }

    Property<Object> localValue(String name) {
        return local(name);
    }

    void setSlotFor(UIElement node, State<?, ?> slot, @Nullable Object value) {
        setSlot(node, slot, value);
    }

    static void labelOf(UIElement node, String label) {
        LABELS.put(node, label);
    }

    /** A command by name, as {@code send(...)} in a document runs it; refused and counted where no state has it. */
    void sendFor(String command, @Nullable Object value, UIElement control) {
        runOne("send", Arrays.asList(command, value), rootScope, control);
    }

    /** A call by name; {@code answered} with its answer. */
    void callFor(String name, @Nullable Object value, Consumer<Object> answered, UIElement control) {
        for (Replica<?> r : replicas) {
            CgNetCall<?, ?> found = r.type().call(name);
            if (found == null) continue;
            if (!r.present().get()) {
                refuse(control, name + ": its state has not arrived");
                return;
            }
            callTyped(r, found, argsOf(found, value), answer -> answered.accept(structured(found.result(), answer)),
                    error -> { }, () -> { });
            return;
        }
        refuse(control, "no call " + name);
    }

    /** Actions, commands and slots refused at run time since start: what the validator could not see. */
    public static long refused() {
        return REFUSED.get();
    }

    /** Bindings whose expression failed when it ran, since start. */
    public static long failed() {
        return FAILED.get();
    }

    // ── Wiring ──────────────────────────────────────────────────────────────────────────────────

    // Before any binding runs: one reading a value nothing has set yet would fail, and watch nothing
    private void declareLocals(UIElement root) {
        Set<String> names = new HashSet<>();
        PageValidator.collect(live, root, names, new HashMap<>());
        for (String name : names) {
            if (routeValues.containsKey(name) || rootScope.element(name) != null) continue;
            boolean state = false;
            for (Replica<?> r : replicas) state |= fieldOf(r.type(), name) != null;
            if (!state) local(name);
        }
    }

    /** {@code node}'s own {@code disabled}, kept while an unanswered call holds it. */
    void setDisabled(UIElement node, boolean value) {
        disabled.put(node, value);
        if (!held.containsKey(node)) node.setEnabled(!value);
    }

    private void hold(UIElement control) {
        held.merge(control, 1, Integer::sum);
        control.setEnabled(false);
    }

    private void release(UIElement control) {
        if (held.merge(control, -1, Integer::sum) > 0) return;
        held.remove(control);
        control.setEnabled(!disabled.getOrDefault(control, false));
    }

    /** Wires {@code node} and what is under it in {@code scope}, its bindings into {@code into}. */
    private void wire(UIElement node, Scope scope, List<Binding> into) {
        translateText(node);
        Map<String, JsonElement> extras = live.extras().of(node);
        JsonElement each = extras.get(DocumentExtras.EACH);
        if (each != null) {
            into.add(new Each(node, scope, each.getAsString(), str(extras.get(DocumentExtras.KEY))));
            return;
        }
        JsonElement when = extras.get(DocumentExtras.WHEN);
        if (when != null) {
            Expr e = Expr.parse(when.getAsString());
            into.add(new Binding(scope, e, value -> node.setDisplayed(Boolean.TRUE.equals(value)), null));
        }
        JsonElement bind = extras.get(DocumentExtras.BIND);
        if (bind != null) {
            for (Map.Entry<String, JsonElement> slot : bind.getAsJsonObject().entrySet()) {
                bindSlot(node, slot.getKey(), Expr.parse(slot.getValue().getAsString()), scope, into);
            }
        }
        JsonElement on = extras.get(DocumentExtras.ON);
        if (on != null) {
            for (Map.Entry<String, JsonElement> handler : on.getAsJsonObject().entrySet()) {
                listen(node, handler.getKey(), Expr.parseActions(handler.getValue().getAsString()), scope);
            }
        }
        for (UIElement child : new ArrayList<>(node.children())) wire(child, scope, into);
    }

    @Nullable
    private static String str(@Nullable JsonElement e) {
        return e == null || e.isJsonNull() ? null : e.getAsString();
    }

    /** {@code @key} in a text slot: the player's text for the key; {@code @@} a literal {@code @}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void translateText(UIElement node) {
        for (State<?, ?> slot : slotsOf(node)) {
            if (!(slot.fallback() instanceof String)) continue;
            Object value = ((State) slot).read(node);
            if (!(value instanceof String s) || s.length() < 2 || s.charAt(0) != '@') continue;
            ((State) slot).set(node, s.charAt(1) == '@' ? s.substring(1) : translate(namespace, s.substring(1), List.of()));
        }
    }

    private void bindSlot(UIElement node, String key, Expr expr, Scope scope, List<Binding> into) {
        if (key.equals(DISABLED)) {
            into.add(new Binding(scope, expr, v -> setDisabled(node, Boolean.TRUE.equals(v)), null));
            return;
        }
        if (key.equals(VISIBLE)) {
            into.add(new Binding(scope, expr, v -> node.setDisplayed(!Boolean.FALSE.equals(v)), null));
            return;
        }
        if (key.equals(LABEL)) {
            into.add(new Binding(scope, expr, v -> LABELS.put(node, v == null ? "" : String.valueOf(v)), null));
            return;
        }
        State<?, ?> slot = slotOf(node, key);
        if (slot == null) {
            refuse(node, key + " is no slot of " + node.name());
            return;
        }
        Property<Object> twoWay = expr.isPath() && expr.names().size() == 1 ? editable(scope, expr.source().trim()) : null;
        into.add(new Binding(scope, expr, v -> setSlot(node, slot, v), twoWay == null ? null : new TwoWay(node, slot, twoWay)));
    }

    /** The property a bare name edits: a page value, or a state's key its type lets a viewer set; else null. */
    @Nullable
    @SuppressWarnings("unchecked")
    private Property<Object> editable(Scope scope, String name) {
        if (!name.matches("[A-Za-z_][A-Za-z0-9_]*")) return null;
        if (locals.containsKey(name)) return locals.get(name);
        for (Replica<?> r : replicas) {
            CgNetField<?> field = fieldOf(r.type(), name);
            if (field != null && r.type().settable(field)) return (Property<Object>) (Property<?>) r.edited(field);
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void setSlot(UIElement node, State<?, ?> slot, @Nullable Object value) {
        Object coerced = coerce(value, slot.fallback());
        Object was = ((State) slot).read(node);
        if (Objects.equals(was, coerced)) return;
        ((State) slot).set(node, coerced);
        changes(node).emit();
    }

    /** A plain value as a slot's type: the slot's fallback says which. */
    @Nullable
    static Object coerce(@Nullable Object value, @Nullable Object like) {
        if (like instanceof String) return value == null ? "" : value instanceof Double d && d == Math.rint(d) && !Double.isInfinite(d)
                ? String.valueOf((long) (double) d) : String.valueOf(value);
        if (value instanceof Number n) {
            if (like instanceof Integer) return n.intValue();
            if (like instanceof Long) return n.longValue();
            if (like instanceof Float) return n.floatValue();
            if (like instanceof Double) return n.doubleValue();
        }
        if (like instanceof Boolean) return Boolean.TRUE.equals(value);
        return value == null ? like : value;
    }

    private void listen(UIElement node, String kind, List<Expr.Action> actions, Scope scope) {
        Event<?, ?> event = eventOf(node, kind);
        if (event == null) {
            refuse(node, kind + " is no event of " + node.name());
            return;
        }
        attach(event, node, payload -> run(actions, scope.with(Map.of("event", payload == null ? "" : payload)), node));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void attach(Event<?, ?> event, UIElement node, Consumer<Object> sink) {
        ((Event) event).attach(node, sink);
    }

    /** A widget's change signal: fired by its contract's events, its slots' backing properties and this page's sets. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private Signal.Action changes(UIElement node) {
        Signal.Action known = widgetChanges.get(node);
        if (known != null) return known;
        Signal.Action made = new Signal.Action();
        widgetChanges.put(node, made);
        for (Event<?, ?> e : eventsOf(node)) attach(e, node, p -> made.emit());
        for (State<?, ?> slot : slotsOf(node)) {
            Property<?> backing = ((State) slot).backing(node);
            if (backing != null) backing.changed.connect((was, now) -> made.emit());
        }
        return made;
    }

    // ── Actions ─────────────────────────────────────────────────────────────────────────────────

    private void run(List<Expr.Action> actions, Scope scope, UIElement control) {
        for (Expr.Action action : actions) {
            List<Object> v;
            try {
                v = action.values(scope);
            } catch (ExprException failed) {
                FAILED.incrementAndGet();
                CrystalGuiCore.LOGGER.warn("[cgui] {}: {}(…) did not run: {}", origin, action.name(), failed.getMessage());
                return;
            }
            if (!runOne(action.name(), v, scope, control)) return;
        }
    }

    // Whether the next action runs
    private boolean runOne(String name, List<Object> v, Scope scope, UIElement control) {
        switch (name) {
            case "send": {
                String command = arg(v, 0);
                for (Replica<?> r : replicas) {
                    CgNetCommand<?> found = command == null ? null : r.type().command(command);
                    if (found == null) continue;
                    if (!r.present().get()) return refuse(control, command + ": its state has not arrived");
                    sendTyped(r, found, v.size() > 1 ? v.get(1) : null);
                    return true;
                }
                return refuse(control, "no command " + command);
            }
            case "call": {
                String call = arg(v, 0);
                for (Replica<?> r : replicas) {
                    CgNetCall<?, ?> found = call == null ? null : r.type().call(call);
                    if (found == null) continue;
                    if (!r.present().get()) return refuse(control, call + ": its state has not arrived");
                    String into = arg(v, 2), refusedInto = arg(v, 3);
                    Object args = argsOf(found, v.size() > 1 ? v.get(1) : null);    // first: one it cannot read holds nothing
                    if (refusedInto != null) local(refusedInto).set(null);
                    hold(control);
                    callTyped(r, found, args, answer -> {
                        if (into != null) local(into).set(structured(found.result(), answer));
                    }, error -> {
                        if (refusedInto != null) local(refusedInto).set(error.code());
                    }, () -> release(control));
                    return true;
                }
                return refuse(control, "no call " + call);
            }
            case "notify": {
                String what = arg(v, 0);
                if (what == null) return refuse(control, "notify(name[, values])");
                Object values = v.size() > 1 ? v.get(1) : null;
                app.notify(what, map -> fill(map, values));
                return true;
            }
            case "set": {
                String local = arg(v, 0);
                if (local == null || v.size() < 2) return refuse(control, "set(name, value)");
                local(local).set(v.get(1));
                return true;
            }
            case "push":
            case "replace":
            case "dialog": {
                String page = arg(v, 0);
                if (page == null) return refuse(control, name + "(page[, values])");
                Route.Named route = Route.named(page, values(v.size() > 1 ? v.get(1) : null));
                if (name.equals("push")) app.nav().push(route);
                else if (name.equals("replace")) app.nav().replace(route);
                else app.nav().dialog(route);
                return true;
            }
            case "answer":
                app.nav().answer(v.isEmpty() ? null : v.get(0));
                return true;
            case "back":
                app.nav().back();
                return true;
            case "forward":
                app.nav().forward();
                return true;
            case "close":
                app.close();
                return false;
            case "focus": {
                String id = arg(v, 0);
                UIElement target = id == null ? null : scope.element(id);
                UIDocument doc = control.document();
                if (target == null || doc == null) return refuse(control, "no element " + id + " to focus");
                doc.focus().requestFocus(target);
                return true;
            }
            default:
                return refuse(control, "no action " + name);
        }
    }

    @Nullable
    private static String arg(List<Object> v, int i) {
        return i < v.size() && v.get(i) instanceof String s ? s : null;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> values(@Nullable Object v) {
        if (v == null) return Map.of();
        if (v instanceof Map<?, ?> m) {
            Map<String, Object> out = new LinkedHashMap<>();
            for (Map.Entry<?, ?> e : m.entrySet()) out.put(String.valueOf(e.getKey()), e.getValue());
            return out;
        }
        return Map.of("value", v);
    }

    private static void fill(CgStateMap<Object> map, @Nullable Object values) {
        for (Map.Entry<String, Object> e : values(values).entrySet()) map.putRaw(e.getKey(), e.getValue());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void sendTyped(Replica<?> r, CgNetCommand<?> command, @Nullable Object plain) {
        Object value = command.codec() == null ? null : command.codec().decode(CgPlainOps.INSTANCE, plainOf(plain));
        ((Replica) r).send(command, value);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void callTyped(Replica<?> r, CgNetCall<?, ?> call, @Nullable Object args, Consumer<Object> answered,
                                  Consumer<CgReplyError> refused, Runnable settled) {
        Replica.Asked<Object> asked = ((Replica) r).call(call, args);
        asked.reply().then(answered::accept).onError(refused::accept).always(settled);
    }

    @Nullable
    private static Object argsOf(CgNetCall<?, ?> call, @Nullable Object plain) {
        return call.args().decode(CgPlainOps.INSTANCE, plainOf(plain));
    }

    /**
     * {@code v} as {@code codec} writes it where that holds a map: an object, or a list of them, read by their keys and
     * never by reflection. Anything else as it is, so a slot of its own type still takes it.
     */
    @Nullable
    @SuppressWarnings({"unchecked", "rawtypes"})
    static Object structured(@Nullable CgCodec<?> codec, @Nullable Object v) {
        if (codec == null || isPlain(v)) return v;
        Object written = ((CgCodec) codec).encode(CgPlainOps.INSTANCE, v);
        if (written instanceof Map) return written;
        if (written instanceof List<?> list) for (Object item : list) if (item instanceof Map) return written;
        return v;
    }

    private static boolean isPlain(@Nullable Object v) {
        if (v instanceof List<?> list) {
            for (Object item : list) if (!isPlain(item)) return false;
            return true;
        }
        if (v instanceof Map<?, ?> map) {
            for (Object item : map.values()) if (!isPlain(item)) return false;
            return true;
        }
        return v == null || v instanceof String || v instanceof Number || v instanceof Boolean;
    }

    /** An expression's value as a plain tree for a codec: ints as the plain {@code Integer} where they fit. */
    @Nullable
    static Object plainOf(@Nullable Object v) {
        if (v instanceof Long n && n >= Integer.MIN_VALUE && n <= Integer.MAX_VALUE) return (int) (long) n;
        if (v instanceof List<?> list) {
            List<Object> out = new ArrayList<>(list.size());
            for (Object item : list) out.add(plainOf(item));
            return out;
        }
        if (v instanceof Map<?, ?> map) {
            Map<Object, Object> out = new LinkedHashMap<>();
            for (Map.Entry<?, ?> e : map.entrySet()) out.put(e.getKey(), plainOf(e.getValue()));
            return out;
        }
        return v;
    }

    private Property<Object> local(String name) {
        return locals.computeIfAbsent(name, n -> new Property<>(null));
    }

    private boolean refuse(UIElement node, String why) {
        REFUSED.incrementAndGet();
        CrystalGuiCore.LOGGER.warn("[cgui] {}: {} refused: {}", origin, describe(node), why);
        return false;
    }

    private static String describe(UIElement node) {
        return node.id().isEmpty() ? node.name().toString() : "#" + node.id();
    }

    // ── Contracts ───────────────────────────────────────────────────────────────────────────────

    /** Every slot {@code node}'s contracts declare, its class's first. */
    static List<State<?, ?>> slotsOf(UIElement node) {
        List<State<?, ?>> out = new ArrayList<>();
        for (Class<?> at = node.getClass(); at != null && at != Object.class; at = at.getSuperclass()) {
            WidgetContract<?> contract = WidgetContracts.of(at);
            if (contract != null) out.addAll(contract.states());
        }
        return out;
    }

    @Nullable
    static State<?, ?> slotOf(UIElement node, String key) {
        for (State<?, ?> s : slotsOf(node)) if (s.key().equals(key)) return s;
        return null;
    }

    static List<Event<?, ?>> eventsOf(UIElement node) {
        List<Event<?, ?>> out = new ArrayList<>();
        for (Class<?> at = node.getClass(); at != null && at != Object.class; at = at.getSuperclass()) {
            WidgetContract<?> contract = WidgetContracts.of(at);
            if (contract != null) out.addAll(contract.events());
        }
        return out;
    }

    @Nullable
    static Event<?, ?> eventOf(UIElement node, String kind) {
        for (Event<?, ?> e : eventsOf(node)) if (e.kind().equals(kind)) return e;
        return null;
    }

    @Nullable
    static CgNetField<?> fieldOf(CgNetType<?> type, String name) {
        for (CgNetField<?> f : type.fields()) if (f.name().equals(name)) return f;
        return null;
    }

    /** {@code t(key, args…)}: the player's text, its {@code %s} and {@code %1$s} filled, as Minecraft's language files write them. */
    static String translate(@Nullable String namespace, String key, List<Object> args) {
        String pattern = CgI18n.translate(key);
        if (pattern == null) pattern = namespace == null ? key : LangTables.of(namespace).getOrDefault(key, key);
        if (args.isEmpty()) return pattern;
        Object[] filled = new Object[args.size()];
        for (int i = 0; i < filled.length; i++) {
            Object a = args.get(i);
            filled[i] = a instanceof Double d && d == Math.rint(d) && !Double.isInfinite(d) ? String.valueOf((long) (double) d) : String.valueOf(a);
        }
        try {
            return String.format(Locale.ROOT, pattern, filled);
        } catch (IllegalFormatException bad) {
            return pattern;
        }
    }

    // ── Scopes and bindings ─────────────────────────────────────────────────────────────────────

    /** Where names resolve: a row's values, then the page's (its values, widgets, states, route). */
    final class Scope implements ExprEnv {
        @Nullable
        final Scope parent;
        /** Where its widgets are found by id: the page's root, or one row's elements. */
        final List<UIElement> roots;
        final Map<String, Object> vars;
        /** The reads of the evaluation under way, or null. */
        @Nullable
        List<Object> reads;

        Scope(@Nullable Scope parent, List<UIElement> roots, Map<String, Object> vars) {
            this.parent = parent;
            this.roots = roots;
            this.vars = vars;
        }

        Scope with(Map<String, Object> more) {
            return new Scope(this, List.of(), more);
        }

        @Nullable
        UIElement element(String id) {
            for (Scope s = this; s != null; s = s.parent) {
                for (UIElement root : s.roots) {
                    if (id.equals(root.id())) return root;
                    UIElement found = root.getElementById(id);
                    if (found != null) return found;
                }
            }
            return null;
        }

        @Override
        public Object name(String name) {
            for (Scope s = this; s != null; s = s.parent) if (s.vars.containsKey(name)) return s.vars.get(name);
            Property<Object> local = locals.get(name);
            if (local != null) {
                read(local);
                return local.get();
            }
            UIElement widget = element(name);
            if (widget != null) return widget;
            for (Replica<?> r : replicas) {
                CgNetField<?> field = fieldOf(r.type(), name);
                if (field == null) continue;
                Property<?> value = r.value(field);
                read(value);
                return structured(field.codec(), value.get());
            }
            if (routeValues.containsKey(name)) return routeValues.get(name);
            return UNDEFINED;
        }

        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public Object member(Object target, String name) {
            if (!(target instanceof UIElement node)) return UNDEFINED;
            read(changes(node));
            if (name.equals(DISABLED)) return !node.isEnabled();
            if (name.equals(VISIBLE)) return node.isDisplayed();
            State<?, ?> slot = slotOf(node, name);
            return slot == null ? UNDEFINED : ((State) slot).read(node);
        }

        private void read(Object source) {
            for (Scope s = this; s != null; s = s.parent) {
                if (s.reads != null) {
                    s.reads.add(source);
                    return;
                }
            }
        }

        @Override
        public String translate(String key, List<Object> args) {
            return DocumentPage.translate(namespace, key, args);
        }

        @Override
        public Locale locale() {
            return CgI18n.locale();
        }
    }

    /** A slot written back to its key as the player changes it. */
    private record TwoWay(UIElement node, State<?, ?> slot, Property<Object> into) {
    }

    /** An expression applied to something, re-run when a value it read changes. */
    private class Binding {
        final Scope scope;
        final Expr expr;
        final Consumer<Object> apply;
        @Nullable
        final TwoWay twoWay;
        private final List<Connection> watching = new ArrayList<>();
        @Nullable
        private Connection back;
        private boolean running, warned;

        Binding(Scope scope, Expr expr, Consumer<Object> apply, @Nullable TwoWay twoWay) {
            this.scope = scope;
            this.expr = expr;
            this.apply = apply;
            this.twoWay = twoWay;
        }

        void start() {
            run();
            if (twoWay != null) {
                // what the player changes goes to the key: an edit for a state's, a set for the page's
                back = changes(twoWay.node).connect(() -> {
                    @SuppressWarnings({"unchecked", "rawtypes"}) Object now = ((State) twoWay.slot).read(twoWay.node);
                    twoWay.into.set(now);
                });
            }
        }

        void stop() {
            for (Connection c : watching) c.disconnect();
            watching.clear();
            if (back != null) back.disconnect();
            back = null;
        }

        /** Applies a value the expression answered. */
        void show(@Nullable Object value) {
            apply.accept(value);
        }

        void run() {
            if (running) return;
            running = true;
            List<Object> reads = new ArrayList<>();
            scope.reads = reads;
            try {
                show(expr.eval(scope));
            } catch (ExprException failed) {
                FAILED.incrementAndGet();
                if (!warned) {
                    warned = true;
                    CrystalGuiCore.LOGGER.warn("[cgui] {}: '{}' did not evaluate: {}", origin, expr.source(), failed.getMessage());
                }
            } finally {
                scope.reads = null;
                running = false;
            }
            for (Connection c : watching) c.disconnect();
            watching.clear();
            for (Object source : reads) {
                if (source instanceof Property<?> p) watching.add(p.changed.connect((was, now) -> run()));
                else if (source instanceof Signal.Action s) watching.add(s.connect(this::run));
            }
        }
    }

    /** {@code item in list}: the node's children, described once, built again for each value. */
    private final class Each extends Binding {
        final UIElement holder;
        final String var;
        @Nullable
        final Expr key;
        final List<JsonObject> rowTemplate = new ArrayList<>();
        private final Map<Object, Row> rows = new LinkedHashMap<>();

        Each(UIElement holder, Scope scope, String each, @Nullable String key) {
            super(scope, listOf(each), v -> { }, null);
            this.holder = holder;
            this.var = each.substring(0, each.indexOf(" in ")).trim();
            this.key = key == null ? null : Expr.parse(key);
            for (UIElement child : new ArrayList<>(holder.children())) {
                rowTemplate.add(live.mirror().describe(child, live.extras()).getAsJsonObject());
                holder.remove(child);
            }
        }

        @Override
        void stop() {
            super.stop();
            for (Row row : rows.values()) row.remove();
            rows.clear();
        }

        @Override
        void show(@Nullable Object value) {
            List<Object> items = new ArrayList<>();
            if (value instanceof List<?> l) items.addAll(l);
            else if (value instanceof Map<?, ?> m) items.addAll(m.values());
            Map<Object, Row> next = new LinkedHashMap<>();
            int index = 0;
            for (Object item : items) {
                Object normalized = item instanceof Integer i ? (long) i : item;
                Map<String, Object> vars = Map.of(var, normalized, "index", (long) index);
                Object k = key == null ? (Object) (long) index : key.eval(scope.with(vars));
                Row row = rows.remove(k);
                if (row == null) row = new Row(vars);
                else row.update(vars);
                next.put(k, row);
                index++;
            }
            for (Row gone : rows.values()) gone.remove();
            rows.clear();
            rows.putAll(next);
            int at = 0;
            for (Row row : rows.values()) {
                for (UIElement e : row.elements) {
                    if (holder.children().indexOf(e) != at) {
                        holder.remove(e);
                        holder.insertAt(at, e);
                    }
                    at++;
                }
            }
        }

        /** One value's copy of the children. */
        private final class Row {
            final List<UIElement> elements = new ArrayList<>();
            final List<Binding> own = new ArrayList<>();
            final Scope rowScope;

            Row(Map<String, Object> vars) {
                for (JsonObject described : rowTemplate) elements.add(live.mirror().decode(described, live.extras()));
                rowScope = new Scope(scope, elements, new HashMap<>(vars));
                for (UIElement e : elements) wire(e, rowScope, own);
                for (Binding b : own) b.start();
            }

            void update(Map<String, Object> vars) {
                if (vars.equals(rowScope.vars)) return;
                rowScope.vars.clear();
                rowScope.vars.putAll(vars);
                for (Binding b : own) b.run();
            }

            void stop() {
                for (Binding b : own) b.stop();
            }

            void remove() {
                stop();
                for (UIElement e : elements) {
                    holder.remove(e);
                    live.extras().forget(e);
                }
            }
        }
    }

    private static Expr listOf(String each) {
        int in = each.indexOf(" in ");
        if (in <= 0) throw new ExprException(ExprException.SYNTAX, 0, "each is 'item in list', not '" + each + "'");
        return Expr.parse(each.substring(in + 4));
    }
}
