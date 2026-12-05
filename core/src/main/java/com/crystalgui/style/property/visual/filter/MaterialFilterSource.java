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
 * CgFilter step = MaterialFilterSource.filter(new CgUiImage.Material("mymod:glitch", "_Amount 1"));
 * // mid-transition: one draw with the values between, or the two cross-faded where they cannot blend
 * CgFilter between = MaterialFilterSource.filter(CgUiImage.interpolate(glitch, frost, 0.25f));
 * }</pre>
 *
 * @param image a {@link CgUiImage.Material}, or a transition's mix of one material's arguments that blend
 */
public record MaterialFilterSource(CgUiImage image) implements CgFilter.Source {

    /**
     * What {@code image} runs as: a {@code material()}, {@code none}, or a transition's cross-fade of them. One
     * material whose arguments blend is one step; other keywords or pictures, two materials or {@code none} are each
     * drawn and cross-faded.
     */
    public static CgFilter filter(CgUiImage image) {
        if (image == CgUiImage.NONE) return CgFilter.NONE;
        if (image instanceof CgUiImage.CrossFade fade && !blends(fade)) {
            return CgFilter.mix(filter(fade.from()), filter(fade.to()), fade.t());
        }
        return CgFilter.material(new MaterialFilterSource(image));
    }

    private static boolean blends(CgUiImage.CrossFade fade) {
        String id = MaterialArguments.id(fade);
        if (id == null) return false;
        CgMaterialDefinition loaded = CgUiImagePainter.materialDefinition(new CgUiImage.Material(id));
        // Still loading: nothing to look at, and nothing draws either way
        return loaded == null || MaterialArguments.moving(loaded, fade) != null;
    }

    /** The image {@code filter}, one {@link #filter} made, was made from. */
    public static CgUiImage image(CgFilter filter) {
        if (filter.isNone()) return CgUiImage.NONE;
        CgFilter.Op op = filter.ops().get(0);
        if (op.kind() == CgFilter.Kind.MIX) return new CgUiImage.CrossFade(image(op.from()), image(op.to()), op.values()[0]);
        if (op.source() instanceof MaterialFilterSource source) return source.image();
        throw new IllegalArgumentException("no material() spells " + filter);
    }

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
}
