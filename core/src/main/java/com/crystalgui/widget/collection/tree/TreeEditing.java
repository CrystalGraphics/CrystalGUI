package com.crystalgui.widget.collection.tree;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.crystalgui.core.collection.tree.TreeRow;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.core.data.ClipboardActions;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.widget.collection.list.RowEditing;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.overlay.ContextMenu;

/**
 * <b>A tree whose items the user edits</b> — drag to move or copy, cut, copy, paste, duplicate, rename and
 * delete, over the whole selection, from keys, the Edit menu and a context menu. What the Project panel does
 * to files, for any tree.
 *
 * <pre>{@code
 * editing = new TreeEditing<>(tree, this::itemForRow, tree::refresh);
 * editing.setModel(new NodeModel());                              // performs the verbs; see TreeEditModel
 * editing.attachContextMenu(Commands.process(), () -> ContextMenu.of(NODE_MENU));
 * TreeEditing.contributeMenu(Commands.process(), NODE_MENU); // once: its six rows in that menu
 *
 * // the renderer
 * public UIElement createTemplate() { ... editing.installRow(row, icon, label, field); ... }
 * public void bind(Node item, TreeRow<Node> row, int i, UIElement template) {
 *     editing.bindRow(template, label, field, item);
 * }
 * }</pre>
 *
 * <ul>
 *   <li>Keys are bound on the tree's own keymap, so they are live only while the tree has focus: Mod+X, Mod+C,
 *       Mod+V, Mod+D, F2, Delete. {@link TreeEditCommands} holds the commands.</li>
 *   <li>Every verb acts on the selection, outermost items only, in tree order. With no model set every verb is
 *       disabled.</li>
 *   <li>A cut is performed at paste; until then its rows carry {@link #CUT_STATE}.</li>
 *   <li>Cut and Copy go to {@link UiClipboard}, so they paste into any tree of the same
 *       {@link TreeEditModel#clipboardKind}, their text into anything, and the model may add more.</li>
 *   <li>A row drag shows the row's icon and label as its ghost, drawn by the host.</li>
 * </ul>
 */
public final class TreeEditing<T> {

    /** The editing of the tree a command was invoked from. Answered by the tree itself. */
    @SuppressWarnings("rawtypes")
    public static final DataKey<TreeEditing> KEY = DataKey.create("treeEditing", TreeEditing.class);

    /** On a row whose item a cut is holding. */
    public static final String CUT_STATE = "cut";

    private final TreeView<T> tree;

    private final Function<UIElement, T> itemForRow;

    private final Runnable rebuild;

    private final RowEditing<T> rows;

    private final TreeDragAndDrop<T> dragAndDrop;

    @Nullable
    private TreeEditModel<T> model;

    /**
     * @param itemForRow the item a realised row element shows now, or null
     * @param rebuild    rebinds the visible rows; deferred where an edit can begin from a handler on a row
     */
    public TreeEditing(TreeView<T> tree, Function<UIElement, T> itemForRow, Runnable rebuild) {
        this.tree = Objects.requireNonNull(tree, "tree");
        this.itemForRow = Objects.requireNonNull(itemForRow, "itemForRow");
        this.rebuild = Objects.requireNonNull(rebuild, "rebuild");
        this.rows = new RowEditing<>(tree, itemForRow, rebuild);
        this.dragAndDrop = new TreeDragAndDrop<>(this);
        TreeEditCommands.register();
        TreeEditCommands.bindKeys(tree.keymap());
        tree.putData(KEY, this);
        tree.setClipboardActions(clipboardActions);
        dragAndDrop.installDropTarget();
    }

    /** Sets what performs the verbs; null disables them. */
    public TreeEditing<T> setModel(@Nullable TreeEditModel<T> model) {
        this.model = model;
        return this;
    }

    @Nullable
    public TreeEditModel<T> model() {
        return model;
    }

    public TreeView<T> tree() {
        return tree;
    }

    /** The in-row field rename runs through — also what a consumer names a new entry with. */
    public RowEditing<T> rows() {
        return rows;
    }

    // ── The selection ────────────────────────────────────────────────────────────────────────────

    /** The selected items in tree order, without any that sit inside another selected item. */
    public List<T> selection() {
        return outermost(tree.selectedItems());
    }

    private List<T> outermost(List<T> items) {
        TreeEditModel<T> m = model;
        if (m == null || items.size() < 2) return items;
        Set<T> all = Collections.newSetFromMap(new IdentityHashMap<>());
        all.addAll(items);
        List<T> kept = new ArrayList<>(items.size());
        for (T item : items) {
            boolean inside = false;
            for (T at = m.parentOf(item); at != null && !inside; at = m.parentOf(at)) inside = all.contains(at);
            if (!inside) kept.add(item);
        }
        return kept;
    }

    private boolean allEditable(List<T> items) {
        TreeEditModel<T> m = model;
        if (m == null || items.isEmpty()) return false;
        for (T item : items) {
            if (!m.canEdit(item)) return false;
        }
        return true;
    }

    // ── The verbs ────────────────────────────────────────────────────────────────────────────────

    /** What a cut or copy of a tree puts on the clipboard for trees of the same kind. */
    private record Held(Object kind, List<?> items, boolean cut) {
    }

    public boolean canCut() {
        return allEditable(selection());
    }

    /** Holds the selection to be moved by the next paste, and dims its rows. */
    public void cut() {
        put(true);
    }

    public boolean canCopy() {
        return allEditable(selection());
    }

    public void copy() {
        put(false);
    }

    private void put(boolean cut) {
        TreeEditModel<T> m = model;
        List<T> selected = selection();
        if (m == null || !allEditable(selected)) return;
        Held held = new Held(m.clipboardKind(), List.copyOf(selected), cut);
        String text = m.clipboardText(selected);
        UiClipboard.process().put(TransferData.of(held, text));
        // Added only while the clipboard is still this copy: the model may take a while
        m.copiedOut(selected, form -> UiClipboard.process().read(Held.class).then(now -> {
            if (now == held) UiClipboard.process().put(TransferData.of(held, text, form));
        }));
        rebuild.run();
    }

    /** Null unless {@code held} is this kind of tree's. */
    @SuppressWarnings("unchecked")
    @Nullable
    private List<T> itemsOf(@Nullable Held held) {
        TreeEditModel<T> m = model;
        return m == null || held == null || !held.kind().equals(m.clipboardKind()) ? null : (List<T>) held.items();
    }

    public boolean canPaste() {
        TreeEditModel<T> m = model;
        if (m == null) return false;
        TreeEditModel.Target<T> target = m.pasteTarget(selection());
        if (target == null) return false;
        List<T> held = itemsOf(UiClipboard.process().peek(Held.class));
        return held != null && m.canDrop(held, target.parent())
                || m.takesForeign() && m.canDrop(List.of(), target.parent());
    }

    /** Moves what a cut holds, or copies what a copy holds, to where the selection says. */
    public void paste() {
        TreeEditModel<T> m = model;
        if (!canPaste() || m == null) return;
        TreeEditModel.Target<T> target = m.pasteTarget(selection());
        UiClipboard.process().pasteOr(tree, () -> UiClipboard.process().read(Held.class).then(held -> {
            List<T> items = itemsOf(held);
            if (items == null) {
                if (m.takesForeign()) m.pasteForeign(target);
                return;
            }
            if (!m.canDrop(items, target.parent())) return;
            if (held.cut()) {
                UiClipboard.process().discard(held);
                m.move(items, target);
            } else {
                m.copy(items, target);
            }
            rebuild.run();
        }));
    }

    public boolean canDuplicate() {
        TreeEditModel<T> m = model;
        List<T> selected = selection();
        return m != null && allEditable(selected) && m.canDuplicate(selected)
                && m.parentOf(selected.get(selected.size() - 1)) != null;
    }

    /** Copies of the selection, just after its last item in that item's parent. */
    public void duplicate() {
        TreeEditModel<T> m = model;
        if (!canDuplicate() || m == null) return;
        List<T> selected = selection();
        T last = selected.get(selected.size() - 1);
        T parent = m.parentOf(last);
        int index = m.indexOf(last);
        m.copy(selected, new TreeEditModel.Target<>(parent, index < 0 ? -1 : index + 1));
    }

    public boolean canDelete() {
        return allEditable(selection());
    }

    public void delete() {
        TreeEditModel<T> m = model;
        List<T> selected = selection();
        if (m == null || !allEditable(selected)) return;
        m.delete(selected);
    }

    public boolean canRename() {
        List<T> selected = selection();
        return !rows.isEditing() && selected.size() == 1 && allEditable(selected);
    }

    /** Opens the selected item's name for editing in its row. */
    public void renameSelected() {
        if (!canRename()) return;
        rename(selection().get(0));
    }

    /** Opens {@code item}'s name for editing in its row, unless the model {@linkplain TreeEditModel#askName asks}. */
    public void rename(T item) {
        TreeEditModel<T> m = model;
        if (m == null || !m.canEdit(item) || m.askName(item)) return;
        String name = m.nameOf(item);
        RowEditing.Edit<T> edit = RowEditing.Edit.of(item, name, typed -> m.rename(item, typed))
                .accepting(typed -> m.acceptsName(item, typed))
                .conflicting(m.noun(), typed -> m.freeNameFor(item, typed));
        // SCROLLED TO FIRST: an edit on a row nobody can see has no visible subject.
        List<TreeRow<T>> visible = tree.visibleRows();
        for (int i = 0; i < visible.size(); i++) {
            if (Objects.equals(visible.get(i).item(), item)) {
                tree.scrollToIndex(i);
                break;
            }
        }
        int stemEnd = m.renameSelectionEnd(item, name);
        rows.begin(stemEnd > 0 ? edit.selecting(0, stemEnd) : edit);
    }

    /** Cut, Copy and Paste for the Edit menu, which asks the focused element rather than naming a tree. */
    public ClipboardActions clipboardActions() {
        return clipboardActions;
    }

    private final ClipboardActions clipboardActions = new ClipboardActions() {
        @Override
        public boolean canCut() {
            return TreeEditing.this.canCut();
        }

        @Override
        public void cut() {
            TreeEditing.this.cut();
        }

        @Override
        public boolean canCopy() {
            return TreeEditing.this.canCopy();
        }

        @Override
        public void copy() {
            TreeEditing.this.copy();
        }

        @Override
        public boolean canPaste() {
            return TreeEditing.this.canPaste();
        }

        @Override
        public void paste() {
            TreeEditing.this.paste();
        }
    };

    // ── Rows ─────────────────────────────────────────────────────────────────────────────────────

    /**
     * Wires a row once, from {@code createTemplate}: its drag, whose ghost is a live copy of {@code icon} (null for
     * none) and {@code label}, and its rename field.
     */
    public void installRow(UIElement row, @Nullable UIElement icon, UIElement label, TextField field) {
        rows.installEditor(row, field);
        dragAndDrop.installRow(row, icon, label, field);
    }

    /** Puts a row's state in line with {@code item}, from every {@code bind}: the rename field, and the cut mark. */
    public void bindRow(UIElement row, UIElement label, TextField field, T item) {
        rows.apply(row, label, field, item);
        Held held = UiClipboard.process().peek(Held.class);
        List<T> items = itemsOf(held);
        boolean cut = items != null && held.cut() && items.contains(item);
        if (cut != row.hasState(CUT_STATE)) {
            row.setState(CUT_STATE, cut);
        }
    }

    /** The item a realised row element shows now, or null. */
    @Nullable
    T itemForRow(UIElement row) {
        return itemForRow.apply(row);
    }

    /** The realised row element {@code hit} is inside, or null. */
    @Nullable
    UIElement rowElementFor(@Nullable UIElement hit) {
        for (UIElement at = hit; at != null; at = at.parentElement()) {
            if (tree.indexOfRowElement(at) >= 0 && tree.indexOfRowElement(at.parentElement()) < 0) return at;
        }
        return null;
    }

    // ── Menus ────────────────────────────────────────────────────────────────────────────────────

    /**
     * Opens {@code menu} on a right-click over the tree, making the clicked row the subject: a row outside the
     * selection becomes the selection, and one inside it keeps it, as Windows Explorer does.
     */
    public void attachContextMenu(Commands registry, Supplier<ContextMenu> menu) {
        tree.suppressDefaultContextMenu();
        ContextMenu.attach(tree, registry, element -> {
            int index = tree.indexOfRowElement(element);
            if (index >= 0 && !tree.getSelectedIndices().contains(index)) tree.select(index);
            return menu.get();
        });
    }

    /** Puts Cut, Copy, Paste and Duplicate, then Rename and Delete, into {@code menu}. Once per menu. */
    public static Disposable contributeMenu(Commands registry, MenuId menu) {
        return TreeEditCommands.contributeTo(registry, menu);
    }
}
