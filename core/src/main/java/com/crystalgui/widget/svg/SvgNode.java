package com.crystalgui.widget.svg;

import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleSlot;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;

import javax.annotation.Nullable;

/**
 * What lives inside an {@link SvgElement}: its shapes and groups. A node is styled by the cascade like any element, and
 * has no box of its own: the {@code svg} that holds it draws it, in the coordinates of its {@code viewBox}.
 *
 * <p>A value set from Java is a <i>presentation attribute</i>, as the web calls the attributes that are style: it
 * has the weight of a rule of no specificity written before every rule of a sheet, so a sheet's rule beats it and the
 * built-in styles do not.</p>
 */
public abstract class SvgNode extends UIElement {

    protected SvgNode(Name name) {
        super(name);
    }

    /** Whether the {@code svg} draws this where it is: false for what is kept to be used or only describes. */
    boolean drawn() {
        return !(this instanceof SvgDefs || this instanceof SvgSymbol || this instanceof SvgGradient
                || this instanceof SvgStop || this instanceof SvgClipPath || this instanceof SvgAnimation || this instanceof SvgPattern || this instanceof SvgFilter || this instanceof SvgFilterPrimitive || this instanceof SvgMarker || this instanceof SvgMask || this instanceof SvgInfo || this instanceof SvgStyleElement);
    }

    @Override
    public final boolean hasLayoutBox() {
        return false;
    }

    /** The {@code svg} this is inside, or null. */
    @Nullable
    public final SvgElement svg() {
        for (UINode up = parent(); up != null; up = up.parent()) {
            if (up instanceof SvgElement svg) return svg;
        }
        return null;
    }

    /** A style that moved is a picture that changed, and the {@code svg} is what draws it. */
    @Override
    public void computedChanged(StyleProperty<?> property, @Nullable Object oldValue, @Nullable Object newValue) {
        super.computedChanged(property, oldValue, newValue);
        repaintRoot();
    }

    /** Draws the {@code svg} it is in again. */
    protected final void repaintRoot() {
        SvgElement root = svg();
        if (root != null) root.repaint();
    }

    @Override
    public void repaint() {
        repaintRoot();
    }

    /** Sets {@code property} as a presentation attribute; chainable through the subclass's own setters. */
    protected final <T> void presentation(StyleProperty<T> property, T value) {
        getStyle().replaceOrPutCandidate(property, StyleSlot.of(property, StyleOrigin.STYLESHEET, 0, -1L, value));
    }
}
