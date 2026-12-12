package com.crystalgui.widget.svg;

import javax.annotation.Nullable;

import com.crystalgraphics.svg.SvgAnimatedProperty;
import com.crystalgraphics.svg.SvgNode;
import com.crystalgraphics.svg.SvgStyle;
import com.crystalgraphics.svg.SvgStyleSource;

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
        return CascadeAnimatedProperty.named(cssName);
    }
}
