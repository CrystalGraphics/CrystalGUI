package com.crystalgui.workbench.preview;

import com.crystalgraphics.shadergraph.CgPreviewMesh;
import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.Commands;

import java.util.Locale;

/** What a material preview's controls do: the shape, its time, the squares behind it, and the view put back. */
final class MaterialCommands {

    static final String RESET = "material.resetView", PAUSE = "material.pause", BACKDROP = "material.backdrop";
    static final String RESET_ICON = ActionIcons.RESET;

    private MaterialCommands() {
    }

    static void register() {
        Commands.process().contribute(MaterialCommands.class, registry -> {
            for (CgPreviewMesh each : CgPreviewMesh.values()) {
                registry.register(Command.of(shape(each), each.label()).icon(icon(each))
                        .enabledWhen(context -> context.data().get(MaterialPreview.MATERIAL) != null)
                        .toggledWhen(context -> {
                            MaterialPreview preview = context.data().get(MaterialPreview.MATERIAL);
                            return preview != null && preview.mesh() == each;
                        })
                        .run(context -> {
                            MaterialPreview preview = context.data().get(MaterialPreview.MATERIAL);
                            if (preview != null) preview.setMesh(each);
                        }));
            }
            registry.register(Command.of(PAUSE, "Pause Time").icon(ActionIcons.PAUSE)
                    .enabledWhen(context -> context.data().get(MaterialPreview.MATERIAL) != null)
                    .run(context -> {
                        MaterialPreview preview = context.data().get(MaterialPreview.MATERIAL);
                        if (preview != null) preview.setPaused(!preview.isPaused());
                    }));
            registry.register(Command.of(BACKDROP, "Show Transparency").icon(ActionIcons.TRANSPARENCY)
                    .enabledWhen(context -> context.data().get(MaterialPreview.MATERIAL) != null)
                    .run(context -> {
                        MaterialPreview preview = context.data().get(MaterialPreview.MATERIAL);
                        if (preview != null) preview.setTransparencyShown(!preview.isTransparencyShown());
                    }));
            registry.register(Command.of(RESET, "Reset View").icon(RESET_ICON)
                    .enabledWhen(context -> context.data().get(MaterialPreview.MATERIAL) != null)
                    .run(context -> {
                        MaterialPreview preview = context.data().get(MaterialPreview.MATERIAL);
                        if (preview != null) preview.resetView();
                    }));
        });
    }

    static String shape(CgPreviewMesh mesh) {
        return "material.shape." + mesh.name().toLowerCase(Locale.ROOT);
    }

    static String icon(CgPreviewMesh mesh) {
        return switch (mesh) {
            case SPHERE -> ActionIcons.MESH_SPHERE;
            case CAPSULE -> ActionIcons.MESH_CAPSULE;
            case CYLINDER -> ActionIcons.MESH_CYLINDER;
            case CUBE -> ActionIcons.MESH_CUBE;
            case QUAD -> ActionIcons.MESH_QUAD;
        };
    }
}
