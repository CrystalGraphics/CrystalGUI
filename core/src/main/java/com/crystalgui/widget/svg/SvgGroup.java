package com.crystalgui.widget.svg;

import com.crystalgui.ui.dom.Name;

/**
 * {@code <g>}: shapes that share a transform, an opacity and the styles they inherit.
 *
 * <pre>{@code
 * SvgGroup eyes = new SvgGroup();
 * eyes.append(SvgShape.circle(20, 20, 6));
 * eyes.append(SvgShape.circle(40, 20, 6));
 * eyes.addClass("eyes");           // .eyes { fill-color: white; transform: translate(0, 4px) }
 * }</pre>
 *
 * A group with an {@code opacity} below 1 draws its shapes into a layer and fades that, so overlapping shapes do not
 * show through each other.
 */
public final class SvgGroup extends SvgNode {

    public static final Name NAME = Name.of("g");

    public SvgGroup() {
        super(NAME);
    }
}
