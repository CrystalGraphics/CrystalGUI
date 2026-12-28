package com.crystalgui.application;

import java.util.ArrayList;
import java.util.List;

import java.util.function.Consumer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;
import com.crystalgui.application.nav.Navigator;
import com.crystalgui.application.nav.Route;
import com.crystalgui.core.window.WindowState;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.layout.TabView;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/** One state machine an instance: a host's gestures, the idle reset on a fake clock, and an eviction rebuilt equal. */
public class InstanceLifeTest {

    private static final long MINUTE = 60_000_000_000L;
    private static final Route.Named LIST = Route.named("list"), DETAIL = Route.named("detail");

    private Desktop desktop;
    private ApplicationRegistry registry;
    private long now;
    private boolean animationsWere;
    private final List<String> told = new ArrayList<>();

    /** A page with a text field, tabs and a scroller, each with an id. */
    static final class Form extends UIElement {
        final TextField name = new TextField();
        final TabView tabs = new TabView();
        final ScrollerView scroll = new ScrollerView();

        Form() {
            name.setId("name");
            tabs.setId("tabs");
            scroll.setId("scroll");
            tabs.addTab("One");
            tabs.addTab("Two");
            append(name, tabs, scroll);
        }
    }

    /** Hears its life. */
    final class Told implements Application {
        final AppContext app;

        Told(AppContext app) {
            this.app = app;
        }

        @Override
        public UIElement content() {
            return app.nav();
        }

        @Override
        public void shown() {
            told.add("shown");
        }

        @Override
        public void hidden() {
            told.add("hidden");
        }

        @Override
        public void reset() {
            told.add("reset");
        }

        @Override
        public void save(CgStateMap<?> out) {
            out.putString("own", "kept");
        }

        @Override
        public void restore(CgStateMap<?> in) {
            told.add("restored " + in.getString("own", ""));
        }
    }

    private ApplicationKind kind(String id, Consumer<ApplicationKind.Builder> more) {
        ApplicationKind.Builder b = ApplicationKind.define(id).title(id)
                .routes(r -> r.page("list", a -> new Form()).page("detail", a -> new Form()))
                .start(LIST).launch(Told::new);
        more.accept(b);
        ApplicationKind kind = b.build();
        desktop.applications().install(kind);
        return kind;
    }

    @Before
    public void arrange() {
        animationsWere = Desktop.animationsEnabled();
        Desktop.setAnimationsEnabled(false);
        desktop = Desktop.of(new UIDocument());
        desktop.persistTo(new CgInMemoryConfigStorage(), "main");
        registry = desktop.applications();
        desktop.runtime().useClock(() -> now);
    }

    @After
    public void restore() {
        Desktop.setAnimationsEnabled(animationsWere);
    }

    /** A script's application, run twice: the second takes the first's place, and a jar's id is refused. */
    @Test
    public void anApplicationRunAgainReplacesTheOneThatRan() {
        ApplicationKind first = script("test:script", "First"), second = script("test:script", "Second");
        run(first);
        run(first);
        assertEquals("the same one is brought forward", 1, registry.running().size());
        run(second);
        assertEquals(1, registry.running().size());
        assertSame(second, registry.kindOf(registry.running().get(0)));
        assertFalse(registry.isInstalled(first));
        assertSame(second, registry.byId("test:script"));

        ApplicationKind listed = kind("test:listed", b -> { });
        assertThrows(IllegalStateException.class, () -> run(script("test:listed", "Another")));
        assertTrue(registry.isInstalled(listed));
    }

    /** Run again quietly: where the old window was, behind the one being worked in, which keeps the focus. */
    @Test
    public void anApplicationRunAgainQuietlyTakesTheOldWindowsPlace() {
        run(script("test:script", "First"));
        WindowFrame old = DesktopApplicationHost.windowOf(registry.running().get(0));
        old.resizeTo(420f, 260f);
        old.moveTo(37f, 53f);
        desktop.document().frame(0.016f, 1280f, 720f);
        ApplicationKind editor = script("test:editor", "Editor");
        run(editor);
        WindowFrame working = DesktopApplicationHost.windowOf(registry.running(editor).get(0));

        runQuietly(script("test:script", "Second"));
        WindowFrame now = DesktopApplicationHost.windowOf(registry.running(script("test:script", "")).get(0));
        desktop.document().frame(0.016f, 1280f, 720f);
        assertNotSame(old, now);
        assertEquals(37f, now.getWantedLeft(), 0f);
        assertEquals(53f, now.getWantedTop(), 0f);
        assertEquals(420f, now.recordedWidth(), 0f);
        assertSame("the keyboard stays", working, desktop.windowManager().activeWindow());
        assertTrue("and it stays behind", now.stackOrder() < working.stackOrder());

        desktop.windowManager().activate(now);
        runQuietly(script("test:script", "Third"));
        assertSame("focused, it's focused again", desktop.windowManager().activeWindow(),
                DesktopApplicationHost.windowOf(registry.running(script("test:script", "")).get(0)));

        desktop.windowManager().activate(working);
        runQuietly(script("test:new", "New"));
        assertSame("with nothing to replace, it opens behind", working, desktop.windowManager().activeWindow());
    }

    /** Closing a window isn't minimising it, so it doesn't bring the tip about switching. */
    @Test
    public void onlyAMinimisedWindowBringsTheSwitchingTip() {
        Desktop.resetSwitcherAnnouncementForTesting();
        run(script("test:stays", "Stays"));
        run(script("test:other", "Other"));
        run(script("test:closed", "Closed"));
        int before = desktop.runtime().notifications().size();
        DesktopApplicationHost.windowOf(registry.running(script("test:closed", "")).get(0)).dismiss();
        desktop.document().frame(1f, 1280f, 720f);
        assertEquals(before, desktop.runtime().notifications().size());
        DesktopApplicationHost.windowOf(registry.running(script("test:other", "")).get(0)).hide();
        assertEquals(before + 1, desktop.runtime().notifications().size());
    }

    private void runQuietly(ApplicationKind kind) {
        List<Application> before = registry.running(kind);
        desktop.runtime().host().quietly(kind, before.isEmpty() ? null : before.get(0), () -> run(kind));
    }

    /** What {@link ApplicationKind#run} does on the host's thread. */
    private void run(ApplicationKind kind) {
        registry.installRun(kind);
        registry.launch(kind, null);
    }

    private static ApplicationKind script(String id, String title) {
        return ApplicationKind.define(id).title(title).content(a -> new UIElement()).build();
    }

    /** A frame is built once and stays round every page, the one it opens at included, and a dialog covers it. */
    @Test
    public void aFrameStaysRoundEveryPage() {
        List<UIElement> frames = new ArrayList<>();
        UIElement[] content = new UIElement[1];
        Navigator nav = nav(launch(kind("test:framed", b -> b.frame((app, pages) -> {
            UIElement frame = new UIElement().append(content[0] = new UIElement().append(pages));
            frames.add(frame);
            return frame;
        }))));
        UIElement list = nav.page();
        assertTrue(content[0].contains(list));
        nav.replace("detail");
        assertTrue("the next page is in it too", content[0].contains(nav.page()));
        assertFalse(content[0].contains(list));
        nav.dialog("list");
        assertEquals("built once", 1, frames.size());
        assertSame("the frame, then the dialogs over it", frames.get(0), nav.children().get(0));
        assertFalse("a dialog is over the frame, not in it", nav.children().get(1).children().isEmpty());
    }

    /** A launch that throws is shown as a fault, so the navigator itself is asked. */
    @Test
    public void aFrameThatLeavesThePagesOutFailsByName() {
        Navigator nav = nav(launch(kind("test:unplaced", b -> { })));
        IllegalStateException failed = assertThrows(IllegalStateException.class, () -> nav.useFrame(pages -> new UIElement()));
        assertTrue(failed.getMessage(), failed.getMessage().contains("test:unplaced"));
        ApplicationKind.Builder pageless = ApplicationKind.define("test:pageless").frame((app, pages) -> pages);
        assertThrows(IllegalStateException.class, pageless::build);
    }

    private Application launch(ApplicationKind kind) {
        return registry.launch(kind, (WorkspaceClient) null);
    }

    private Navigator nav(Application app) {
        return registry.contextOf(app).nav();
    }

    @Test
    public void aScreenHiddenPastTheIdleTimeResetsAndOneUnderItDoesNot() {
        Application app = launch(kind("test:idle", b -> { }));
        nav(app).push(DETAIL);
        registry.hidden(app, Presentation.SCREEN);
        now += 14 * MINUTE;
        registry.shown(app);
        assertEquals("under the idle time: where it was", DETAIL, nav(app).current());

        registry.hidden(app, Presentation.SCREEN);
        now += 16 * MINUTE;
        registry.shown(app);
        assertEquals("past it: at its start", LIST, nav(app).current());
        assertEquals("launched, hidden, shown; hidden, reset, shown", List.of("shown", "hidden", "shown", "hidden", "reset", "shown"), told);
    }

    @Test
    public void aWindowAndANeverTimesOutScreenNeverReset() {
        Application window = launch(kind("test:window", b -> { }));
        nav(window).push(DETAIL);
        registry.hidden(window, Presentation.WINDOW);
        now += 60 * MINUTE;
        registry.shown(window);
        assertEquals(DETAIL, nav(window).current());

        Application kept = launch(kind("test:kept", b -> b.screen(s -> s.neverTimesOut())));
        nav(kept).push(DETAIL);
        registry.hidden(kept, Presentation.SCREEN);
        now += 60 * MINUTE;
        registry.shown(kept);
        assertEquals(DETAIL, nav(kept).current());
    }

    @Test
    public void appResetIsTheAuthorsOwn() {
        Application app = launch(kind("test:reset", b -> { }));
        nav(app).push(DETAIL);
        registry.contextOf(app).reset();
        assertEquals(LIST, nav(app).current());
        assertTrue(told.contains("reset"));
    }

    @Test
    public void aWindowsXDestroysByDefaultAndHidesUnderHideOnClose() {
        Application destroyed = launch(kind("test:destroys", b -> { }));
        DesktopApplicationHost.mainOf(destroyed).close();
        assertEquals(ApplicationRegistry.Life.DESTROYED, registry.lifeOf(destroyed));

        Application hidden = launch(kind("test:hides", b -> b.window(w -> w.hideOnClose())));
        DesktopApplicationHost.mainOf(hidden).close();
        assertEquals(WindowState.HIDDEN, DesktopApplicationHost.mainOf(hidden).state());
        assertEquals(ApplicationRegistry.Life.HIDDEN, registry.lifeOf(hidden));
        assertTrue("told", told.contains("hidden"));
    }

    @Test
    public void anEvictedInstanceIsRebuiltEqual() {
        ApplicationKind kind = kind("test:evicted", b -> { });
        Application first = launch(kind);
        nav(first).push(DETAIL);
        Form form = (Form) nav(first).page();
        form.name.setText("typed");
        form.tabs.selectIndex(1);
        CgStateMap<Object> aimed = new CgStateMap<>(CgPlainOps.INSTANCE);
        aimed.putFloat("scrollLeft", 0f).putFloat("scrollTop", 40f);
        form.scroll.restoreView(aimed);

        registry.evict(first);
        assertFalse("evicted", registry.running().contains(first));

        Application again = launch(kind);
        assertNotSame(first, again);
        assertEquals(List.of(LIST, DETAIL), nav(again).routes());
        assertEquals(DETAIL, nav(again).current());
        Form rebuilt = (Form) nav(again).page();
        assertEquals("typed", rebuilt.name.getText());
        assertEquals(1, rebuilt.tabs.getSelectedIndex());
        CgStateMap<Object> scroll = new CgStateMap<>(CgPlainOps.INSTANCE);
        rebuilt.scroll.saveView(scroll);
        assertEquals(40f, scroll.getFloat("scrollTop", 0f), 0f);
        assertTrue(told.contains("restored kept"));
    }

    @Test
    public void twentyHiddenInstancesMeasured() {
        ApplicationKind kind = kind("test:many", b -> b.multiInstance());
        Runtime vm = Runtime.getRuntime();
        System.gc();
        long before = vm.totalMemory() - vm.freeMemory();
        List<Application> apps = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            Application app = launch(kind);
            nav(app).push(DETAIL);
            registry.hidden(app, Presentation.WINDOW);
            apps.add(app);
        }
        System.gc();
        long after = vm.totalMemory() - vm.freeMemory();
        System.out.println("[measure] twenty hidden instances: " + (after - before) / 1024 + " KiB, "
                + (after - before) / 20 / 1024 + " KiB each");
        for (Application app : apps) assertSame(ApplicationRegistry.Life.HIDDEN, registry.lifeOf(app));
    }
}
