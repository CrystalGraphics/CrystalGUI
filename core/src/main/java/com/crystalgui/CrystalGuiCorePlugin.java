package com.crystalgui;

import com.crystalgui.app.AppKinds;
import com.crystalgui.app.crystal.Crystal;
import com.crystalgui.app.cues.CueSelector;
import com.crystalgui.app.frameprofiler.FrameProfiler;
import com.crystalgui.app.frameprofiler.FrameProfilerExtension;
import com.crystalgui.app.gamegallery.GameGallery;
import com.crystalgui.app.inspector.AppInspector;
import com.crystalgui.app.machine.MachineExample;
import com.crystalgui.app.screens.ScreenExample;
import com.crystalgui.app.shadergraph.ShaderGraphContribution;
import com.crystalgui.app.shadergraph.extension.BlackboardExtension;
import com.crystalgui.app.shadergraph.extension.GeneratedShaderExtension;
import com.crystalgui.app.shadergraph.extension.NodeLibraryExtension;
import com.crystalgui.app.shadergraph.extension.PreviewsExtension;
import com.crystalgui.app.shadergraph.extension.ShaderSectionsExtension;
import com.crystalgui.app.uibuilder.BuilderOverlaysExtension;
import com.crystalgui.app.uibuilder.UiBuilderContribution;
import com.crystalgui.app.vfxlab.VfxLab;
import com.crystalgui.app.cinema.CrystalCinema;
import com.crystalgui.desktop.DesktopKinds;
import com.crystalgui.example.notes.NotesKind;
import com.crystalgui.template.TemplateKinds;
import com.crystalgui.widget.Widgets;
import com.crystalgui.widget.surface.mode.SelectExtension;
import com.crystalgui.workbench.WorkbenchKinds;
import com.crystalgui.workbench.chrome.ChromeKinds;
import com.crystalgui.workbench.extension.InspectorExtension;
import com.crystalgui.workbench.extension.NotificationsExtension;
import com.crystalgui.workbench.extension.PresenceExtension;
import com.crystalgui.workbench.extension.ProblemsExtension;
import com.crystalgui.workbench.search.FindExtension;
import com.crystalgui.workbench.extension.ProjectExtension;
import com.crystalgui.app.screens.InventoryScreen;

/**
 * What CrystalGUI's own jar adds: its applications, its element tags by layer, and its surface and workbench
 * extensions. Each layer's tags are a group of their own, so the layer declares them and nothing else does.
 *
 * <ul>
 *   <li>Being listed is availability, never enablement: a surface or a workbench turns an extension on by naming its
 *       id, and an application is offered, not started.</li>
 *   <li>The frame profiler is an instrument and listed all the same: the frames worth measuring are a game
 *       client's, and every client with this jar can open it.</li>
 * </ul>
 */
public final class CrystalGuiCorePlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.primaryApplication(Crystal.KIND)
                .application(VfxLab.KIND)
                .application(CueSelector.KIND)
                .application(MachineExample.KIND)
                .application(ScreenExample.KIND)
                .application(GameGallery.KIND)
                .application(CrystalCinema.KIND)
                .application(FrameProfiler.KIND)
                .application(AppInspector.KIND)
                .application(InventoryScreen.KIND);

        add.elements(Widgets::new)
                .elements(ChromeKinds::new)
                .elements(DesktopKinds::new)
                .elements(WorkbenchKinds::new)
                .elements(AppKinds::new)
                .elements(TemplateKinds::new);

        add.surfaceExtension(SelectExtension::new)
                // The shader graph's five: a graph enables them by id; one that does not is a plain node editor.
                .surfaceExtension(NodeLibraryExtension::new)
                .surfaceExtension(PreviewsExtension::new)
                .surfaceExtension(BlackboardExtension::new)
                .surfaceExtension(ShaderSectionsExtension::new)
                .surfaceExtension(GeneratedShaderExtension::new)
                .surfaceExtension(BuilderOverlaysExtension::new);

        add.workbenchExtension(NotesKind::new)
                .workbenchExtension(InspectorExtension::new)
                .workbenchExtension(NotificationsExtension::new)
                .workbenchExtension(ProblemsExtension::new)
                .workbenchExtension(FindExtension::new)
                .workbenchExtension(PresenceExtension::new)
                .workbenchExtension(ProjectExtension::new)
                .workbenchExtension(ShaderGraphContribution::new)
                .workbenchExtension(UiBuilderContribution::new)
                .workbenchExtension(FrameProfilerExtension::new);
    }
}
