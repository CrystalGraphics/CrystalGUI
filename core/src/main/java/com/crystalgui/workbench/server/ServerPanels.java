package com.crystalgui.workbench.server;

import java.util.LinkedHashMap;
import com.crystalgui.core.signal.Connection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executor;

import javax.annotation.Nullable;

import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.application.session.ClientSessions;
import com.crystalgui.application.session.CloseReason;
import com.crystalgui.application.state.Replica;
import com.crystalgui.application.state.StateKey;
import com.crystalgui.desktop.window.LoadingView;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.FrameScheduler;
import com.crystalgui.workbench.Workbench;
import com.crystalgui.workbench.dock.panel.DockInput;
import com.crystalgui.workbench.dock.layout.DockPanelRef;
import com.crystalgui.workbench.dock.panel.DockPanelDescriptor;

/**
 * A workbench's tabs over a server's state, one per key: opened through the server, restored from a saved layout by
 * asking it again, dropped when it refuses.
 *
 * <pre>{@code
 * workbench.serverPanels().register(Machines.PANEL);           // from a WorkbenchExtension's activate
 * workbench.serverPanels().open(Machines.PANEL, "furnace-12");
 * }</pre>
 *
 * <ul>
 *   <li>A tab shows the loading view until the server answers; with no connection it waits for one, and asks then.</li>
 *   <li>A refusal, or the server closing its session, drops the tab. A lost connection keeps it, loading, until the next
 *       connection answers its key again.</li>
 *   <li>Closing the tab ends its session on the server.</li>
 * </ul>
 */
public final class ServerPanels {

    /** The ref state key holding a tab's key: what a restore asks the server for. */
    public static final String KEY = "serverKey";

    private final Workbench workbench;
    private final Map<String, ServerPanel<?>> panels = new LinkedHashMap<>();
    /** The tab behind each key, by {@link #tabKey}. */
    private final Map<String, Tab> tabs = new LinkedHashMap<>();
    /** Tabs that asked with no connection to ask through. */
    private final Set<Tab> waiting = new LinkedHashSet<>();
    private final FrameScheduler.StoppingHook retry = this::retry;
    @Nullable
    private ApplicationRuntime runtime;

    public ServerPanels(Workbench workbench) {
        this.workbench = Objects.requireNonNull(workbench, "workbench");
        workbench.dock().onDidClosePanel.connect(closed -> {
            Tab tab = tabs.get(tabKey(closed.panel()));
            if (tab != null) tab.dispose();
        });
    }

    /** The runtime whose connection it asks through; the process's client runtime unless named. */
    public ServerPanels runtime(ApplicationRuntime runtime) {
        this.runtime = runtime;
        return this;
    }

    /** Lists {@code panel}'s tab type: a saved tab of it restores from now on. */
    public void register(ServerPanel<?> panel) {
        if (panels.putIfAbsent(panel.id(), panel) != null) return;
        workbench.panels().register(DockPanelDescriptor.document(panel.id(), panel.title()), this::contentFor);
    }

    /** Opens {@code panel}'s tab for {@code key}, or brings it forward when it is open. */
    public void open(ServerPanel<?> panel, String key) {
        register(panel);
        workbench.open(DockInput.of(refFor(panel, key)));
    }

    /** Whether the tab for {@code key} shows its state now. */
    public boolean isLive(ServerPanel<?> panel, String key) {
        Tab tab = tabs.get(panel.id() + "#" + key);
        return tab != null && tab.content != null;
    }

    /** Its tab's ref: what a layout saves. */
    public static DockPanelRef refFor(ServerPanel<?> panel, String key) {
        return new DockPanelRef(panel.id()).withState(DockPanelRef.TITLE, panel.title()).withState(KEY, key);
    }

    private static String tabKey(DockPanelRef ref) {
        return ref.typeId() + "#" + ref.state(KEY, "");
    }

    // the dock asks for a tab's content: its state's view once open, the loading view until then
    private UIElement contentFor(DockPanelRef ref) {
        ServerPanel<?> panel = panels.get(ref.typeId());
        Tab tab = tabs.computeIfAbsent(tabKey(ref), k -> new Tab(panel, ref));
        if (tab.content != null) return tab.content;
        tab.ask();
        return LoadingView.cover(panel.kind(), null);
    }

    private ApplicationRuntime runtime() {
        return runtime != null ? runtime : ApplicationRuntime.client();
    }

    private void retry(float delta, Connection self) {
        for (Tab tab : Set.copyOf(waiting)) tab.ask();
        { if (!(!waiting.isEmpty())) self.disconnect(); return; }
    }

    /** One tab: its replica, and the session that fills it. */
    private final class Tab implements ClientSessions.Holder {
        final ServerPanel<?> panel;
        final DockPanelRef ref;
        final Replica<?> replica;
        // the kind's other states (a per-player window), each its own replica
        final Map<StateKey<?>, Replica<?>> others = new LinkedHashMap<>();
        final Executor onTabs, client;
        @Nullable
        UIElement content;
        @Nullable
        Runnable close;
        boolean asking, disposed;

        Tab(ServerPanel<?> panel, DockPanelRef ref) {
            this.panel = panel;
            this.ref = ref;
            ApplicationRuntime here = runtime();
            this.onTabs = work -> {
                if (workbench.document() != null) workbench.document().execute(work);
            };
            this.client = here == null ? Runnable::run : here.clientThread();
            this.replica = Replica.of(panel.state(), onTabs, client);
        }

        void ask() {
            if (asking || disposed) return;
            ApplicationRuntime here = runtime();
            CgProtocolConnection<Object> connection = here == null ? null : ClientSessions.connectionOf(here);
            if (connection == null || connection.isClosed()) {
                waiting.add(this);
                if (workbench.document() != null) workbench.document().scheduler().everyIfAbsent(workbench, retry);
                return;
            }
            waiting.remove(this);
            asking = true;
            String key = ref.state(KEY, "");
            here.clientThread().execute(() -> ClientSessions.of(connection).runtime(here).ask(panel.kind(), key, this));
        }

        @Override
        @SuppressWarnings("unchecked")
        public <S> Replica<S> state(StateKey<S> key) {
            if (key.equals(panel.state())) return (Replica<S>) replica;
            return (Replica<S>) others.computeIfAbsent(key, k -> Replica.of(key, onTabs, client));
        }

        @Override
        public void opened(Runnable close) {
            onTabs(() -> {
                this.close = close;
                asking = false;
                if (disposed) {
                    close.run();
                    return;
                }
                content = build(panel);
                workbench.dock().rebuildPanel(ref);
            });
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private UIElement build(ServerPanel p) {
            return (UIElement) p.content().apply(replica);
        }

        @Override
        public void closed(CloseReason reason, String detail) {
            onTabs(() -> {
                asking = false;
                close = null;
                replica.unbind();
                for (Replica<?> other : others.values()) other.unbind();
                if (disposed) return;
                if (reason == CloseReason.CONNECTION_LOST) {
                    // KEPT, LOADING: the next connection is asked for it again by its key
                    content = null;
                    workbench.dock().rebuildPanel(ref);
                    return;
                }
                CrystalGuiCore.LOGGER.info("[cgui] the server closed <{}> '{}' ({} {}): its tab goes", panel.id(),
                        ref.state(KEY, ""), reason, detail);
                dispose();
                workbench.dock().removePanel(ref);
            });
        }

        void dispose() {
            if (disposed) return;
            disposed = true;
            tabs.remove(tabKey(ref));
            waiting.remove(this);
            Runnable c = close;
            close = null;
            if (c != null) c.run();
        }

        private void onTabs(Runnable work) {
            if (workbench.document() != null) workbench.document().execute(work);
            else work.run();
        }
    }
}
