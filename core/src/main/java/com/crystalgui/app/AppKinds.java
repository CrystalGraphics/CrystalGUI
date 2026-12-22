package com.crystalgui.app;

import com.crystalgui.app.frameprofiler.CallTreeTab;
import com.crystalgui.app.frameprofiler.ChannelsControl;
import com.crystalgui.app.frameprofiler.CountersTab;
import com.crystalgui.app.frameprofiler.FrameImageView;
import com.crystalgui.app.frameprofiler.ScreenTab;
import com.crystalgui.app.frameprofiler.FlameChart;
import com.crystalgui.app.frameprofiler.ChainsTab;
import com.crystalgui.app.frameprofiler.CompareTab;
import com.crystalgui.app.frameprofiler.FrameProfilerPanel;
import com.crystalgui.app.frameprofiler.HintsTab;
import com.crystalgui.app.frameprofiler.ProfilerSettingsPage;
import com.crystalgui.app.frameprofiler.ZonesTab;
import com.crystalgui.app.shadergraph.ShaderGraphView;
import com.crystalgui.app.shadergraph.blackboard.BlackboardPanel;
import com.crystalgui.app.shadergraph.blackboard.CategoryHeader;
import com.crystalgui.app.shadergraph.blackboard.PropertyPill;
import com.crystalgui.app.shadergraph.preview.MainPreviewPanel;
import com.crystalgui.app.shadergraph.preview.ShaderNodePreview;
import com.crystalgui.app.uibuilder.canvas.Artboard;
import com.crystalgui.app.uibuilder.canvas.BuilderPane;
import com.crystalgui.app.uibuilder.canvas.BuilderSurface;
import com.crystalgui.app.uibuilder.canvas.BuilderToolbar;
import com.crystalgui.app.uibuilder.canvas.HoverHighlight;
import com.crystalgui.app.uibuilder.canvas.DropIndicator;
import com.crystalgui.app.uibuilder.canvas.MoveOutOfFlow;
import com.crystalgui.app.uibuilder.canvas.ReorderInFlow;
import com.crystalgui.app.uibuilder.canvas.SmartGuides;
import com.crystalgui.app.uibuilder.canvas.ResizeHandles;
import com.crystalgui.app.uibuilder.canvas.SelectionOutline;
import com.crystalgui.app.uibuilder.canvas.TextEditGesture;
import com.crystalgui.app.uibuilder.library.LibraryDetail;
import com.crystalgui.app.uibuilder.library.LibraryPanel;
import com.crystalgui.app.uibuilder.library.LibraryToolWindow;
import com.crystalgui.app.uibuilder.library.PreviewCard;
import com.crystalgui.app.uibuilder.panel.HierarchyToolWindow;
import com.crystalgui.app.uibuilder.panel.HierarchyPanel;
import com.crystalgui.ui.dom.NodeContract;
import com.crystalgui.ui.dom.NodeKinds;
import com.crystalgui.ui.dom.UIElementRegistry;

/**
 * <b>The application layer's kinds</b> — what a stylesheet names and a host builds.
 *
 * <p>Its own service rather than an entry in {@code WorkbenchKinds}, for the reason
 * {@link NodeKinds} exists: a LAYER speaks for itself, and the workbench does not know what an
 * application is. {@code LayeringTest} puts {@code app} above everything.</p>
 */
public final class AppKinds implements NodeKinds {

    /** {@code ServiceLoader} needs a public no-argument constructor. */
    public AppKinds() {
    }

    @Override
    public void register() {
        // CASCADE-ONLY: a shader graph editor is built with a document and nothing describes one
        // over a wire. What a registration buys here is the TAG -- `workbench/workbench.css` names it
        // outright, so without one every rule written for it would match nothing, silently.
        //
        // The editor's own shell used to be the other entry. It is `WorkbenchApplication` now and
        // registered by `WorkbenchKinds`, because the element is the ENGINE's and what is left in
        // `app/` is a manifest -- which is data, and declares no kind at all.
        UIElementRegistry.registerTag(ShaderGraphView.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(BlackboardPanel.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(PropertyPill.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(CategoryHeader.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(MainPreviewPanel.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(ShaderNodePreview.NAME, NodeContract.INERT);
        // The builder's page frame, for the same reason: `artboard` is what a theme names to
        // draw the page edge, and a kind nothing registered matches nothing.
        UIElementRegistry.registerTag(Artboard.NAME, NodeContract.INERT);
        // The builder's plane and its two canvas overlays, all three for the tag alone: `apps/ui-builder/canvas.css`
        // gives the plane its ground and the overlays their stroke colours, and an overlay whose colour
        // rule matches nothing draws in the initial black on a dark canvas -- invisible, not obviously
        // broken.
        UIElementRegistry.registerTag(BuilderSurface.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(HoverHighlight.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(SelectionOutline.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(BuilderPane.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(BuilderToolbar.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(ResizeHandles.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(TextEditGesture.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(MoveOutOfFlow.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(SmartGuides.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(DropIndicator.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(ReorderInFlow.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(HierarchyToolWindow.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(HierarchyPanel.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(PreviewCard.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(LibraryPanel.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(LibraryToolWindow.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(LibraryDetail.NAME, NodeContract.INERT);
        // THE FRAME PROFILER'S FOUR. Tags only: nothing describes a profiler over a wire, and what a
        // registration buys is the selector -- `apps/profiler.css` gives every band its geometry, and a
        // band whose rule matches nothing lays out at its content and reads as a broken window.
        UIElementRegistry.registerTag(FrameProfilerPanel.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(FlameChart.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(ZonesTab.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(CallTreeTab.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(ChannelsControl.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(CountersTab.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(ScreenTab.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(FrameImageView.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(ProfilerSettingsPage.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(HintsTab.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(ChainsTab.NAME, NodeContract.INERT);
        UIElementRegistry.registerTag(CompareTab.NAME, NodeContract.INERT);
    }
}
