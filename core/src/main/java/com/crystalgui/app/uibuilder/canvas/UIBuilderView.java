package com.crystalgui.app.uibuilder.canvas;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.app.uibuilder.BuilderCommands;
import com.crystalgui.app.uibuilder.BuilderOverlaysExtension;
import com.crystalgui.app.uibuilder.BuilderSelection;
import com.crystalgui.app.uibuilder.canvas.transform.FreeTransformTool;
import com.crystalgui.app.uibuilder.canvas.transform.TransformBox;
import com.crystalgui.app.uibuilder.canvas.transform.TransformOptionsBar;
import com.crystalgui.app.uibuilder.document.BuilderEdit;
import com.crystalgui.app.uibuilder.document.UiBuilderDocument;
import com.crystalgui.app.uibuilder.insert.BuilderInsert;
import com.crystalgui.app.uibuilder.style.SheetDocuments;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.data.DataContext;
import com.crystalgui.core.data.DataKey;
import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgui.core.undo.CompositeEdit;
import com.crystalgui.core.undo.Edit;
import com.crystalgui.document.DocumentEditor;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.layout.ContextToolbar;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.widget.surface.mode.SelectExtension;
import com.crystalgui.widget.surface.mode.ToolKind;

/**
 * One pane onto a {@code .cgui}: an artboard on a pan-and-zoom surface, holding this pane's copy of the document's
 * tree. Two panes onto one file edit one document — one tree, one history — each with its own camera, selection and
 * laid-out copy. @see ShownTree
 *
 * <p>What a tab shows. Built by the document kind, one per open document; the surface underneath is the
 * shared editing engine, so selection, marquee and the tool stack are the same ones the shader graph
 * runs on.</p>
 *
 * <pre>{@code
 * DocumentKind.of("cgui.file", "UI Document")
 *         .model((resource, bytes) -> new UiBuilderDocument(bytes, resource.toString()))
 *         .editor(document -> new UIBuilderView((UiBuilderDocument) document.model()));
 * }</pre>
 *
 * <p>The tree on the artboard is the document's own, laid out by the ordinary engine at the artboard's
 * size — so what is on screen is what a player gets, not a picture of it.</p>
 */
public final class UIBuilderView implements DocumentEditor {

    /** This builder, for a command that acts on one. */
    public static final DataKey<UIBuilderView> UI_BUILDER =
            DataKey.create("uiBuilder", UIBuilderView.class);

    /** The tree being edited. */
    public static final DataKey<UiBuilderDocument> UI_DOCUMENT =
            DataKey.create("uiBuilder.document", UiBuilderDocument.class);

    /** What is pointed at — nodes, and optionally a rule or a token. @see BuilderSelection */
    public static final DataKey<BuilderSelection> BUILDER_SELECTION =
            DataKey.create("uiBuilder.selection", BuilderSelection.class);

    private static final String ZOOM = "zoom";
    private static final String PAN_X = "panX";
    private static final String PAN_Y = "panY";

    private static final String PRESET = "preset";
    private static final String SCALE = "uiScale";

    private final UiBuilderDocument document;
    private final ShownTree shownTree;
    private final SheetDocuments sheets;
    private final Artboard artboard;
    private final BuilderSurface surface;
    private final BuilderToolbar toolbar;
    private final ResizeHandles handles;

    private final TransformBox transformBox;

    private final TransformOptionsBar options;
    private final ContextToolbar contextBar;
    private final MoveOutOfFlow moveGesture;

    /** @see ReorderInFlow */
    private final ReorderInFlow reorderGesture;
    private final TextEditGesture textEditing;
    private final BuilderPane pane;
    private final BuilderInsert insert;

    public UIBuilderView(UiBuilderDocument document) {
        this(document, null, null);
    }

    /** @param store the UI builder's extension store, where the Insert menu keeps recent picks; null for none */
    public UIBuilderView(UiBuilderDocument document, @Nullable CgConfigStorage store) {
        this(document, store, null);
    }

    /**
     * @param store  the UI builder's extension store, where the Insert menu keeps recent picks; null for none
     * @param sheets where the document's stylesheets come from — null for none, which leaves the canvas
     *               styled by the engine's own sheet alone
     */
    public UIBuilderView(UiBuilderDocument document, @Nullable CgConfigStorage store,
                         @Nullable SheetDocuments sheets) {
        this.document = document;
        this.sheets = sheets != null ? sheets : new SheetDocuments(null, null);
        this.shownTree = new ShownTree(document);
        this.artboard = new Artboard(document, shownTree.root());
        this.surface = new BuilderSurface(document, artboard, shownTree,
                List.of(SelectExtension.ID, BuilderOverlaysExtension.ID));
        surface.ownedBy(this);
        surface.surface().place(artboard, 0f, 0f);
        this.toolbar = new BuilderToolbar(new BuilderToolbar.BuilderSurfaceHost() {
            @Override
            public Artboard artboard() {
                return artboard;
            }

            @Override
            public boolean isDesignMode() {
                return surface.isDesignMode();
            }

            @Override
            public void setDesignMode(boolean design) {
                surface.setDesignMode(design);
            }
        });
        // UNDER THE HANDLES, so a guide through a corner never covers the dot on it.
        surface.surface().addOverlay(surface.smartGuides());
        surface.surface().addOverlay(surface.dropIndicator());
        this.handles = new ResizeHandles(surface, document);
        // DIRECTLY, not through OverlayLayer: that path sets `hit-test: false` on whatever it mounts,
        // which is right for something that only draws and fatal for eight handles that have to take a
        // press. They are not a toggle in any editor either, so nothing is lost by not being a kind.
        surface.surface().addOverlay(handles);
        this.moveGesture = new MoveOutOfFlow(surface, document);
        surface.surface().addOverlay(moveGesture);
        surface.movesWith(moveGesture);
        this.reorderGesture = new ReorderInFlow(surface, document);
        surface.surface().addOverlay(reorderGesture);
        surface.reordersWith(reorderGesture);
        this.textEditing = new TextEditGesture(surface, document);
        surface.surface().addOverlay(textEditing);
        // A LIBRARY CARD DROPPED ON THE PLANE, which a hit in design mode always reaches: the artboard takes none.
        new NewNodeDrop(surface).installOn(surface);
        this.insert = new BuilderInsert(surface, store);
        surface.registerInsertSource(insert);
        // FREE TRANSFORM (L4.5a). Mounted directly like the handles rather than as an overlay kind: it
        // is a live gesture, not a view a designer turns on, and it draws nothing at all while down.
        this.transformBox = new TransformBox(surface, document);
        surface.surface().addOverlay(transformBox);
        this.options = new TransformOptionsBar(transformBox);
        // NO ICON: nothing reads one yet (the tool strip is L9.7), and naming a file that is not there
        // is a claim the build cannot check.
        surface.registerTool(ToolKind.of(FreeTransformTool.ID, "Free Transform")
                .tool(context -> new FreeTransformTool(context, transformBox, options)));
        // DESIGN-TIME CHROME, so it goes with the mode. The overlays registered as kinds are hidden by
        // BuilderOverlaysExtension; the handles are mounted directly and would otherwise stay on screen
        // over a UI that is being used.
        surface.onDidChangeDesignMode.connect(design -> {
            handles.setDisplayed(Boolean.TRUE.equals(design) && handles.target() != null);
            if (!Boolean.TRUE.equals(design)) {
                textEditing.cancel();
                // CANCEL, not commit: leaving design mode is not an intent to keep a half-made
                // transform, and the preview would otherwise sit over a UI being used.
                if (transformBox.isActive()) surface.modes().use(TreeSelectTool.ID);
                transformBox.cancel();
            }
        });
        // RIGHT-CLICK ON THE CANVAS. Attached to the plane rather than to each element: a node on the
        // artboard is the document's, not a widget of ours to hang listeners on, and in design mode it
        // does not take hits at all -- so the element the event carries is the artboard however precisely
        // the pointer is aimed. What was actually pointed at is the PICKER'S answer.
        // ON THE CAPTURE PHASE. What is on the artboard is a document being edited rather than widgets
        // being used, but a Button drawn there still consumes a press -- so listening after it meant the
        // menu opened over blank page and over nothing else.
        ContextMenu.attach(surface, Commands.process(), element -> menuFor(pointedAt()), true);
        // ONE ROW, whose page follows the tool: Free Transform's numbers take the toolbar's place rather
        // than pushing the plane down a row.
        this.contextBar = new ContextToolbar(toolbar);
        surface.modes().showOptionsIn(contextBar);
        this.pane = new BuilderPane(contextBar, surface);
        pane.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        // The document's own sheets, once there is a window to put them on. Installing them here would
        // reach a file from a constructor that a server also runs.
        surface.onDidConnect.connect(this::installSheets);
        // THE CANVAS FOLLOWS THE DOCUMENT: on every change, and once a frame for anything that reached the tree
        // without one -- which costs one empty check when nothing did.
        document.onChanged().connect(this::followDocument);
        // AND ON AN UNDO'S STEP, which the document marks as touched only once the step has been taken.
        document.history().onDidStep.connect(step -> followDocument());
        artboard.onConnected(() -> artboard.document().scheduler().every(artboard, delta -> {
            followDocument();
            return;
        }));
        // AND THE SHEETS IT NAMES: the Document tab edits the list, and a sheet added there has to restyle the
        // canvas it is shown beside.
        document.onChanged().connect(() -> {
            if (!installedSheetIds.equals(document.stylesheets())) installSheets();
        });
        // AND SHOW WHAT AN UNDO JUST DID. A reversal you cannot see is indistinguishable from a key that
        // did nothing -- especially on a canvas, where the changed node may be scrolled off or simply
        // one of forty that look alike. Selecting it puts the outline, the handles and the inspector on
        // the thing that moved, which is the whole answer to "what did that undo?".
        document.history().onDidStep.connect(this::selectWhatStepped);
    }

    /**
     * Selects what an undo or redo changed. A gesture that changed several nodes is one step holding several
     * edits — a drop, a duplicate — and selects every node they name that is still in the tree.
     *
     * @see #UIBuilderView the note on the history's step signal
     */
    private void selectWhatStepped(Edit edit) {
        List<UIElement> stepped = new ArrayList<>();
        collectNodes(edit, stepped);
        surface.builderSelection().replaceWith(stepped);
    }

    /**
     * The nodes {@code edit} names, in order, that are still in the document.
     *
     * <p>A REMOVED NODE IS NOT SELECTABLE, and an undone Insert is exactly that. `contains` is the document's
     * own light-tree question, so this asks whether the node is still in the tree at all rather than trusting
     * the edit to have left it there.</p>
     */
    private void collectNodes(Edit edit, List<UIElement> into) {
        if (edit instanceof CompositeEdit composite) {
            for (Edit each : composite.edits()) collectNodes(each, into);
            return;
        }
        UIElement node = edit instanceof BuilderEdit builderEdit ? builderEdit.node() : null;
        if (node == null || into.contains(node)) return;
        if (document.root().contains(node) || node == document.root()) into.add(node);
    }

    /** This pane's copy of the document's tree — where a document node is drawn here. */
    public ShownTree shownTree() {
        return shownTree;
    }

    /**
     * Where the selected node is drawn in the builder {@code context} names, else the node itself — what a panel
     * describing the selection reads a box or a computed style from. The document's own tree has neither; a write
     * through the document resolves a drawn node back to its own. @see UiBuilderDocument#resolve
     */
    @Nullable
    public static UIElement drawnSelection(DataContext context) {
        BuilderSelection selection = context.get(BUILDER_SELECTION);
        UIElement node = selection == null ? null : selection.node();
        UIBuilderView builder = context.get(UI_BUILDER);
        UIElement drawn = builder == null ? null : builder.shownTree.shown(node);
        return drawn != null ? drawn : node;
    }

    public UiBuilderDocument document() {
        return document;
    }

    public Artboard artboard() {
        return artboard;
    }

    /** The engine underneath, for the builder's own extensions. */
    public BuilderSurface surface() {
        return surface;
    }

    /** @see BuilderSelection */
    public BuilderSelection selection() {
        return surface.builderSelection();
    }

    /** Dragging an out-of-flow node, with snapping and its guides. */
    public MoveOutOfFlow moveGesture() {
        return moveGesture;
    }

    /** Dragging an in-flow node to another place in the tree. */
    public ReorderInFlow reorderGesture() {
        return reorderGesture;
    }

    /** In-place text editing — the field that opens over a {@code text} node. */
    public TextEditGesture textEditing() {
        return textEditing;
    }

    /**
     * Opens in-place editing on the selected node.
     *
     * @return whether there was a text node selected to edit
     */
    public boolean editSelectedText() {
        return textEditing.begin(selection().node());
    }

    /** What the pointer is over, which is what a right-click is about. */
    @Nullable
    private UIElement pointedAt() {
        return surface.picking().hovered();
    }

    /**
     * The menu for whatever was right-clicked; for nothing — blank page or plane — <b>null</b>, having opened the
     * Insert menu at the pointer instead, in design mode.
     *
     * <p>The commands resolve from the SELECTION, so a menu offered over empty plane describes an element
     * somewhere else entirely — you would be acting on something you cannot see from where you clicked.
     * Right-click therefore acts on what is under the pointer, and selects it first when it is not
     * already selected: the rule every file manager, Figma and Photoshop use.</p>
     *
     * <p><b>Already selected means left alone</b>, which is the half that is easy to miss — right-clicking
     * inside a multi-selection to act on all of it must not collapse it to the one row under the
     * pointer.</p>
     */
    @Nullable
    public ContextMenu menuFor(@Nullable UIElement item) {
        // WHAT WAS POINTED AT IS DRAWN; what the menu acts on is the document node it stands for.
        if (item != null && shownTree.isShown(item)) item = shownTree.source(item);
        // BLANK PAGE OR PLANE: nothing to act on, so the one thing to do there is put something there.
        if (item == null || item == document.root()) {
            UIDocument window = surface.document();
            if (window != null && surface.isDesignMode()) {
                insert.openAtPointer(window.input().pointer().x(), window.input().pointer().y());
            }
            return null;
        }
        if (!selection().nodes().contains(item)) selection().selectOnly(item);
        return ContextMenu.builder()
                .item(BuilderCommands.INSERT)
                .separator()
                .item(BuilderCommands.COPY_ATTRIBUTES)
                .item(BuilderCommands.PASTE_ATTRIBUTES)
                .separator()
                .item(BuilderCommands.FREE_TRANSFORM)
                .item(BuilderCommands.CONVERT_TO_SIZE);
    }

    /** The Insert menu's placement and offers. */
    public BuilderInsert insert() {
        return insert;
    }

    /** The numbers behind a Free Transform, for a test. */
    public TransformOptionsBar options() {
        return options;
    }

    /** The Free Transform box, for a test and for the options bar. */
    public TransformBox transformBox() {
        return transformBox;
    }

    public ResizeHandles handles() {
        return handles;
    }

    /** The toolbar above the canvas. */
    public BuilderToolbar toolbar() {
        return toolbar;
    }

    /** The row the toolbar sits in, which a tool's options take over while it is current. */
    public ContextToolbar contextToolbar() {
        return contextBar;
    }

    @Override
    public UIElement view() {
        return pane;
    }

    /**
     * Where you were looking, so reopening a document does not put you back at the origin.
     *
     * <p>The camera and the two viewer settings, and deliberately <b>not</b> the selection: a selection
     * is about the tree and a tree is what the file already carries, so restoring one means holding an
     * id path that may no longer resolve. Zero and 1x are the defaults, so a document that was never
     * moved writes almost nothing.</p>
     */
    @Override
    public <T> void writeViewState(CgStateMap<T> out) {
        out.putFloat(ZOOM, surface.surface().zoom());
        if (surface.surface().panX() != 0f) out.putFloat(PAN_X, surface.surface().panX());
        if (surface.surface().panY() != 0f) out.putFloat(PAN_Y, surface.surface().panY());
        if (artboard.uiScale() != 1f) out.putFloat(SCALE, artboard.uiScale());
        out.putString(PRESET, Math.round(artboard.boardWidth()) + "x"
                + Math.round(artboard.boardHeight()));
    }

    @Override
    public <T> void readViewState(CgStateMap<T> in) {
        if (in.has(ZOOM)) surface.surface().setZoom(in.getFloat(ZOOM, 1f));
        surface.surface().setPan(in.getFloat(PAN_X, 0f), in.getFloat(PAN_Y, 0f));
        if (in.has(SCALE)) artboard.setUiScale(in.getFloat(SCALE, 1f));
        readPreset(in.getString(PRESET, ""));
    }

    /** {@code 800x480} back into a page size; anything else is ignored rather than refused. */
    private void readPreset(String preset) {
        int cross = preset.indexOf('x');
        if (cross <= 0) return;
        try {
            artboard.setSize(Float.parseFloat(preset.substring(0, cross)),
                    Float.parseFloat(preset.substring(cross + 1)));
        } catch (NumberFormatException malformed) {
            // A session record somebody edited, or one from a build that wrote it differently. The
            // camera is a convenience; refusing to open the document over one is not a trade worth making.
        }
    }

    @Override
    public void disposeView() {
        shownTree.close();
        surface.dispose();
        sheets.dispose();
    }

    /**
     * Brings this pane's copy up to date, and on a reopen shows the new one and drops a selection that no longer
     * exists: it holds nodes of the replaced tree, which are in no document, so everything drawn from it would point
     * at nothing.
     */
    private void followDocument() {
        if (!shownTree.sync()) return;
        artboard.show(shownTree.root());
        selection().clear();
        surface.selection().clear();
    }

    /**
     * Puts the document's sheets on the window, in the document's order.
     *
     * <p>Only the sheets this editor added are taken off again when the list changes: the window is shared,
     * and a sheet the workbench or another document installed is not this document's to remove.</p>
     */
    private void installSheets() {
        installedSheetIds = List.copyOf(document.stylesheets());
        sheets.install(surface.document(), installedSheetIds);
    }

    /** Where the document's sheets come from, and the one thing that can edit one. @see SheetDocuments */
    public SheetDocuments sheets() {
        return sheets;
    }

    /** The sheet ids last installed, in order — what a document change is compared against. */
    private List<String> installedSheetIds = List.of();
}
