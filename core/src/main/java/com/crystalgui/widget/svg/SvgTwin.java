package com.crystalgui.widget.svg;

import javax.annotation.Nullable;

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
public final class SvgTwin extends UIElement {

    @Nullable
    private SvgNode node;
    @Nullable
    private SvgElement owner;

    /** A twin of type {@code name}, bound to its node by the {@code svg}. */
    public SvgTwin(Name name) {
        super(name);
    }

    void bind(SvgNode node, SvgElement owner) {
        this.node = node;
        this.owner = owner;
    }

    /** The node this stands for. */
    @Nullable
    public SvgNode node() {
        return node;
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
