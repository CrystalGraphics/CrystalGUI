package com.crystalgui.app.shadergraph;

import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.fs.Resource;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.workbench.extension.InspectorExtension;
import com.crystalgui.workbench.dock.panel.DockPanelDescriptor;
import com.crystalgui.workbench.dock.layout.DockPanelRef;
import com.crystalgui.widget.config.inspector.InspectorSubject;
import com.crystalgui.document.Document;
import com.crystalgui.document.NewDocumentContext;
import com.crystalgui.document.NewDocumentKind;
import com.crystalgui.document.DocumentKind;
import com.crystalgui.workbench.WorkbenchContext;
import com.crystalgui.workbench.editor.DerivedView;
import com.crystalgui.workbench.extension.WorkbenchExtension;

import javax.annotation.Nullable;

/**
 * Everything the shader-graph feature declares about itself.
 *
 * <h3>Why this class exists</h3>
 *
 * <p>All of it lived in {@code CrystalEditor}: which extension opens as a graph, how to build one, what
 * its generated source is, which panel shows it, and an inspector type named after it. That made the
 * <em>general</em> editor the place a file type is added — invasive, where both references are additive.
 * IntelliJ declares a {@code FileEditorProvider} in a plugin; VS Code declares
 * {@code contributes.customEditors} in a manifest; neither platform has a class that enumerates file
 * types, because the set is open by construction.</p>
 *
 * <p>So the package that owns the type declares it, and an application's only decision is which
 * contributions to enable — <b>an id in a list</b>. Nothing calls this: a line in the jar's
 * {@code CrystalGuiPlugin} is how the jar says it has the feature. It used to be contributed by {@code CrystalEditor}, which made a feature's availability a
 * product's responsibility and put it out of reach of every other product.</p>
 */
public final class ShaderGraphContribution implements WorkbenchExtension {

    /** The id an application's manifest names to enable the graph. @see WorkbenchExtension */
    public static final String ID = "crystalgui:shadergraph";

    /** {@code ServiceLoader} needs a public no-argument constructor. */
    public ShaderGraphContribution() {
    }

    @Override
    public String id() {
        return ID;
    }

    /**
     * The attachment. A one-line override rather than a class of its own: {@code ShaderGraphExtension}
     * held exactly this and the id, and a declaration split from its attachment reads as a boundary
     * while being a wrapper — one lifetime, one id, one reason to exist.
     */
    @Override
    public Disposable activate(WorkbenchContext workbench) {
        return register(workbench);
    }

    /** A {@code .shadergraph} file. The only kind of shader graph — there is no pathless scratch one. */
    public static final String GRAPH_TYPE = "shadergraph.file";

    /** The GLSL a graph emits, as a document of its own — one per graph. */
    public static final String SOURCE_TYPE = "shadersource";

    /**
     * The scheme a generated shader lives under.
     *
     * <p>The panel type says which widget draws it; the scheme says what it <b>is</b> and carries the
     * origin. Two names for what looks like one thing, and genuinely different questions: a diff view of
     * the same generated source would share the scheme and not the type.</p>
     */
    public static final String SOURCE_SCHEME = "shader-generated";

    /** The descriptor's fallback title. A real tab is named for its graph — see {@link #titleFor}. */
    public static final String SOURCE_TITLE = "compiled_graph.shader";

    /**
     * Declares the graph document type, its generated-source view, and its inspector sections.
     *
     * <p><b>Takes nothing but the workbench.</b> It used to take a status sink, with a note explaining
     * that where a status line lives is the application's decision — which is true, and was the wrong
     * conclusion: <em>where</em> a message is shown belongs to the application, but <em>that</em> one
     * exists does not, and a parameter for it couples every contribution to an application that has one.
     * The graph announces through {@link com.crystalgui.core.notify.StatusBar} and
     * {@link com.crystalgui.core.notify.Notifications} instead, and an application displays them or does
     * not.</p>
     */
    public static Disposable register(WorkbenchContext workbench) {
        // THE FILE IS ONE ShaderGraphDocument AND EACH TAB A ShaderGraphView OF IT, so a split shows one graph twice:
        // one history and one compile, each pane with its own camera and panels.
        // AND THE ROW THAT MAKES ONE -- the graph's own declaration now, not the explorer's. A
        // starter graph (an output node, a couple of inputs) goes in `template`, which is handed the
        // file's name and its directory. @see NewDocumentKind
        workbench.newDocuments().contribute(workbench.owner(), NewDocumentKind.of("shadergraph:new", "Shader Graph")
                .icon("crystalgui:files/shadergraph")
                .suffix(".shadergraph")
                .where(NewDocumentContext::outsideSourceRoots)
                .at("2_kinds", 20));

        workbench.contribute(DocumentKind.of(GRAPH_TYPE, "Shader Graph")
                .files(DocumentKind.FilePatterns.extension("shadergraph"))
                // A node's properties are edited there
                .revealsToolWindows(InspectorExtension.TYPE)
                .model((resource, bytes) -> {
                    ShaderGraphDocument graph = new ShaderGraphDocument();
                    graph.setResource(resource);
                    graph.adopt(bytes);
                    return graph;
                })
                // A PANE PER TAB: a split shows one graph twice, each pane with its own camera and panels.
                .editor(document -> {
                    ShaderGraphView editor = new ShaderGraphView(document.as(ShaderGraphDocument.class));
                    // THE GRAPH ASKS, THE SHELL DECIDES -- and the shell is this contribution now rather
                    // than the application. The graph knows it can emit GLSL and nothing about docks.
                    editor.onViewGeneratedRequested.connect(() -> showGenerated(workbench, editor));

                    // The graph's own selection announces itself -- GraphSelection does it, so no
                    // contribution has to remember to. What is left here is the one announcement this
                    // package genuinely owns, below.
                    //
                    // NOT onStatusChanged. A graph with an animated node recompiles continuously, so
                    // announcing per compile rebuilt the inspector every frame -- which tore its tabs
                    // down under the pointer and made them take three or four clicks to hit. The Graph
                    // tab's compile stats go slightly stale between real subject changes, which is the
                    // right trade: they are derived numbers, not something being interacted with.
                    if (editor.blackboard() != null) {
                        editor.blackboard().onPropertySelected.connect(
                                id -> InspectorSubject.changed(editor));
                    }
                    return editor;
                }),
                "shadergraph");

        // A DOCUMENT, one per graph -- not a singleton view following the front tab. Five open graphs have
        // five different generated shaders, and one shared panel cannot be diffed against another, cannot
        // be left open beside a second graph, and loses its scroll position on every tab change. Unity's
        // Shader Graph opens "View Generated Shader" per graph for the same reason.
        workbench.registerPanel(DockPanelDescriptor.document(SOURCE_TYPE, SOURCE_TITLE),
                ref -> {
                    ShaderGraphDocument graph = graphFor(workbench, ref.state(DockPanelRef.PATH, ""));
                    // An empty box rather than null when the graph has since closed: a tab with nothing
                    // behind it is visible and reportable, a silently absent one looks like a failed
                    // restore. A view per tab, like the graph's own.
                    return graph == null ? new UIElement() : new GeneratedSourceView(graph).editor();
                });

        // AND WHY THAT TAB IS NOT AN ORDINARY EDITOR. It is setReadOnly(true), so typing in it silently
        // does nothing -- which reads as a broken editor rather than as a generated file, and there was
        // nowhere for it to say otherwise. The action is the useful half: the thing you actually wanted
        // was the graph, and the derived resource carries its origin, so this can offer it.
        workbench.panels().registerBanner(panel -> {
            if (!SOURCE_TYPE.equals(panel.typeId())) return null;
            ShaderGraphDocument graph = graphFor(workbench, panel.state(DockPanelRef.PATH, ""));
            Notification banner = Notification.info(
                    "Generated from the shader graph. Edit the graph, not this file.");
            if (graph == null || graph.resource() == null || !graph.resource().isProject()) return banner;
            return banner.withAction("Open Graph",
                    () -> workbench.open(Resource.of(graph.resource().asPath())));
        });

        // THE INSPECTOR SECTIONS ARE NOT REGISTERED HERE. They were, and their lifetime was this
        // workbench's -- so a graph that had been closed went on contributing a Node and a Graph tab,
        // and the inspector kept the session of a document nobody had open. They belong to a GRAPH, and
        // ShaderSectionsExtension registers them for exactly as long as one is open.
        //
        // Everything above IS this workbench's -- the kind, the panel, the banner provider -- and goes
        // when it does, which is why there is nothing left to hand back.
        return () -> { };
    }


    /** A generated resource to the tab label its graph deserves. */
    public static String titleFor(Resource generated) {
        String name = generated.name();
        int dot = name.lastIndexOf('.');
        return (dot < 0 ? name : name.substring(0, dot)) + "_compiled.shader";
    }

    /**
     * The generated shader as a derived tab: one per graph, beside it, read-only.
     *
     * <p>What a tab is <em>of</em> lives in its own resource, which is what makes the way back a parse
     * rather than a map kept beside the document store. @see DerivedView</p>
     */
    private static final DerivedView GENERATED =
            DerivedView.of(SOURCE_TYPE, SOURCE_SCHEME).titled(ShaderGraphContribution::titleFor);

    /** Opens the generated shader for {@code graph}, beside it. */
    public static boolean showGenerated(WorkbenchContext workbench, @Nullable ShaderGraphView graph) {
        return graph != null && GENERATED.open(workbench, graph.model().resource(), graph);
    }

    /**
     * The graph a generated-source tab is showing, resolved from its own input.
     *
     * <p>The derived resource carries the origin, so this is a parse and a lookup rather than a map kept
     * beside the document store.</p>
     */
    @Nullable
    private static ShaderGraphDocument graphFor(WorkbenchContext workbench, String rawResource) {
        Resource origin = GENERATED.originOf(rawResource);
        if (origin == null || !origin.isProject()) return null;
        Document document = workbench.documentFor(origin.asPath());
        return document != null && document.model() instanceof ShaderGraphDocument graph ? graph : null;
    }
}
