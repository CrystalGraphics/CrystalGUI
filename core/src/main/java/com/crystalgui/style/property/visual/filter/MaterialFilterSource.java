package com.crystalgui.style.property.visual.filter;

import com.crystalgraphics.api.material.CgMaterial;
import com.crystalgraphics.api.material.CgMaterialDefinition;
import com.crystalgraphics.api.material.CgMaterialValues;
import com.crystalgraphics.api.paint.effect.CgFilter;
import com.crystalgraphics.material.CgMaterialProxy;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.image.CgUiImagePainter;
import com.crystalgui.render.image.MaterialArguments;

import javax.annotation.Nullable;

/**
 * A stylesheet's {@code material()} as {@code filter} and {@code backdrop-filter} draw it: asked at each draw, since
 * it may still be loading, and mid-transition drawn with its arguments between the two.
 *
 * <pre>{@code
 * CgFilter step = CgFilter.material(new MaterialFilterSource(new CgUiImage.Material("mymod:glitch", "_Amount 1")));
 * }</pre>
 *
 * @param image a {@link CgUiImage.Material}, or a transition's mix of one material's arguments
 */
public record MaterialFilterSource(CgUiImage image) implements CgFilter.Source {

    /** The material it is, or is nearer: what it is written as. */
    public CgUiImage.Material material() {
        return MaterialArguments.nearer(image, 0f);
    }

    /** The values between, or null where it draws the material as it is. */
    @Nullable
    private MaterialArguments.Moving moving() {
        // A value driven from Java again and again moves too, rather than make a material a value
        if (image instanceof CgUiImage.Material m && !MaterialArguments.changesOften(m)) return null;
        CgMaterialDefinition loaded = CgUiImagePainter.materialDefinition(
                new CgUiImage.Material(MaterialArguments.id(image)));
        return loaded == null ? null : MaterialArguments.moving(loaded, image);
    }

    @Override
    @Nullable
    public CgMaterialDefinition definition() {
        MaterialArguments.Moving now = moving();
        return now != null ? now.child() : CgUiImagePainter.materialDefinition(material());
    }

    @Override
    public boolean pending() {
        return definition() == null && !CgUiImagePainter.materialFailed(material());
    }

    @Override
    public boolean moves() {
        return moving() != null;
    }

    @Override
    public void write(CgMaterialValues onto) {
        MaterialArguments.Moving now = moving();
        if (now != null) now.write(onto);
    }

    @Override
    public float reach() {
        if (!(image instanceof CgUiImage.CrossFade fade)) return -1f;
        // The further of the two ends
        return Math.max(reach(fade.from()), reach(fade.to()));
    }

    private static float reach(CgUiImage end) {
        if (end instanceof CgUiImage.CrossFade fade) return Math.max(reach(fade.from()), reach(fade.to()));
        CgMaterialDefinition definition = CgUiImagePainter.materialDefinition((CgUiImage.Material) end);
        return definition == null ? 0f : CgMaterialProxy.of(CgMaterial.of(definition)).filterReach();
    }

    /**
     * Two materials {@code t} of the way, where they are one id's: what a transition draws. Null otherwise, and the
     * list they are in changes at once.
     */
    @Nullable
    public static CgUiImage between(CgUiImage from, CgUiImage to, float t) {
        if (from.equals(to)) return from;
        String id = MaterialArguments.id(from);
        return id != null && id.equals(MaterialArguments.id(to)) ? CgUiImage.interpolate(from, to, t) : null;
    }
}
