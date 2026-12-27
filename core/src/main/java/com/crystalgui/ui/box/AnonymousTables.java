package com.crystalgui.ui.box;

import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.table.TableDisplay;
import dev.vfyjxf.taffy.style.TableStyle;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import dev.vfyjxf.taffy.style.TaffyStyle;
import dev.vfyjxf.taffy.tree.NodeId;
import dev.vfyjxf.taffy.tree.TaffyTree;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The table CSS supplies round rows and cells that are in none, on the web's layout: a page that writes
 * {@code table { display: block; overflow: auto }}, as GitHub's does, still lays its rows out as a table.
 *
 * <p>Each run of such children is under one layout node, which has no box: its place is added to theirs.</p>
 */
final class AnonymousTables {

    /** One of them, and what is in it. */
    record Held(NodeId node, List<Box> parts) {
    }

    private static final NodeId[] NONE = new NodeId[0];

    private AnonymousTables() {
    }

    private static boolean loose(Box child) {
        return switch (TableLayout.roleOf(child)) {
            case ROW, ROW_GROUP, HEADER_GROUP, FOOTER_GROUP, CELL, CAPTION, COLUMN -> true;
            default -> false;
        };
    }

    private static boolean wraps(Box box) {
        ComputedStyle style = box.node.computedStyle();
        if (!style.webDefaults() || style.get(LayoutProperties.DISPLAY) != TaffyDisplay.BLOCK) return false;
        TableDisplay role = TableLayout.roleOf(box);
        return role == TableDisplay.NONE || role == TableDisplay.CELL || role == TableDisplay.CAPTION;
    }

    /** {@code wanted}, which are to be {@code box}'s children, with each run of loose table parts under a node of its own. */
    static NodeId[] wrap(TaffyTree taffy, Box box, List<Box> under, NodeId[] wanted) {
        Map<NodeId, Box> parts = null;
        if (wraps(box)) {
            for (Box child : under) {
                if (!loose(child)) continue;
                if (parts == null) parts = new IdentityHashMap<>();
                parts.put(child.taffyId, child);
            }
        }
        if (parts == null) {
            drop(taffy, box);
            return wanted;
        }
        List<List<Box>> groups = new ArrayList<>();
        List<Object> out = new ArrayList<>();
        List<Box> open = null;
        for (NodeId id : wanted) {
            Box part = parts.get(id);
            if (part == null) {
                open = null;
                out.add(id);
                continue;
            }
            if (open == null) {
                open = new ArrayList<>();
                groups.add(open);
                out.add(open);
            }
            open.add(part);
        }
        List<Held> old = box.anonymousTables == null ? List.of() : box.anonymousTables;
        boolean same = old.size() == groups.size();
        for (int i = 0; same && i < groups.size(); i++) same = old.get(i).parts().equals(groups.get(i));
        List<Held> tables = old;
        if (!same) {
            // Emptied first: the engine nulls the parent of every child a node gives up, wherever it has since gone
            taffy.setChildren(box.taffyId, NONE);
            for (Held each : old) taffy.setChildren(each.node(), NONE);
            tables = new ArrayList<>(groups.size());
            for (int i = 0; i < groups.size(); i++) {
                NodeId node = i < old.size() ? old.get(i).node() : taffy.newLeaf(new TaffyStyle());
                NodeId[] ids = new NodeId[groups.get(i).size()];
                for (int j = 0; j < ids.length; j++) ids[j] = groups.get(i).get(j).taffyId;
                taffy.setChildren(node, ids);
                tables.add(new Held(node, groups.get(i)));
                for (Box part : groups.get(i)) part.read = false;
            }
            for (int i = groups.size(); i < old.size(); i++) taffy.remove(old.get(i).node());
            box.anonymousTables = tables;
        }
        TableStyle table = TableLayout.web(box.node.computedStyle(), TableDisplay.TABLE);
        NodeId[] ids = new NodeId[out.size()];
        for (int i = 0, t = 0; i < ids.length; i++) {
            if (out.get(i) instanceof NodeId id) {
                ids[i] = id;
                continue;
            }
            ids[i] = tables.get(t++).node();
            if (table.equals(taffy.getStyle(ids[i]).table)) continue;
            TaffyStyle style = new TaffyStyle();
            style.display = TaffyDisplay.BLOCK;
            style.webLayout = true;
            style.table = table;
            style.itemIsTable = true;
            taffy.setStyle(ids[i], style);
        }
        return ids;
    }

    static void drop(TaffyTree taffy, Box box) {
        if (box.anonymousTables == null) return;
        for (Held each : box.anonymousTables) {
            taffy.setChildren(each.node(), NONE);
            taffy.remove(each.node());
        }
        box.anonymousTables = null;
    }

    /** The node {@code box} is under and has no box for, or null for one that is its host's own. */
    @Nullable
    static NodeId around(Box box) {
        Box host = box.naturalHost;
        if (host == null || host.anonymousTables == null) return null;
        for (Held each : host.anonymousTables) if (each.parts().contains(box)) return each.node();
        return null;
    }

    /** Where one is laid out anew, what is in it is read again: its place is part of theirs. */
    static void moved(TaffyTree taffy, Box box) {
        if (box.anonymousTables == null) return;
        for (Held each : box.anonymousTables) {
            if (taffy.hasNewLayout(each.node())) for (Box part : each.parts()) part.read = false;
        }
    }
}
