package com.crystalgui.widget.svg;

import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.svg.SvgProperties;
import com.crystalgui.ui.dom.Name;

/**
 * {@code <use>}: another element of the same {@code svg}, drawn here, moved by {@code x} and {@code y}. A
 * {@link SvgSymbol} it names is fitted into its {@code width} and {@code height} (the whole viewport where they are
 * not set).
 *
 * <pre>{@code
 * svg.append(new SvgUse("star").at(10, 10).size(30, 30));
 * }</pre>
 *
 * <ul>
 *   <li>The element is found by its id among the {@code svg}'s own; a name that finds nothing draws nothing.</li>
 *   <li>The copy is the element itself drawn again: it takes the styles it has where it is, not the ones of the
 *       {@code use}, and a chain of uses that comes round to itself stops after eight.</li>
 * </ul>
 */
public final class SvgUse extends SvgNode {

    public static final Name NAME = Name.of("use");

    private String href;

    public SvgUse(String href) {
        super(NAME);
        this.href = clean(href);
    }

    private static String clean(String href) {
        String text = href == null ? "" : href.trim();
        return text.startsWith("#") ? text.substring(1) : text;
    }

    /** The id of what it draws, without the {@code #}. */
    public String href() {
        return href;
    }

    public SvgUse href(String id) {
        href = clean(id);
        repaint();
        return this;
    }

    public SvgUse at(float x, float y) {
        presentation(SvgProperties.X, LengthPercent.px(x));
        presentation(SvgProperties.Y, LengthPercent.px(y));
        return this;
    }

    public SvgUse size(float width, float height) {
        presentation(com.crystalgui.style.property.layout.LayoutProperties.WIDTH,
                dev.vfyjxf.taffy.style.TaffyDimension.length(width));
        presentation(com.crystalgui.style.property.layout.LayoutProperties.HEIGHT,
                dev.vfyjxf.taffy.style.TaffyDimension.length(height));
        return this;
    }
}
