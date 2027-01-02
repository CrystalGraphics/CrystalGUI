package com.crystalgui.app.inspector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.crystalgraphics.input.CgInputRouter;
import com.crystalgui.widget.control.Button;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.state.Replica;
import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.core.collection.tree.TreeDataSource;
import com.crystalgui.widget.collection.tree.TreeRenderer;
import com.crystalgui.core.collection.tree.TreeRow;
import com.crystalgui.widget.collection.tree.TreeView;
import com.crystalgui.widget.text.UIText;

/**
 * The inspector's one page: a tree of applications, their replicas, and under each its fields, counts and requests,
 * refreshed once a second while it is on screen. Rows are recycled; what is open stays open across a refresh.
 */
final class InspectorView extends UIElement {

    private static final float PERIOD = 1f;

    /** One row: its id is its place in the tree, so a refresh keeps it open; its text is what it shows now. */
    static final class Node {
        final String id;
        final String text;
        final List<Node> children = new ArrayList<>();

        Node(String id, String text) {
            this.id = id;
            this.text = text;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Node n && n.id.equals(id);
        }

        @Override
        public int hashCode() {
            return id.hashCode();
        }
    }

    private final AppContext app;
    private final Map<String, Long> bytes = new HashMap<>();
    private final List<Node> roots = new ArrayList<>();
    private final Set<String> seen = new HashSet<>();
    final TreeView<Node> tree;
    /** When the last snapshot was taken, on the document's clock, for the rates it shows. */
    private double shownAt;

    InspectorView(AppContext app) {
        this.app = app;
        addClass("app-inspector");
        tree = new TreeView<>(new TreeDataSource<>() {
            @Override public List<Node> roots() { return roots; }
            @Override public List<Node> children(Node parent) { return parent.children; }
            @Override public boolean hasChildren(Node item) { return !item.children.isEmpty(); }
        });
        tree.setRenderer(new TreeRenderer<>() {
            @Override
            public UIElement createTemplate() {
                return new UIText("");
            }

            @Override
            public void bind(Node item, TreeRow<Node> row, int index, UIElement template) {
                ((UIText) template).setText(item.text);
            }
        });
        tree.addClass("app-inspector-tree");
        UIText picked = new UIText("");
        picked.addClass("app-inspector-picked");
        Button pick = new Button("Pick a screen");
        pick.addClass("app-inspector-pick");
        // What the next click reaches, on the desktop or a panel in the world, without clicking it
        pick.attachListener(() -> {
            picked.setText("Click on anything");
            CgInputRouter.host().pickNext(chain -> {
                UIDocument document = document();
                if (document != null) {
                    document.execute(() -> picked.setText(chain.isEmpty() ? "Nothing there" : String.join("  >  ", chain)));
                }
            });
        });
        append(pick);
        append(picked);
        append(tree);
        // RECENT REQUESTS ARE KEPT ONLY WHILE THIS IS UP; the counts are kept always
        whileConnected(() -> {
            Disposable open = Replica.inspecting();
            UIDocument document = document();
            if (document == null) return open::dispose;
            // On its first frame, then every PERIOD
            shownAt = UIDocument.timeOf(this) - PERIOD;
            document.scheduler().nextFrame(this, this::refresh);
            Connection every = document.scheduler().repeat(this, PERIOD, this::refresh);
            return () -> {
                every.disconnect();
                open.dispose();
            };
        });
    }

    private void refresh() {
        double now = UIDocument.timeOf(this);
        float seconds = (float) (now - shownAt);
        shownAt = now;
        show(AppInspector.snapshot(app.runtime(), bytes, seconds));
    }

    /** The tree for {@code apps}; what appears for the first time opens, so a new application shows its state at once. */
    void show(List<AppInspector.App> apps) {
        roots.clear();
        List<Node> opened = new ArrayList<>();
        if (apps.isEmpty()) roots.add(new Node("none", "No application is running."));
        for (AppInspector.App each : apps) {
            Node application = new Node(each.kind(), each.kind());
            roots.add(application);
            if (seen.add(application.id)) opened.add(application);
            if (each.states().isEmpty()) application.children.add(new Node(each.kind() + "/none", "no server state"));
            for (AppInspector.State state : each.states()) {
                Replica.Inspection now = state.now();
                String at = each.kind() + "/" + now.key();
                Node replica = new Node(at, now.key() + " (" + now.type() + ")" + (now.present() ? "" : ", not arrived")
                        + ", " + now.bound() + " bound, " + state.bytesPerSecond() + " B/s");
                application.children.add(replica);
                if (seen.add(at)) opened.add(replica);
                for (Map.Entry<String, Object> field : now.fields().entrySet()) {
                    replica.children.add(new Node(at + "/" + field.getKey(), field.getKey() + " = " + field.getValue()));
                }
                replica.children.add(new Node(at + "/#counts", "sent " + now.sent() + ", asked " + now.asked() + ", refused "
                        + now.refused() + ", edits " + now.edits() + " (" + now.editsRefused() + " refused)"));
                for (Replica.Counted c : now.declared()) {
                    if (c.refused() + c.malformed() == 0) continue;
                    replica.children.add(new Node(at + "/#dropped/" + c.name(), c.name() + ": the server refused " + c.refused()
                            + " (" + c.dropped() + " dropped), " + c.malformed() + " malformed"));
                }
                List<Replica.Request> recent = now.recent();
                for (int i = 0; i < recent.size(); i++) {
                    Replica.Request r = recent.get(i);
                    replica.children.add(new Node(at + "/#request/" + r.atMillis() + "/" + i, r.name() + ": " + r.outcome()));
                }
            }
        }
        for (Node open : opened) tree.setExpanded(open, true);
        tree.refresh();
    }
}
