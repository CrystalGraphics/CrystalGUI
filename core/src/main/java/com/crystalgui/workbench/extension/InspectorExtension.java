package com.crystalgui.workbench.extension;

import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.core.signal.ConnectionGroup;
import com.crystalgui.document.DocumentEditor;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.widget.config.inspector.Inspector;
import com.crystalgui.widget.config.inspector.InspectorSubject;
import com.crystalgui.workbench.WorkbenchContext;
import com.crystalgui.workbench.editor.EditorService;
import com.crystalgui.workbench.region.DockRegion;
import com.crystalgui.workbench.toolwindow.ToolWindowKind;

/**
 * The <b>Inspector</b> panel - a properties view of whatever currently has focus.
 *
 * <p>Enable it by naming {@link #ID} in an application's manifest. It registers the tool window and
 * keeps its subject in step with the focus owner, the active dock panel and the open document.</p>
 *
 * <h3>It knows about no particular type, which is the point</h3>
 *
 * <p>The subject is the focus owner, and {@link Inspector} resolves that itself - latching it, ignoring
 * focus that lands inside the panel, and keeping the last describable one. A package makes something
 * inspectable by registering an {@code InspectorSection}, which is asked whether it applies to the
 * current {@code DataContext}. Nothing here knows what a shader graph is.</p>
 */
public final class InspectorExtension implements WorkbenchExtension {

    public static final String ID = "crystalgui:inspector";

    /** Matches what a session record and a stripe button call it. */
    public static final String TYPE = "inspector";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Disposable activate(WorkbenchContext workbench) {
        // BUILT EAGERLY: the dock caches a panel factory's result permanently, so returning a
        // placeholder while waiting for something hands back the placeholder for the rest of the
        // session.
        Inspector inspector = new Inspector();
        inspector.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        inspector.emptyState().setHeading("To inspect an object:").setLines(
                "— Select an element on a canvas, as in a .cgui file",
                "— Select a node in a graph, as in a .shadergraph file");
        ConnectionGroup lifetime = new ConnectionGroup();

        // ONE DECLARATION, which is the whole of what this says about the panel: where it goes, what
        // builds it, and that it is open on a fresh workspace.
        Disposable panel = workbench.registerToolWindow(
                ToolWindowKind.of(TYPE, "Inspector")
                        .icon("crystalgui:elements/configurator")
                        .region(DockRegion.AUXILIARY)
                        .view(inspector)
                        .openByDefault());

        // A SEED, NOT THE POLICY. The workbench states what it just put in front so a restored tab has a
        // subject before anything has been focused; focus supersedes it the moment there is one.
        lifetime.add(workbench.dock().onDidChangeActivePanel.connect(active -> seed(workbench, inspector)));
        // AND WHEN A DOCUMENT LANDS. The active PANEL is announced as soon as the dock has built its
        // tree, which can be before the document behind it exists -- a restored tab's content arrives
        // over the network some frames later. Following only the panel leaves the inspector empty at
        // startup until something else moves, which is exactly what "I have to click something first" is.
        lifetime.add(workbench.onDidOpenDocument().connect(path -> seed(workbench, inspector)));
        // AND ON ANY ANNOUNCED CHANGE -- "what is being looked at has moved", which is what a selection
        // produces. Said in the document the inspector is in, so heard while it is in one.
        lifetime.add(inspector.whileConnected(() ->
                InspectorSubject.of(inspector.document()).onDidChange.connect(() -> seed(workbench, inspector))));

        return () -> {
            lifetime.disconnectAll();
            panel.dispose();
        };
    }

    private static void seed(WorkbenchContext workbench, Inspector inspector) {
        EditorService.Tab active = workbench.editors().active();
        DocumentEditor view = active == null ? null : active.editor();
        if (DIAGNOSE) {
            com.crystalgui.core.CrystalGuiCore.LOGGER.info("[inspector] seed active={} view={}",
                    active, view == null ? null : view.view());
        }
        if (view != null) inspector.inspect(view.view());
    }

    /** {@code -Dcrystalgui.builder.diagnose=true} — every moment the panel is re-pointed. */
    private static final boolean DIAGNOSE = Boolean.getBoolean("crystalgui.builder.diagnose");
}
