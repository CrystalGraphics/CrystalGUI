package com.crystalgui.widget.scene;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.crystalgraphics.mc.level.CgBlockPos;
import com.crystalgraphics.render.scene.component.CgPrimitiveComponent;
import com.crystalgraphics.shape.bounds.CgAABB;
import com.crystalgraphics.shape.bounds.CgAABBc;
import com.crystalgui.core.signal.Signal;

/**
 * What is selected in a {@link SceneView}: components of its scene and blocks of its level, in the order chosen. The
 * view outlines it; the transform tool's gizmo moves its components; {@code camera.frame(selection)} frames it.
 *
 * <pre>{@code
 * editor.selection().set(cube);                       // just the cube
 * editor.selection().toggle(lamp);                    // Shift-click's add or remove
 * editor.selection().changed.connect(() -> inspector.show(editor.selection().components()));
 * }</pre>
 *
 * <ul>
 *   <li>The document's thread. {@link #changed} fires once per call that changed it.</li>
 *   <li>A component removed from its scene stays listed until it is deselected.</li>
 * </ul>
 */
public final class SceneSelection {

    /** Fired after each call that changed what is selected. */
    public final Signal.Action changed = new Signal.Action();

    private final Set<CgPrimitiveComponent<?>> components = new LinkedHashSet<>();
    private final Set<CgBlockPos> blocks = new LinkedHashSet<>();

    /** Just {@code these}. */
    public SceneSelection set(CgPrimitiveComponent<?>... these) {
        components.clear();
        blocks.clear();
        Collections.addAll(components, these);
        changed.emit();
        return this;
    }

    /** Just {@code these} blocks. */
    public SceneSelection setBlocks(Collection<CgBlockPos> these) {
        components.clear();
        blocks.clear();
        blocks.addAll(these);
        changed.emit();
        return this;
    }

    /** {@code component} added. */
    public SceneSelection add(CgPrimitiveComponent<?> component) {
        if (components.add(component)) changed.emit();
        return this;
    }

    /** {@code block} added. */
    public SceneSelection add(CgBlockPos block) {
        if (blocks.add(block)) changed.emit();
        return this;
    }

    /** {@code component} added where it was not selected, removed where it was. */
    public SceneSelection toggle(CgPrimitiveComponent<?> component) {
        if (!components.remove(component)) components.add(component);
        changed.emit();
        return this;
    }

    /** {@code block} added where it was not selected, removed where it was. */
    public SceneSelection toggle(CgBlockPos block) {
        if (!blocks.remove(block)) blocks.add(block);
        changed.emit();
        return this;
    }

    public SceneSelection remove(CgPrimitiveComponent<?> component) {
        if (components.remove(component)) changed.emit();
        return this;
    }

    public SceneSelection clear() {
        if (isEmpty()) return this;
        components.clear();
        blocks.clear();
        changed.emit();
        return this;
    }

    public boolean isEmpty() {
        return components.isEmpty() && blocks.isEmpty();
    }

    public boolean contains(CgPrimitiveComponent<?> component) {
        return components.contains(component);
    }

    public boolean contains(CgBlockPos block) {
        return blocks.contains(block);
    }

    /** The selected components, in the order chosen. */
    public List<CgPrimitiveComponent<?>> components() {
        return new ArrayList<>(components);
    }

    /** The selected blocks, in the order chosen. */
    public List<CgBlockPos> blocks() {
        return new ArrayList<>(blocks);
    }

    /** The box holding all of it; null when empty or when nothing in it has bounds. */
    @Nullable
    public CgAABBc bounds() {
        double[] b = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (CgPrimitiveComponent<?> c : components) {
            CgAABBc box = c.worldBounds();
            if (box != null) grow(b, box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
            else grow(b, c.x(), c.y(), c.z(), c.x(), c.y(), c.z());
        }
        for (CgBlockPos p : blocks) grow(b, p.x(), p.y(), p.z(), p.x() + 1, p.y() + 1, p.z() + 1);
        return b[0] > b[3] ? null : CgAABB.of(b[0], b[1], b[2], b[3], b[4], b[5]);
    }

    static void grow(double[] b, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        b[0] = Math.min(b[0], minX);
        b[1] = Math.min(b[1], minY);
        b[2] = Math.min(b[2], minZ);
        b[3] = Math.max(b[3], maxX);
        b[4] = Math.max(b[4], maxY);
        b[5] = Math.max(b[5], maxZ);
    }
}
