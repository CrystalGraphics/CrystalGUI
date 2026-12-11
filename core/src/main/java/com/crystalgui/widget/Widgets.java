package com.crystalgui.widget;

import com.crystalgui.ui.dom.GeneratedBox;
import com.crystalgui.core.collection.tree.TreeDataSource;
import com.crystalgui.core.property.ObservableList;
import com.crystalgui.graph.NodeTypeRegistry;
import com.crystalgui.graph.PortDirection;
import com.crystalgui.graph.port.BasicPortType;
import com.crystalgui.ui.dom.GlyphRole;
import com.crystalgui.ui.dom.KindInfo;
import com.crystalgui.ui.dom.NodeContract;
import com.crystalgui.ui.dom.NodeKinds;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UIElementRegistry;
import com.crystalgui.widget.scene.SceneView;
import com.crystalgui.widget.game.BlockView;
import com.crystalgui.widget.game.LabelView;
import com.crystalgui.widget.game.EntityView;
import com.crystalgui.widget.game.FluidView;
import com.crystalgui.widget.game.ItemSlot;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.game.PictureView;
import com.crystalgui.widget.scene.SceneMarker;
import com.crystalgui.widget.canvas.CanvasView;
import com.crystalgui.widget.collection.list.ListView;
import com.crystalgui.widget.collection.table.TableView;
import com.crystalgui.widget.collection.tree.TreeView;
import com.crystalgui.widget.config.Configurator;
import com.crystalgui.widget.config.ConfiguratorGroup;
import com.crystalgui.widget.config.ConfiguratorPanel;
import com.crystalgui.widget.config.control.AnchorControl;
import com.crystalgui.widget.config.control.ArrayControl;
import com.crystalgui.widget.config.control.AssetControl;
import com.crystalgui.widget.config.control.BooleanControl;
import com.crystalgui.widget.config.control.ClassChips;
import com.crystalgui.widget.config.control.ColorControl;
import com.crystalgui.widget.config.control.HeaderControl;
import com.crystalgui.widget.config.control.InfoControl;
import com.crystalgui.widget.config.control.MaskControl;
import com.crystalgui.widget.config.control.MatrixControl;
import com.crystalgui.widget.config.control.NoteControl;
import com.crystalgui.widget.config.control.NumberControl;
import com.crystalgui.widget.config.control.SelectControl;
import com.crystalgui.widget.config.control.SliderControl;
import com.crystalgui.widget.config.control.TextControl;
import com.crystalgui.widget.config.control.VectorControl;
import com.crystalgui.widget.config.inspector.Inspector;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.display.EmptyState;
import com.crystalgui.widget.display.FrameStatsOverlay;
import com.crystalgui.widget.display.CounterTrack;
import com.crystalgui.widget.display.FrameScrollbar;
import com.crystalgui.widget.display.FrameStripTrack;
import com.crystalgui.widget.display.SpanTrack;
import com.crystalgui.widget.display.TimelineAxis;
import com.crystalgui.widget.display.TimelineRuler;
import com.crystalgui.widget.display.ProgressBar;
import com.crystalgui.application.page.ScriptCanvas;
import com.crystalgui.widget.composite.RadarChart;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.control.Switch;
import com.crystalgui.widget.display.SymbolIcon;
import com.crystalgui.widget.display.UIImage;
import com.crystalgui.widget.svg.SvgAnimation;
import com.crystalgui.widget.svg.SvgClipPath;
import com.crystalgui.widget.svg.SvgDefs;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.svg.SvgFilter;
import com.crystalgui.widget.svg.SvgForeignObject;
import com.crystalgui.widget.svg.SvgGradient;
import com.crystalgui.widget.svg.SvgGroup;
import com.crystalgui.widget.svg.SvgImage;
import com.crystalgui.widget.svg.SvgMarker;
import com.crystalgui.widget.svg.SvgMask;
import com.crystalgui.widget.svg.SvgPattern;
import com.crystalgui.widget.svg.SvgStop;
import com.crystalgui.widget.svg.SvgStyleElement;
import com.crystalgui.widget.svg.SvgSymbol;
import com.crystalgui.widget.svg.SvgUse;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.dnd.DragGhost;
import com.crystalgui.widget.dnd.DragGhostPresenter;
import com.crystalgui.widget.dnd.InsertionMarker;
import com.crystalgui.widget.dnd.Resizer;
import com.crystalgui.widget.texteditor.find.SearchReplaceBar;
import com.crystalgui.widget.texteditor.doc.DocumentationPopup;
import com.crystalgui.widget.texteditor.suggest.CompletionPopup;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgui.widget.composite.ColorSelector;
import com.crystalgui.widget.composite.SearchField;
import com.crystalgui.widget.graph.GraphNode;
import com.crystalgui.widget.graph.GraphView;
import com.crystalgui.widget.graph.NodePort;
import com.crystalgui.widget.graph.NodeWireLayer;
import com.crystalgui.widget.graph.node.NodeCreationMenu;
import com.crystalgui.widget.composite.CreateMenu;
import com.crystalgui.widget.composite.SearchTree;
import com.crystalgui.widget.surface.SurfaceEditor;
import com.crystalgui.widget.surface.insert.InsertMenu;
import com.crystalgui.widget.layout.ContextToolbar;
import com.crystalgui.widget.layout.PageStack;
import com.crystalgui.widget.layout.SplitView;
import com.crystalgui.widget.layout.Tab;
import com.crystalgui.widget.layout.TabView;
import com.crystalgui.widget.overlay.Dialog;
import com.crystalgui.widget.overlay.Dropdown;
import com.crystalgui.widget.overlay.Menu;
import com.crystalgui.widget.overlay.MenuItem;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.scroll.Scroller;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.text.MarkupView;
import com.crystalgui.widget.text.UIText;

/**
 * <b>The widget library's kinds</b> — every {@code widget.*} node a description can decode into.
 *
 * <p>{@link NodeKinds} says why this exists rather than a {@code static {}} block on each widget:
 * a class registering itself is registered only once something has loaded it, so the registry's
 * contents become a function of what a given JVM happened to touch — which is fine for a UI built
 * in-process and wrong for one that arrives over a wire.</p>
 *
 * <p><b>One entry per widget, added in the same commit that ports it.</b> The list is the thing that
 * goes stale — the old engine's equivalent shipped saying "eighteen" while twenty were registered —
 * so {@code NodeKindsCoverageTest} fails on any class declaring a {@code NAME} that nothing here
 * names. That is the same anti-rot shape {@code WidgetContractCoverageTest} and
 * {@code StyleGovernanceTest} already use, and it is what makes a central list safe to keep.</p>
 *
 * <p>Grouped by tier, in the order {@code LayeringTest} enforces, so a reader can see at a glance
 * what a tier holds. The other layers get their own service — {@code chrome}, {@code desktop} and
 * {@code workbench} each declare theirs — because the point of the service is that a LAYER speaks
 * for itself.</p>
 */
public final class Widgets implements NodeKinds {

    // THE LIBRARY'S CATEGORIES for the shipped widgets. An addon files under its own, or its namespace.
    private static final String CONTROLS = "Controls";
    private static final String BUTTONS = CONTROLS + "/Buttons and Toggles";
    private static final String INPUTS = CONTROLS + "/Inputs";
    private static final String PICKERS = CONTROLS + "/Pickers";
    private static final String DISPLAY = "Display";
    private static final String TEXT = "Text";
    private static final String LAYOUT = "Layout";
    private static final String CONTAINERS = LAYOUT + "/Containers";
    private static final String PANES = LAYOUT + "/Panes and Tabs";
    private static final String OVERLAYS = "Overlays";
    private static final String COLLECTIONS = "Collections";
    private static final String FORMS = "Forms";
    private static final String SCENES = "Scenes";
    private static final String GAME = "Game";
    // FORMS IS SPLIT AS UNITY'S UI BUILDER SPLITS ITS FIELDS -- numeric, text, choice, composite, value -- plus the
    // scaffolding a form is built from.
    private static final String NUMERIC_FIELDS = FORMS + "/Numeric Fields";
    private static final String TEXT_FIELDS = FORMS + "/Text Fields";
    private static final String CHOICE_FIELDS = FORMS + "/Choice Fields";
    private static final String COMPOSITE_FIELDS = FORMS + "/Composite Fields";
    private static final String VALUE_FIELDS = FORMS + "/Value Fields";
    private static final String FORM_STRUCTURE = FORMS + "/Structure";

    /** {@code ServiceLoader} needs a public no-argument constructor. */
    public Widgets() {
    }

    /** A placed tab view: two tabs, so there is somewhere to put the first page and a second to switch to. */
    private static TabView twoTabs() {
        TabView tabs = new TabView();
        tabs.addTab("Tab 1");
        tabs.addTab("Tab 2");
        return tabs.selectIndex(0);
    }

    @Override
    public void register() {
        // THE PLAIN ELEMENT'S PRESENTATION. `ui.dom` registers the kind itself, so a decode before bootstrap finds
        // it; how a picker files and draws one is this layer's to say.
        UIElementRegistry.describe(UIElement.NAME,
                KindInfo.named("Element").inCategory(CONTAINERS)
                        .synonyms("div", "container", "box", "group", "row", "column")
                        .describedAs("A plain container that lays out its children.")
                        .preview(WidgetSamples.element()));

        // ── control ──────────────────────────────────────────────────────────
        UIElementRegistry.register(Button.NAME, Button::new, Button.CONTRACT,
                KindInfo.named("Button").glyph(GlyphRole.CONTROL).inCategory(BUTTONS)
                        .synonyms("press", "click", "action").describedAs("A labelled push button.")
                        .starter(() -> new Button("Button")).preview(WidgetSamples.button()));
        UIElementRegistry.register(Checkbox.NAME, Checkbox::new, Checkbox.CONTRACT,
                KindInfo.named("Checkbox").glyph(GlyphRole.CONTROL).inCategory(BUTTONS)
                        .synonyms("tick", "check", "toggle").describedAs("An on/off box with a label.")
                        .starter(() -> new Checkbox("Checkbox")).preview(WidgetSamples.checkbox()));
        UIElementRegistry.register(Switch.NAME, Switch::new, Switch.CONTRACT,
                KindInfo.named("Switch").glyph(GlyphRole.CONTROL).inCategory(BUTTONS)
                        .synonyms("toggle", "on", "off").describedAs("An on/off switch with a sliding knob.")
                        .preview(WidgetSamples.switchOn()));
        UIElementRegistry.register(Slider.NAME, Slider::new, Slider.CONTRACT,
                KindInfo.named("Slider").glyph(GlyphRole.CONTROL).inCategory(INPUTS)
                        .synonyms("range", "value").describedAs("Picks a number by dragging a thumb along a track.")
                        .preview(WidgetSamples.slider()));
        UIElementRegistry.register(ProgressBar.NAME, ProgressBar::new, ProgressBar.CONTRACT,
                KindInfo.named("Progress Bar").glyph(GlyphRole.CONTROL).inCategory(DISPLAY)
                        .synonyms("loading", "meter", "percent").describedAs("Shows how far something has got.")
                        .preview(WidgetSamples.progressBar()));
        UIElementRegistry.register(TextField.NAME, TextField::new, TextField.CONTRACT,
                KindInfo.named("Text Field").glyph(GlyphRole.CONTROL).inCategory(INPUTS)
                        .synonyms("input", "entry", "edit").describedAs("One line of editable text.")
                        .preview(WidgetSamples.textField()));
        // INERT: a symbol icon carries nothing over a wire. Registered all the same, because a kind
        // that is not registered has no tag, and `symbolicon { }` is how a theme reaches it -- the old
        // engine answered the lowercased class name instead, which is the fallback that left 32 tags
        // matching by accident and ToolWindowFrame matching nothing at all.
        // A PANEL'S NOTE, placed by its container: nothing a document holds, so the Library does not list it.
        // An svg and what it holds: read from SVG text by SvgElement.parse, never built from a description
        UIElementRegistry.register(SvgElement.NAME, SvgElement::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(SvgGroup.NAME, SvgGroup::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(SvgDefs.NAME, SvgDefs::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(SvgSymbol.NAME, SvgSymbol::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(SvgClipPath.NAME, SvgClipPath::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(SvgFilter.NAME, SvgFilter::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(SvgPattern.NAME, SvgPattern::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(SvgImage.NAME, () -> new SvgImage(""), NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(SvgForeignObject.NAME, SvgForeignObject::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(SvgMarker.NAME, SvgMarker::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(SvgMask.NAME, SvgMask::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(SvgStop.NAME, () -> new SvgStop(0f), NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(SvgUse.NAME, () -> new SvgUse(""), NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(SvgStyleElement.NAME, () -> new SvgStyleElement(""), NodeContract.INERT,
                KindInfo.hidden());
        UIElementRegistry.register(EmptyState.NAME, () -> new EmptyState(""), NodeContract.INERT, KindInfo.hidden());
        // A DEBUG READOUT, never part of a document: hidden from the Library, registered so `framestats`
        // is a real tag the UA sheet can size and colour.
        UIElementRegistry.register(FrameStatsOverlay.NAME, FrameStatsOverlay::new, NodeContract.INERT,
                KindInfo.hidden());
        // THE PROFILER'S TWO TRACKS, on the same footing: hidden from the Library because nothing
        // places one in a document, registered because `spantrack` and `framestrip` are what the UA
        // sheet sizes and colours them through.
        UIElementRegistry.register(SpanTrack.NAME, () -> new SpanTrack(new TimelineAxis()),
                NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(FrameStripTrack.NAME, FrameStripTrack::new,
                NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(CounterTrack.NAME, CounterTrack::new,
                NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(TimelineRuler.NAME, () -> new TimelineRuler(new TimelineAxis()),
                NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(FrameScrollbar.NAME, () -> new FrameScrollbar(new FrameStripTrack()),
                NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(UIImage.NAME, UIImage::new, UIImage.CONTRACT,
                KindInfo.named("Image").inCategory(DISPLAY)
                        .synonyms("picture", "photo", "img").describedAs("A picture, sized by itself.")
                        .preview(WidgetSamples.image()));
        UIElementRegistry.register(SymbolIcon.NAME, SymbolIcon::new, NodeContract.INERT,
                KindInfo.named("Symbol Icon").glyph(GlyphRole.TEXT).inCategory(DISPLAY)
                        .synonyms("icon", "image", "glyph").describedAs("A small icon drawn in the text color.")
                        .preview(WidgetSamples.symbolIcon()));

        // ── text ─────────────────────────────────────────────────────────────
        // The engine's one text leaf AND the widget layer's label -- D15 merged `ui.box.TextNode` into
        // it, so the `text` tag is registered here rather than from a static block in `ui.box`.
        GeneratedBox.register(UIText::new, UIImage::new);
        UIElementRegistry.register(UIText.NAME, UIText::new, UIText.CONTRACT,
                KindInfo.named("Text").glyph(GlyphRole.TEXT).inCategory(TEXT)
                        .synonyms("label", "string", "caption").describedAs("A run of text that wraps to its width.")
                        .starter(() -> new UIText("Text")));
        // NO CONTRACT: a MarkupDocument is not a StateType and never crosses a wire -- what travels is
        // whatever produced it. Registered all the same, because `markupview { }` is how 35 rules in the
        // sheets reach it and this engine has no lowercased-class-name fallback to match them by.
        UIElementRegistry.register(MarkupView.NAME, MarkupView::new, NodeContract.INERT,
                KindInfo.named("Markup View").glyph(GlyphRole.TEXT).inCategory(TEXT)
                        .synonyms("markdown", "rich text", "document").describedAs("Formatted text with headings, lists and code.")
                        .preview(WidgetSamples.markupView()));

        // ── scroll ───────────────────────────────────────────────────────────
        UIElementRegistry.register(Scroller.NAME, Scroller::new, NodeContract.INERT,
                KindInfo.named("Scrollbar").glyph(GlyphRole.LAYOUT).hide());
        UIElementRegistry.register(ScrollerView.NAME, ScrollerView::new, NodeContract.INERT,
                KindInfo.named("Scroll View").glyph(GlyphRole.LAYOUT).inCategory(CONTAINERS)
                        .synonyms("scroll", "overflow", "viewport").describedAs("Scrolls content larger than itself.")
                        .preview(WidgetSamples.scrollView()));

        // ── overlay ──────────────────────────────────────────────────────────
        UIElementRegistry.register(Popover.NAME, Popover::new, Popover.CONTRACT,
                KindInfo.named("Popover").glyph(GlyphRole.OVERLAY).inCategory(OVERLAYS)
                        .synonyms("popup", "flyout").describedAs("Floats above the page, anchored to what opened it.")
                        .preview(WidgetSamples.popover()));
        UIElementRegistry.register(Menu.NAME, Menu::new, Menu.CONTRACT,
                KindInfo.named("Menu").glyph(GlyphRole.OVERLAY).inCategory(OVERLAYS)
                        .synonyms("context menu", "list").describedAs("A popup list of menu items.")
                        .preview(WidgetSamples.menu()));
        UIElementRegistry.register(MenuItem.NAME, MenuItem::new, MenuItem.CONTRACT,
                KindInfo.named("Menu Item").glyph(GlyphRole.OVERLAY).inCategory(OVERLAYS)
                        .synonyms("entry", "option").describedAs("One row of a menu.")
                        .starter(() -> new MenuItem("Menu Item")).preview(WidgetSamples.menuItem()));
        UIElementRegistry.register(Dropdown.NAME, Dropdown::new, Dropdown.CONTRACT,
                KindInfo.named("Dropdown").glyph(GlyphRole.CONTROL).inCategory(PICKERS)
                        .synonyms("select", "combo", "choice", "picker").describedAs("Picks one option from a list.")
                        .starter(() -> new Dropdown("Select")).preview(WidgetSamples.dropdown()));
        UIElementRegistry.register(Tooltip.NAME, Tooltip::new, Tooltip.CONTRACT,
                KindInfo.named("Tooltip").glyph(GlyphRole.OVERLAY).inCategory(OVERLAYS)
                        .synonyms("hint", "hover").describedAs("Explains what it is attached to on hover.")
                        .starter(() -> new Tooltip("Tooltip")).preview(WidgetSamples.tooltip()));

        // ── 6.2: the dialogs and the layout composites ─────────────────────────────
        UIElementRegistry.register(Dialog.NAME, Dialog::new, Dialog.CONTRACT,
                KindInfo.named("Dialog").glyph(GlyphRole.OVERLAY).inCategory(OVERLAYS)
                        .synonyms("modal", "window", "alert").describedAs("A titled window over the page.")
                        .starter(() -> new Dialog("Dialog")).preview(WidgetSamples.dialog()));
        UIElementRegistry.register(SplitView.NAME, SplitView::new, SplitView.CONTRACT,
                KindInfo.named("Split View").glyph(GlyphRole.LAYOUT).inCategory(PANES)
                        .synonyms("divider", "pane", "splitter").describedAs("Two panes with a draggable divider.")
                        .preview(WidgetSamples.splitView()));
        UIElementRegistry.register(TabView.NAME, TabView::new, TabView.CONTRACT,
                KindInfo.named("Tab View").glyph(GlyphRole.LAYOUT).inCategory(PANES)
                        .synonyms("tabs", "pages").describedAs("Pages chosen by a row of tabs.")
                        .starter(Widgets::twoTabs)
                        .preview(WidgetSamples.tabView()));
        UIElementRegistry.register(Tab.NAME, Tab::new, Tab.CONTRACT,
                KindInfo.named("Tab").glyph(GlyphRole.LAYOUT).inCategory(PANES)
                        .synonyms("page").describedAs("One page of a tab view.")
                        .starter(() -> new Tab("Tab")).preview(WidgetSamples.tab()));
        // PageStack is shell chrome with a back stack -- localOnly, so it registers a kind for the
        // cascade's sake (`pagestack { }` is how a theme reaches it) and nothing decodes into it.
        UIElementRegistry.register(PageStack.NAME, PageStack::new, NodeContract.INERT,
                KindInfo.named("Page Stack").glyph(GlyphRole.LAYOUT).inCategory(PANES)
                        .synonyms("navigation", "back", "pages").describedAs("Pages shown one at a time, with a back stack.")
                        .preview(WidgetSamples.pageStack()));
        // The row a tool's options take over. Chrome, like PageStack, and registered for the same reason.
        UIElementRegistry.register(ContextToolbar.NAME, ContextToolbar::new, NodeContract.INERT, KindInfo.hidden());

        // ── 6.3: the collections and the shell's chrome ─────────────────────────────
        //
        // ALL INERT. ListView and TableView are localOnly with a reason WidgetCensus already
        // records -- a row stream has no wire form until M7 -- and the rest are shell chrome. What
        // the registration buys is the CASCADE: 32 shipped rules name `quickpick` and 8 name
        // `treeview`, and without a kind each would report `crystalgui:element` and match none of
        // them. A generic widget takes a raw factory, which is what a decode would produce anyway.
        UIElementRegistry.register(ListView.NAME, () -> new ListView<>(new ObservableList<>()),
                NodeContract.INERT, KindInfo.named("List View").glyph(GlyphRole.COLLECTION).inCategory(COLLECTIONS)
                        .synonyms("list", "rows", "items").describedAs("A scrolling list of rows from a model.")
                        .preview(WidgetSamples.listView()));
        UIElementRegistry.register(TreeView.NAME, () -> new TreeView<>(TreeDataSource.empty()),
                NodeContract.INERT, KindInfo.named("Tree View").glyph(GlyphRole.COLLECTION).inCategory(COLLECTIONS)
                        .synonyms("tree", "hierarchy", "outline").describedAs("Rows that fold into a hierarchy.")
                        .preview(WidgetSamples.treeView()));
        UIElementRegistry.register(TableView.NAME, () -> new TableView<>(new ObservableList<>()),
                NodeContract.INERT, KindInfo.named("Table View").glyph(GlyphRole.COLLECTION).inCategory(COLLECTIONS)
                        .synonyms("table", "grid", "columns").describedAs("Rows with sortable columns.")
                        .preview(WidgetSamples.tableView()));
        // The inspector is INERT for the reason its whole kit is: a descriptor is what travels, not
        // the panel built from one. The kind is for the cascade.
        UIElementRegistry.register(Inspector.NAME, Inspector::new, NodeContract.INERT,
                KindInfo.named("Inspector").glyphOf(Configurator.NAME).hide());

        // ── 6.4: the canvas and the graph ───────────────────────────────────────────
        //
        // ALL INERT, and for the graph the reason is stronger than "no wire form yet": a graph's
        // state IS its GraphDocument, which has its own codec and its own edits, so a description
        // that carried the widgets would be a second, worse copy of the model. What the kinds buy is
        // the cascade -- graph.css names `graphview`, `graphnode`, `nodeport`, `nodecreationmenu`
        // and `canvasview`, and without a kind each would report `crystalgui:element` and match none
        // of them.
        //
        // NodeWireLayer has no entry: its only constructor takes the view it draws for, so there is
        // nothing a registry could build, and no sheet names it -- the wires are styled through the
        // view. A kind for the cascade would be a kind for nobody.
        UIElementRegistry.register(CanvasView.NAME, CanvasView::new, NodeContract.INERT,
                KindInfo.named("Canvas View").inCategory(CONTAINERS)
                        .synonyms("zoom", "pan", "infinite").describedAs("A plane that pans and zooms what is placed on it.")
                        .preview(WidgetSamples.canvasView()));
        // THE GRAPH IS HIDDEN from pickers: its state is its GraphDocument, which a document cannot hold.
        UIElementRegistry.register(GraphView.NAME, GraphView::new, NodeContract.INERT, KindInfo.hidden());
        // INERT and hidden: a picture is code's to give, never a document's; registered so pictureview { } reaches it
        UIElementRegistry.register(PictureView.NAME, PictureView::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(ItemView.NAME, ItemView::new, ItemView.CONTRACT,
                KindInfo.named("Item View").inCategory(GAME)
                        .synonyms("item", "stack", "icon", "ingredient")
                        .describedAs("Minecraft's items as it draws them, one after another for an ingredient.")
                        .preview(WidgetSamples.itemView()));
        UIElementRegistry.register(ItemSlot.NAME, ItemSlot::new, ItemSlot.CONTRACT,
                KindInfo.named("Item Slot").inCategory(GAME)
                        .synonyms("slot", "recipe", "input", "output")
                        .describedAs("An item in a slot's frame, with a role: a recipe's input, output or catalyst.")
                        .preview(WidgetSamples.itemSlot()));
        UIElementRegistry.register(FluidView.NAME, FluidView::new, FluidView.CONTRACT,
                KindInfo.named("Fluid View").inCategory(GAME)
                        .synonyms("fluid", "tank", "gauge", "liquid")
                        .describedAs("A tank of a fluid, filled by its share of the capacity, animated as the game's.")
                        .preview(WidgetSamples.fluidView()));
        UIElementRegistry.register(EntityView.NAME, EntityView::new, EntityView.CONTRACT,
                KindInfo.named("Entity View").inCategory(GAME)
                        .synonyms("entity", "mob", "player", "skin", "model")
                        .describedAs("An entity as the inventory draws its player: you, a profile, or /summon data.")
                        .preview(WidgetSamples.entityView()));
        UIElementRegistry.register(BlockView.NAME, BlockView::new, BlockView.CONTRACT,
                KindInfo.named("Block View").inCategory(GAME)
                        .synonyms("block", "furnace", "chest", "machine")
                        .describedAs("A block as the game draws it, its block entity included.")
                        .preview(WidgetSamples.blockView()));
        UIElementRegistry.register(LabelView.NAME, LabelView::new, LabelView.CONTRACT,
                KindInfo.named("Label View").inCategory(GAME)
                        .synonyms("title", "label", "minecraft font", "container title")
                        .describedAs("A line of text in Minecraft's own font: a container screen's title, as the game's.")
                        .preview(WidgetSamples.labelView()));
        UIElementRegistry.register(SceneView.NAME, SceneView::new, SceneView.CONTRACT,
                KindInfo.named("Scene View").inCategory(SCENES)
                        .synonyms("3d", "viewport", "structure", "multiblock", "level")
                        .describedAs("A 3D view: Minecraft's blocks and your scene through a camera the pointer moves."));
        UIElementRegistry.register(SceneMarker.NAME, SceneMarker::new, SceneMarker.CONTRACT,
                KindInfo.named("Scene Marker").inCategory(SCENES)
                        .synonyms("annotation", "hotspot", "label")
                        .describedAs("A note pinned to a block or point of a scene view; its children are its label."));
        UIElementRegistry.register(GraphNode.NAME, () -> new GraphNode(""), NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(NodePort.NAME,
                () -> new NodePort(PortDirection.INPUT, new BasicPortType("any"), ""),
                NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(NodeCreationMenu.NAME,
                () -> new NodeCreationMenu(new NodeTypeRegistry()), NodeContract.INERT, KindInfo.hidden());
        // No sheet names `nodewirelayer` -- the wires take their look from the view that owns them --
        // so this kind is for the RULE rather than the cascade: a concrete node declaring no NAME
        // inherits one and is indistinguishable from a widget that forgot to declare its own.
        UIElementRegistry.register(NodeWireLayer.NAME, NodeWireLayer::new, NodeContract.INERT, KindInfo.hidden());

        // THE SURFACE, and it registers here rather than in a service of its own: a LAYER speaks for
        // itself, and `widget.surface` is a tier inside `widget`, not a layer beside it. INERT for the
        // graph's reason -- a surface's state is its consumer's document -- and the kind is what lets a
        // sheet name `surface` at all.
        UIElementRegistry.registerTag(SurfaceEditor.NAME, NodeContract.INERT);
        // THE SEARCH MENU and the engine's Add menu over it. INERT: what a menu lists is its consumer's
        // library, which is not something a description could carry. InsertMenu is cascade-only -- it is
        // built with the surface it belongs to, so a registry has no way to make one.
        UIElementRegistry.register(CreateMenu.NAME, () -> new CreateMenu<>("Create"), NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(SearchTree.NAME, SearchTree::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.registerTag(InsertMenu.NAME, NodeContract.INERT);

        // ── 6.2: the config kit ─────────────────────────────────────────────────────
        //
        // ALL INERT, and all of them for the same reason: WidgetCensus already marks the kit
        // localOnly -- a descriptor-driven form is built from a ConfigDescriptor, which is what
        // travels, not the controls it produces. What the registration buys is the CASCADE: without
        // a kind a control reports `crystalgui:element`, so `numbercontrol { }` in a theme matches
        // nothing and every `element` rule reaches it instead.
        //
        // EACH TAKES A NO-ARGUMENT FORM over a NEUTRAL descriptor -- an unlabelled control of that
        // kind, which is a real thing rather than a placeholder -- so a description CAN decode into
        // one, which is what makes their contracts reachable from a server's own tree.
        UIElementRegistry.register(Configurator.NAME, Configurator::new, NodeContract.INERT,
                KindInfo.named("Configurator").glyph(GlyphRole.COLLECTION).inCategory(FORM_STRUCTURE)
                        .synonyms("form", "settings", "properties").describedAs("A form of labelled fields.")
                        .preview(WidgetSamples.configurator()));
        UIElementRegistry.register(ConfiguratorGroup.NAME, ConfiguratorGroup::new, NodeContract.INERT,
                KindInfo.named("Configurator Group").glyphOf(Configurator.NAME).inCategory(FORM_STRUCTURE)
                        .synonyms("section", "fold").describedAs("A folding section of a form.")
                        .preview(WidgetSamples.configuratorGroup()));
        UIElementRegistry.register(ConfiguratorPanel.NAME, ConfiguratorPanel::new, NodeContract.INERT,
                KindInfo.named("Configurator Panel").glyphOf(Configurator.NAME).inCategory(FORM_STRUCTURE)
                        .synonyms("form", "panel").describedAs("A scrolling form panel.")
                        .preview(WidgetSamples.configuratorPanel()));
        // A FIELD SHARES ITS CONTROL'S MARK where it is that control in a form -- a boolean field is a
        // checkbox -- and the words still name the field.
        UIElementRegistry.register(AnchorControl.NAME, AnchorControl::new, NodeContract.INERT,
                KindInfo.named("Anchor Field").glyph(GlyphRole.CONTROL).inCategory(CHOICE_FIELDS).describedAs("Picks one of nine anchor points.").preview(WidgetSamples.anchorField()));
        UIElementRegistry.register(ArrayControl.NAME, ArrayControl::new, NodeContract.INERT,
                KindInfo.named("Array Field").glyph(GlyphRole.CONTROL).inCategory(VALUE_FIELDS)
                        .synonyms("list").describedAs("An editable list of values.")
                        .preview(WidgetSamples.arrayField()));
        UIElementRegistry.register(AssetControl.NAME, AssetControl::new, NodeContract.INERT,
                KindInfo.named("Asset Field").glyph(GlyphRole.CONTROL).inCategory(VALUE_FIELDS)
                        .synonyms("resource", "file").describedAs("Picks a resource.")
                        .preview(WidgetSamples.assetField()));
        UIElementRegistry.register(BooleanControl.NAME, BooleanControl::new, NodeContract.INERT,
                KindInfo.named("Boolean Field").glyphOf(Checkbox.NAME).inCategory(CHOICE_FIELDS)
                        .synonyms("checkbox", "bool").describedAs("A labelled on/off field.")
                        .preview(WidgetSamples.booleanField()));
        UIElementRegistry.register(ClassChips.NAME, ClassChips::new, NodeContract.INERT,
                KindInfo.named("Class Chips").glyph(GlyphRole.CONTROL).inCategory(TEXT_FIELDS)
                        .synonyms("tags", "classes", "tokens").describedAs("A list of names as chips, with a prompt that adds more.")
                        .preview(WidgetSamples.classChipsField()));
        UIElementRegistry.register(ColorControl.NAME, ColorControl::new, NodeContract.INERT,
                KindInfo.named("Color Field").glyphOf(ColorSelector.NAME).inCategory(VALUE_FIELDS)
                        .synonyms("colour", "swatch").describedAs("A labelled color field.")
                        .preview(WidgetSamples.colorField()));
        UIElementRegistry.register(HeaderControl.NAME, HeaderControl::new, NodeContract.INERT,
                KindInfo.named("Form Header").glyph(GlyphRole.TEXT).inCategory(FORM_STRUCTURE).describedAs("A heading between form fields.").preview(WidgetSamples.formHeader()));
        UIElementRegistry.register(InfoControl.NAME, InfoControl::new, NodeContract.INERT,
                KindInfo.named("Form Info").glyph(GlyphRole.TEXT).inCategory(FORM_STRUCTURE).describedAs("A read-only value in a form.").preview(WidgetSamples.formInfo()));
        UIElementRegistry.register(MaskControl.NAME, MaskControl::new, NodeContract.INERT,
                KindInfo.named("Mask Field").glyph(GlyphRole.CONTROL).inCategory(CHOICE_FIELDS)
                        .synonyms("flags", "bits").describedAs("Toggles a set of flags.")
                        .preview(WidgetSamples.maskField()));
        UIElementRegistry.register(MatrixControl.NAME, MatrixControl::new, NodeContract.INERT,
                KindInfo.named("Matrix Field").glyph(GlyphRole.CONTROL).inCategory(COMPOSITE_FIELDS).describedAs("Edits a matrix of numbers.").preview(WidgetSamples.matrixField()));
        UIElementRegistry.register(NoteControl.NAME, NoteControl::new, NodeContract.INERT,
                KindInfo.named("Form Note").glyph(GlyphRole.TEXT).inCategory(FORM_STRUCTURE).describedAs("A paragraph of help in a form.").preview(WidgetSamples.formNote()));
        UIElementRegistry.register(NumberControl.NAME, NumberControl::new, NodeContract.INERT,
                KindInfo.named("Number Field").glyph(GlyphRole.CONTROL).inCategory(NUMERIC_FIELDS)
                        .synonyms("int", "float", "spinner").describedAs("A labelled number, dragged or typed.")
                        .preview(WidgetSamples.numberField()));
        UIElementRegistry.register(SelectControl.NAME, SelectControl::new, NodeContract.INERT,
                KindInfo.named("Select Field").glyphOf(Dropdown.NAME).inCategory(CHOICE_FIELDS)
                        .synonyms("dropdown", "enum", "choice").describedAs("A labelled choice from a list.")
                        .preview(WidgetSamples.selectField()));
        UIElementRegistry.register(SliderControl.NAME, SliderControl::new, NodeContract.INERT,
                KindInfo.named("Slider Field").glyphOf(Slider.NAME).inCategory(NUMERIC_FIELDS)
                        .synonyms("range").describedAs("A labelled slider.").preview(WidgetSamples.sliderField()));
        UIElementRegistry.register(TextControl.NAME, TextControl::new, NodeContract.INERT,
                KindInfo.named("Text Field").glyphOf(TextField.NAME).inCategory(TEXT_FIELDS)
                        .synonyms("string", "input").describedAs("A labelled line of text.")
                        .preview(WidgetSamples.textControl()));
        UIElementRegistry.register(VectorControl.NAME, VectorControl::new, NodeContract.INERT,
                KindInfo.named("Vector Field").glyph(GlyphRole.CONTROL).inCategory(COMPOSITE_FIELDS)
                        .synonyms("xyz", "position").describedAs("Edits two to four numbers side by side.")
                        .preview(WidgetSamples.vectorField()));

        // ── dnd ──────────────────────────────────────────────────────────────
        UIElementRegistry.register(DragGhost.NAME, DragGhost::new, NodeContract.INERT, KindInfo.hidden());
        DragGhostPresenter.install();
        UIElementRegistry.register(InsertionMarker.NAME, InsertionMarker::new, NodeContract.INERT, KindInfo.hidden());
        // A grab handle. Built by `Resizer.install` for a resizable node rather than decoded, so the factory
        // makes an UNBOUND one -- registered all the same, because a concrete node that declares no kind
        // inherits `crystalgui:element` and would match every bare `element` rule there is.
        UIElementRegistry.register(Resizer.NAME, Resizer::new, NodeContract.INERT, KindInfo.hidden());
        // AND THE CASCADE DRIVES THEM. `resize` is ambient, like `overflow` making any element a scroll
        // container, so a node grows handles because a sheet says so rather than because it was
        // constructed as a resizable kind. @see Resizer#driveFromStyle
        Resizer.driveFromStyle();

        // ── texteditor ───────────────────────────────────────────────────────
        //
        // The editor and its three popups. Only `texteditor`, `completionpopup` and
        // `documentationpopup` are named by a shipped rule -- `searchreplacebar` is styled entirely by
        // class -- and all four are registered regardless, because a concrete node declaring no kind
        // inherits its supertype's and would match every `scrollerview` or `popover` rule there is.
        UIElementRegistry.register(TextEditor.NAME, TextEditor::new, NodeContract.INERT,
                KindInfo.named("Text Editor").inCategory(TEXT)
                        .synonyms("code", "source", "multiline").describedAs("A code editor with syntax coloring.")
                        .preview(WidgetSamples.textEditor()));
        UIElementRegistry.register(CompletionPopup.NAME, CompletionPopup::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(DocumentationPopup.NAME, DocumentationPopup::new, NodeContract.INERT, KindInfo.hidden());
        // A find bar is built FOR an editor and never decoded, so the factory makes one over a fresh
        // editor rather than pretending a bar can exist without one.
        UIElementRegistry.register(SearchReplaceBar.NAME,
                () -> new SearchReplaceBar(new TextEditor()), NodeContract.INERT, KindInfo.hidden());

        // ── form ─────────────────────────────────────────────────────────────
        UIElementRegistry.register(SearchField.NAME, SearchField::new, SearchField.CONTRACT,
                KindInfo.named("Search Field").glyph(GlyphRole.CONTROL).inCategory(INPUTS)
                        .synonyms("filter", "find", "query").describedAs("A text field with a magnifier and a clear button.")
                        .preview(WidgetSamples.searchField()));
        UIElementRegistry.register(ColorSelector.NAME, ColorSelector::new, ColorSelector.CONTRACT,
                KindInfo.named("Color Selector").glyph(GlyphRole.COLLECTION).inCategory(PICKERS)
                        .synonyms("colour", "picker", "hue").describedAs("Picks a color from a field, hue and alpha.")
                        .preview(WidgetSamples.colorSelector()));
        // A PAGE SCRIPT'S DRAWING: hidden from the palette, since only a script draws one
        UIElementRegistry.register(ScriptCanvas.NAME, ScriptCanvas::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(RadarChart.NAME, RadarChart::new, RadarChart.CONTRACT,
                KindInfo.named("Radar Chart").glyph(GlyphRole.COLLECTION).inCategory(DISPLAY)
                        .synonyms("spider", "chart", "stats").describedAs("Values on axes around a centre.")
                        .preview(WidgetSamples.radarChart()));
    }
}
