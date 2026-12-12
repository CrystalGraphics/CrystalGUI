package com.crystalgui.widget.svg;

import javax.annotation.Nullable;
import org.joml.Matrix4f;

import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StyleSlot;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;

import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDimension;
import dev.vfyjxf.taffy.style.TaffyPosition;

/**
 * The element of a {@code <foreignObject>} node: ordinary UI elements placed in a rectangle of an {@code svg}, laid out and painted as any
 * elements are, and moved and scaled with the {@code svg}'s {@code viewBox}.
 *
 * <pre>{@code
 * SvgForeignObject node = new SvgForeignObject().at(10, 10, 80, 30);
 * svg.append(node);                             // the engine's node
 * svg.element(node).append(new UIText("Hello")); // a button, a text box, anything
 * }</pre>
 *
 * <ul>
 *   <li>It is the one element in an {@code svg} that has a box: its children are laid out in {@code width} by
 *       {@code height}, scaled as the {@code svg} scales its content. Content past the rectangle is clipped.</li>
 *   <li>It is drawn above the {@code svg}'s own shapes, whatever their order, and takes the pointer before them.</li>
 *   <li>The tag is {@code foreignobject}.</li>
 * </ul>
 */
public final class SvgForeignObjectElement extends UIElement {

    public static final Name NAME = Name.of("foreignobject");

    public SvgForeignObjectElement() {
        super(NAME);
        presentation(LayoutProperties.POSITION, TaffyPosition.ABSOLUTE);
        presentation(LayoutProperties.LEFT, LengthPercentageAuto.length(0f));
        presentation(LayoutProperties.TOP, LengthPercentageAuto.length(0f));
    }

    /** The rectangle in the {@code svg}'s units. */
    SvgForeignObjectElement at(float x, float y, float width, float height) {
        presentation(LayoutProperties.LEFT, LengthPercentageAuto.length(x));
        presentation(LayoutProperties.TOP, LengthPercentageAuto.length(y));
        presentation(LayoutProperties.WIDTH, TaffyDimension.length(width));
        presentation(LayoutProperties.HEIGHT, TaffyDimension.length(height));
        return this;
    }

    private <T> void presentation(StyleProperty<T> property, T value) {
        getStyle().replaceOrPutCandidate(property, StyleSlot.of(property, StyleOrigin.STYLESHEET, 0, -1L, value));
    }

    @Nullable
    private Matrix4f fitted;

    /** Scales and moves it as the {@code svg} fits its {@code viewBox}: called after each layout. */
    void fitTo(float tx, float ty, float sx, float sy) {
        Matrix4f m = new Matrix4f().translate(tx, ty, 0f).scale(sx, sy, 1f);
        // Asked after every layout: the transform is written only as it changes
        if (m.equals(fitted)) return;
        fitted = m;
        var transform = StylePropertyRegistry.TRANSFORM.valueParser.parse(
                "matrix(" + m.m00() + ", " + m.m01() + ", " + m.m10() + ", " + m.m11() + ", " + m.m30() + ", " + m.m31() + ")").compute();
        if (transform != null) {
            presentation(StylePropertyRegistry.TRANSFORM, transform);
        }
    }
}
