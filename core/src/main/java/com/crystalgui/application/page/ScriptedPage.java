package com.crystalgui.application.page;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import com.crystalgraphics.audio.CgSounds;
import com.crystalgraphics.net.object.CgNetField;
import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.page.script.PageScripts;
import com.crystalgui.application.page.script.api.Callback;
import com.crystalgui.application.page.script.api.Page;
import com.crystalgui.application.page.script.api.PaintWorklet;
import com.crystalgui.application.page.script.api.Painter;
import com.crystalgui.render.image.CgUiPainter;
import com.crystalgui.application.state.Replica;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.property.Property;
import com.crystalgui.core.settings.Preferences;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.contract.Event;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.application.nav.Route;
import com.crystalgui.application.page.expr.ExprEnv;
import java.util.HashSet;
import java.util.function.Consumer;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A document page's script: the {@link Page} it is handed, over the page's own widgets, values and states, and the
 * life around it: availability, the player's consent for the server, the budget's stop.
 *
 * <ul>
 *   <li>Started once its page is in a document; its handlers, watchers and timers end as the page leaves.</li>
 *   <li>A server's script runs only with the language mod and the player's consent for that server
 *       ({@link #CONSENT_PREFIX}), asked once by the engine's own notice; until then, and after a refusal, the page
 *       shows without it and says so.</li>
 *   <li>A budget's stop turns off every script of its application for the session, and the player is told.</li>
 *   <li>No method of a script object is called but through {@link PageScripts.Loaded#invoke}: a script's
 *       {@code hashCode} or {@code toString} would run outside its budget.</li>
 * </ul>
 */
public final class ScriptedPage implements Page {

    /** {@code scripts.server.<namespace>}: {@code allow} or {@code deny}, the player's answer for a server's scripts. */
    public static final String CONSENT_PREFIX = "scripts.server.";

    /** Applications whose scripts a budget stopped, for the rest of the session. */
    private static final Set<AppContext> STOPPED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    /** Namespaces asked this session, so one notice asks for all of a server's pages. */
    private static final Set<String> ASKED = Collections.synchronizedSet(new HashSet<>());

    private final DocumentPage page;
    private final UIElement root;
    private final String asset;
    private final List<Connection> held = new ArrayList<>();
    private final List<Timer> timers = new ArrayList<>();
    @Nullable
    private PageScripts.Loaded loaded;

    private ScriptedPage(DocumentPage page, UIElement root, String asset) {
        this.page = page;
        this.root = root;
        this.asset = asset;
    }

    /** Runs {@code asset}'s script over {@code page} while {@code root} is in a document. */
    static void attach(DocumentPage page, UIElement root, String asset) {
        ScriptedPage scripted = new ScriptedPage(page, root, asset);
        // ONCE, on its page's first connect: a page Back returns to is the same page, its script's state with it
        boolean[] started = {false};
        root.whileConnected(() -> {
            if (!started[0]) {
                started[0] = true;
                scripted.start();
            }
            return () -> { };
        });
    }

    // ── Life ────────────────────────────────────────────────────────────────────────────────────

    private void start() {
        AppContext app = page.app();
        if (STOPPED.contains(app)) return;
        String extension = asset.substring(asset.lastIndexOf('.') + 1);
        PageScripts engine = PageScripts.forExtension(extension);
        String server = app.kind().fromServer();
        if (engine == null) {
            skipped("this game has no engine for ." + extension + " scripts; the page shows without them");
            return;
        }
        if (server != null) {
            String answer = Preferences.current().raw(CONSENT_PREFIX + server);
            if ("deny".equals(answer)) {
                skipped(server + "'s scripts are off, as you chose; the page shows without them");
                return;
            }
            if (!"allow".equals(answer)) {
                ask(server);
                return;
            }
        }
        String source;
        try {
            source = CgIO.loadSource(assetPath(asset));
        } catch (RuntimeException missing) {
            skipped(asset + " could not be read");
            return;
        }
        try {
            loaded = engine.load(asset, extension, source, this);
        } catch (PageScripts.Refused refused) {
            CrystalGuiCore.LOGGER.warn("[cgui] {} was refused: {}", asset, refused.getMessage());
            skipped(asset + " was refused: " + refused.getMessage());
        } catch (PageScripts.Stopped stopped) {
            stopped(stopped.getMessage());
        } catch (PageScripts.Failed failed) {
            CrystalGuiCore.LOGGER.warn("[cgui] {} failed as it started: {}", asset, failed.getMessage());
        }
    }

    private void stop() {
        for (Connection c : held) c.disconnect();
        held.clear();
        for (Timer t : timers) t.done = true;
        timers.clear();
        loaded = null;
    }

    // the engine's own notice, never a document's: what a server's page could imitate is not what asks
    private void ask(String server) {
        if (!ASKED.add(server)) return;
        page.app().notifications().show(Notification.info(server + " wants to run scripts in its pages. They reach only "
                        + "its own applications, never your files, other applications or the network.")
                .withAction("Allow", () -> answer(server, "allow"))
                .withSecondaryAction("Not now", () -> answer(server, "deny")));
    }

    private void answer(String server, String answer) {
        Preferences.update(p -> p.with(CONSENT_PREFIX + server, answer));
        if ("allow".equals(answer)) {
            UIDocument doc = root.document();
            if (doc != null) doc.execute(this::start);
        }
    }

    private void skipped(String why) {
        CrystalGuiCore.LOGGER.info("[cgui] {}: {}", asset, why);
        page.app().notifications().show(Notification.info(why).from(page.app().kind().id(), page.app().kind().displayName()));
    }

    private void stopped(String why) {
        STOPPED.add(page.app());
        stop();
        CrystalGuiCore.LOGGER.warn("[cgui] {} was stopped: {}", asset, why);
        page.app().notifications().show(Notification.warning(page.app().kind().displayName() + "'s script was stopped: "
                + why + ". Its pages work on without it."));
    }

    private static final AtomicLong INVOCATIONS = new AtomicLong();

    /** Calls into page scripts since start, every script's: what a measurement reads between draws. */
    public static long invocations() {
        return INVOCATIONS.get();
    }

    /** Whether a budget stopped {@code app}'s scripts this session. */
    static boolean stoppedFor(AppContext app) {
        return STOPPED.contains(app);
    }

    // a handler of the script's, under its budget; nothing of the script runs any other way
    private void invoke(Callback handler, @Nullable Object value) {
        PageScripts.Loaded running = loaded;
        if (running == null) return;
        INVOCATIONS.incrementAndGet();
        try {
            running.invoke(handler, value);
        } catch (PageScripts.Stopped over) {
            stopped(over.getMessage());
        } catch (PageScripts.Failed failed) {
            CrystalGuiCore.LOGGER.warn("[cgui] {}: {}", asset, failed.getMessage());
        }
    }

    static String assetPath(String asset) {
        int colon = asset.indexOf(':');
        return "/assets/" + asset.substring(0, colon) + "/" + asset.substring(colon + 1);
    }

    // ── The facade ──────────────────────────────────────────────────────────────────────────────

    @Nullable
    private UIElement element(String id) {
        return page.rootScope().element(id);
    }

    @Override
    @Nullable
    public Object slot(String id, String slot) {
        UIElement node = element(id);
        if (node == null) return null;
        Object value = page.rootScope().member(node, slot);
        return value == ExprEnv.UNDEFINED ? null : plain(value);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void set(String id, String slot, @Nullable Object value) {
        UIElement node = element(id);
        if (node == null) throw new IllegalArgumentException("no element #" + id);
        switch (slot) {
            case DocumentPage.DISABLED -> page.setDisabled(node, Boolean.TRUE.equals(value));
            case DocumentPage.VISIBLE -> node.setDisplayed(!Boolean.FALSE.equals(value));
            case DocumentPage.LABEL -> DocumentPage.labelOf(node, value == null ? "" : String.valueOf(value));
            default -> {
                State<?, ?> s = DocumentPage.slotOf(node, slot);
                if (s == null) throw new IllegalArgumentException(slot + " is no slot of #" + id);
                if (value instanceof String text && text.length() > 1 << 16) throw new IllegalArgumentException("a text over 65536 chars");
                page.setSlotFor(node, s, value);
            }
        }
    }

    @Override
    @Nullable
    public Object state(String key) {
        for (Replica<?> r : page.replicas()) {
            CgNetField<?> field = DocumentPage.fieldOf(r.type(), key);
            if (field != null) return plain(DocumentPage.structured(field.codec(), r.value(field).get()));
        }
        return null;
    }

    @Override
    public double number(String key) {
        return state(key) instanceof Number n ? n.doubleValue() : 0;
    }

    @Override
    @Nullable
    public Object local(String name) {
        return plain(page.localValue(name).get());
    }

    @Override
    public void local(String name, @Nullable Object value) {
        page.localValue(name).set(value);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void on(String id, String event, Callback handler) {
        UIElement node = element(id);
        if (node == null) throw new IllegalArgumentException("no element #" + id);
        Event<?, ?> e = DocumentPage.eventOf(node, event);
        if (e == null) throw new IllegalArgumentException(event + " is no event of #" + id);
        ((Event) e).attach(node, (Consumer<Object>) payload -> invoke(handler, plain(payload)));
    }

    @Override
    public void watch(String name, Callback handler) {
        for (Replica<?> r : page.replicas()) {
            CgNetField<?> field = DocumentPage.fieldOf(r.type(), name);
            if (field == null) continue;
            Property<?> value = r.value(field);
            held.add(value.changed.connect((was, now) -> invoke(handler, plain(DocumentPage.structured(field.codec(), now)))));
            return;
        }
        Property<Object> local = page.localValue(name);
        held.add(local.changed.connect((was, now) -> invoke(handler, plain(now))));
    }

    @Override
    public void send(String command, @Nullable Object value) {
        page.sendFor(command, value, root);
    }

    @Override
    public void call(String name, @Nullable Object value, Callback answered) {
        page.callFor(name, value, answer -> invoke(answered, plain(answer)), root);
    }

    @Override
    public void push(String name, @Nullable Map<String, Object> values) {
        page.app().nav().push(Route.named(name, values == null ? Map.of() : values));
    }

    @Override
    public void back() {
        page.app().nav().back();
    }

    @Override
    public void forward() {
        page.app().nav().forward();
    }

    @Override
    public void after(int ticks, Callback handler) {
        timer(ticks, false, handler);
    }

    @Override
    public void every(int ticks, Callback handler) {
        timer(ticks, true, handler);
    }

    /** A timer at the game's tick rate, on the page's document, ended with the page. */
    private static final class Timer {
        boolean done;
    }

    private void timer(int ticks, boolean repeat, Callback handler) {
        if (ticks < 1) throw new IllegalArgumentException("a timer of " + ticks + " ticks");
        if (timers.size() >= 64) throw new IllegalArgumentException("a page holds at most 64 timers");
        UIDocument doc = root.document();
        if (doc == null) return;
        Timer timer = new Timer();
        timers.add(timer);
        float period = ticks / 20f;
        float[] waited = {0};
        doc.scheduler().every(root, (delta, self) -> {
            if (timer.done) { self.disconnect(); return; }
            waited[0] += delta;
            if (waited[0] < period) return;
            waited[0] -= period;
            invoke(handler, null);
            if (!repeat) {
                timer.done = true;
                timers.remove(timer);
            }
            { if (!(!timer.done)) self.disconnect(); return; }
        });
    }

    @Override
    public void draw(String id, Painter painter) {
        UIElement node = element(id);
        if (!(node instanceof ScriptCanvas canvas)) throw new IllegalArgumentException("#" + id + " is no canvas");
        // INSIDE THE SCRIPT'S OWN CALL, on its spend: the script asked for this draw, so its painter runs now
        canvas.redraw(painter, Painter::paint);
    }

    @Override
    public void registerPaint(String name, PaintWorklet worklet) {
        if (name.isEmpty()) throw new IllegalArgumentException("a painter needs a name");
        // A painter a mod registered from Java is never replaced by a script; a script's own is, as a page reopens
        CgUiPainter existing = CgUiPainter.registered(name);
        if (existing != null && !(existing instanceof ScriptPaint)) {
            throw new IllegalArgumentException("paint(" + name + ") is registered already");
        }
        CgUiPainter.register(name, new ScriptPaint(name, worklet, handler -> invoke(handler, null)));
    }

    @Override
    public String t(String key, @Nullable List<Object> args) {
        return DocumentPage.translate(page.namespace(), key, args == null ? List.of() : args);
    }

    @Override
    public void sound(String id) {
        CgSounds.play2D(id);
    }

    @Override
    public void log(@Nullable Object line) {
        CrystalGuiCore.LOGGER.info("[script {}] {}", asset, line);
    }

    /** A value as a script holds one: numbers as doubles, an enum by name, the rest as text. */
    @Nullable
    static Object plain(@Nullable Object v) {
        if (v == null || v instanceof String || v instanceof Boolean || v instanceof Double) return v;
        if (v instanceof Number n) return n.doubleValue();
        if (v instanceof Enum<?> e) return e.name();
        if (v instanceof List<?> l) {
            List<Object> out = new ArrayList<>(l.size());
            for (Object item : l) out.add(plain(item));
            return out;
        }
        if (v instanceof Map<?, ?> m) {
            Map<String, Object> out = new LinkedHashMap<>();
            for (Map.Entry<?, ?> e : m.entrySet()) out.put(String.valueOf(e.getKey()), plain(e.getValue()));
            return out;
        }
        return String.valueOf(v);
    }
}
