package com.crystalgui.harness.scene.rpg;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;

import com.crystalgraphics.api.animation.CgAnimSequence;
import com.crystalgraphics.api.material.CgMaterial;
import com.crystalgraphics.api.material.CgMaterialDefinition;
import com.crystalgraphics.api.mesh.CgMeshLoader;
import com.crystalgraphics.api.mesh.CgSkeletalMesh;
import com.crystalgraphics.asset.load.CgAssetMounts;
import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.render.precache.CgPipelinePrecache;
import com.crystalgraphics.render.scene.CgScene;
import com.crystalgraphics.render.scene.component.CgSkeletalMeshComponent;
import com.crystalgraphics.shape.bounds.CgAABB;
import com.crystalgraphics.vfx.CgVfx;
import com.crystalgraphics.vfx.look.CgVfxKitLook;
import com.crystalgraphics.world.actor.kit.CgKitActor;
import com.crystalgraphics.world.actor.kit.CgKitActorFile;
import com.crystalgraphics.world.actor.kit.CgKitAssets;
import com.crystalgraphics.world.actor.kit.CgKitModels;

/**
 * Who stands in the menu where there is no Minecraft to ask for the player: CrystalGraphics' own {@code gokukit}, in
 * its battle idle, feet on the origin and {@link #HEIGHT} tall.
 *
 * <pre>{@code
 * StandInFighter goku = new StandInFighter(view.scene());
 * goku.poll();                 // each frame, on the render thread: he spawns once his kit is ready
 * }</pre>
 */
final class StandInFighter {

    static final float HEIGHT = 1.8f;
    private static final String IDLE = "models/Art/ANM/cpl/C001A/FLD/C001A_FLD_Stand.glb";

    private final CgScene scene;
    private final CgKitActor.Spec spec;
    private volatile CgSkeletalMesh mesh;
    private volatile CgAnimSequence idle;
    private volatile List<String> materials;
    private CgKitAssets kit;
    private CgPipelinePrecache.Request pipelines;
    private CgSkeletalMeshComponent body;
    private boolean failed;

    StandInFighter(CgScene scene) {
        this.scene = scene;
        Path folder = CgAssetMounts.folder("gokukit");
        spec = folder == null ? null : CgKitActorFile.readActor(folder);
        failed = spec == null;
        if (failed) System.err.println("[rpg-console] gokukit is not mounted: nobody stands in the menu");
        else CgJob.run(this::read).named("rpg-console fighter").onError(e -> {
            System.err.println("[rpg-console] the fighter failed to load: " + e.detail());
            failed = true;
        });
    }

    // A worker's
    private void read() {
        CgSkeletalMesh read = CgKitModels.withSockets(CgMeshLoader.skeletal(spec.kit().resolve(spec.mesh()).toString()),
                spec.kit(), spec.skeleton());
        List<String> all = new ArrayList<>(CgKitModels.prefabMaterials(spec.kit().resolve(spec.prefab())));
        all.addAll(spec.post());
        idle = CgMeshLoader.sequences(spec.kit().resolve(IDLE).toString()).get(0);
        materials = all;
        mesh = read;
    }

    /** Whether he stands there, or never will. */
    boolean settled() {
        return failed || body != null;
    }

    /** Moves the load along, then spawns him. Render thread. */
    void poll() {
        if (settled() || mesh == null) return;
        if (kit == null) {
            kit = CgKitAssets.load(CgVfx.world(), spec.namespace(), spec.kit(), List.of(), materials, List.of(), List.of(),
                    spec.shading());
        }
        if (kit.failed()) {
            System.err.println("[rpg-console] the fighter's kit failed to load: " + kit.failures());
            failed = true;
            return;
        }
        if (!kit.declared()) return;
        for (int i = 0; i < materials.size(); i++) if (!kit.material(i).ready()) return;
        int slots = mesh.mesh().submeshCount();
        if (pipelines == null) {
            pipelines = CgPipelinePrecache.request(p -> {
                for (int i = 0; i < slots; i++) p.add(CgMaterial.of(kit.material(i).get()), false, true);
                for (int i = slots; i < materials.size(); i++) p.addPass(CgMaterial.of(kit.material(i).get()));
            });
        }
        if (!pipelines.ready()) return;
        List<CgMaterialDefinition> post = new ArrayList<>();
        for (int i = slots; i < materials.size(); i++) post.add(kit.material(i).get());
        body = scene.skeletal(mesh).transform(standing(mesh)).materials(s -> CgMaterial.of(kit.material(s).get()))
                .customData(0, 0f, 0f, 0f, 0f).grade(CgVfxKitLook.grade(spec.namespace(), post));
        body.spawn();
        body.anim().play(idle);
    }

    private static Matrix4f standing(CgSkeletalMesh mesh) {
        CgAABB box = mesh.mesh().bounds(new CgAABB());
        float scale = HEIGHT / (float) (box.maxY() - box.minY());
        return new Matrix4f().scaling(scale).translate((float) -(box.minX() + box.maxX()) / 2f, (float) -box.minY(),
                (float) -(box.minZ() + box.maxZ()) / 2f);
    }
}
