package com.crystalgui.widget.svg;

import javax.annotation.Nullable;

import com.crystalgraphics.svg.anim.SvgAnimatedProperty;
import com.crystalgraphics.svg.SvgNode;
import com.crystalgraphics.svg.style.SvgStyle;
import com.crystalgraphics.svg.style.SvgStyleSource;

/** The SVG engine's styles from CrystalGUI's cascade: each node's twin element, read as it is styled. */
final class CascadeSvgSource implements SvgStyleSource {

    static final CascadeSvgSource INSTANCE = new CascadeSvgSource();

    private CascadeSvgSource() {
    }

    @Override
    public SvgStyle styleOf(SvgNode node) {
        return new CascadeSvgStyle(node);
    }

    @Override
    @Nullable
    public SvgAnimatedProperty animated(String cssName) {
        // SVG's fill and stroke are the colour longhands here; an animation of one animates its colour
        return CascadeAnimatedProperty.named(cssName.equals("fill") ? "fill-color"
                : cssName.equals("stroke") ? "stroke-color" : cssName);
    }
}
