package com.crystalgui.widget.svg;

import java.util.Map;
import java.util.List;
import javax.annotation.Nullable;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.paint.effect.CgFilter;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgraphics.svg.element.SvgDefs;
import com.crystalgraphics.svg.element.SvgSymbol;
import com.crystalgraphics.svg.paint.SvgClipPath;
import com.crystalgraphics.svg.paint.SvgFilter;
import com.crystalgraphics.svg.paint.SvgMask;
import com.crystalgraphics.svg.render.SvgPainter;
import com.crystalgui.ui.box.BoxReference;

import com.crystalgraphics.svg.SvgNode;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;

/**
 * The element that stands for one {@link SvgNode} in a document, so the cascade can style it: its type, id, classes and
 * states are what selectors match. It has no box: the {@link SvgElement} that holds it draws it, in its {@code viewBox}.
 *
 * <pre>{@code
 * SvgNode circle = SvgShape.circle(50, 50, 40);
 * svg.append(circle);
 * UIElement twin = svg.element(circle);      // matches  circle { ... }  and  :hover
 * }</pre>
 *
 * <ul>
 *   <li>The {@code SvgElement} makes and removes twins; nothing else constructs one.</li>
 *   <li>A style that changes on a twin repaints the {@code svg}.</li>
 * </ul>
 */
public final class SvgTwin extends UIElement implements BoxReference {

    @Nullable
    private SvgNode node;
    @Nullable
    private SvgElement owner;

    /** Whether this is a {@code use}'s copy of its node. */
    boolean copy;
    /** On a node's own twin: the copies {@code use}s made of it. */
    @Nullable
    List<SvgTwin> copies;
    /** On a {@code use}'s twin: its copy of each node it draws. */
    @Nullable
    Map<SvgNode, SvgTwin> drawn;
    /** A copy's style, read by the painter. */
    @Nullable
    CascadeSvgStyle copyStyle;

    /** A {@code use}'s copy is styled by the sheets outside its shadow tree, as a browser's is. */
    @Override
    public boolean takesOuterRules() {
        return copy;
    }

    @Override
    public boolean isTemplate() {
        if (copy) return false;
        for (SvgNode at = node; at != null; at = at.parent()) {
            if (at instanceof SvgDefs || at instanceof SvgSymbol) return true;
        }
        return false;
    }

    /** A twin of type {@code name}, bound to its node by the {@code svg}. */
    public SvgTwin(Name name) {
        super(name);
    }

    void bind(SvgNode node, SvgElement owner) {
        this.node = node;
        this.owner = owner;
    }

    private static CgVectorPath area(float width, float height) {
        return CgVectorPath.builder().addRect(0f, 0f, width, height).build();
    }

    @Override
    public CgFilter filter(float width, float height) {
        return node instanceof SvgFilter filter ? filter.compile(area(width, height), width, height) : CgFilter.NONE;
    }

    @Override
    @Nullable
    public CgVectorPath clip(float width, float height) {
        if (!(node instanceof SvgClipPath clip) || owner == null) return null;
        return new SvgPainter(null, owner.svgDocument()).clipOutline(clip, area(width, height));
    }

    @Override
    public boolean mask(CgCanvas canvas, float width, float height, Runnable content) {
        if (!(node instanceof SvgMask mask) || owner == null) return false;
        new SvgPainter(canvas, owner.svgDocument()).masked(mask, area(width, height), content);
        return true;
    }

    /** The node this stands for. */
    @Nullable
    public SvgNode node() {
        return node;
    }

    /** A sheet's {@code [name]} asks the node's own attributes. */
    @Override
    @Nullable
    public String attributeText(String name) {
        String source = node == null ? null : node.source(name);
        return source != null ? source : super.attributeText(name);
    }

    @Override
    public boolean hasLayoutBox() {
        return false;
    }

    /** A style that moved is a picture that changed. */
    @Override
    public void computedChanged(StyleProperty<?> property, @Nullable Object oldValue, @Nullable Object newValue) {
        super.computedChanged(property, oldValue, newValue);
        repaint();
    }

    @Override
    public void repaint() {
        if (owner != null) owner.repaint();
    }
}
