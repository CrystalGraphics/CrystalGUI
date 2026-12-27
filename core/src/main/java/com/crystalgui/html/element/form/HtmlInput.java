package com.crystalgui.html.element.form;

import com.crystalgraphics.svg.SvgPicture;
import com.crystalgui.html.element.HtmlElement;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.text.UIText;
import org.jetbrains.annotations.Nullable;

/** {@code <input>}: a checkbox and a radio button that can be pressed; any other kind shows its value. */
public final class HtmlInput extends HtmlElement {

    private static final String TICK = "<path d='M2.6 6.6 5.3 9.2 10.4 3.8' fill='none' stroke='white' stroke-width='1.9'/>";

    public HtmlInput(HtmlNode node) {
        super(node);
        String type = type();
        switch (type) {
            case "checkbox", "radio" -> {
                set(Attribute.FOCUS_POLICY, FocusPolicy.CLICK);
                events.getGroup(MouseEvent.Up.class).connect(event -> {
                    if (!isEnabled() || event.getButtonId() != 0 || !event.isWasPressTarget()) return;
                    if (type.equals("checkbox")) attribute("checked", isChecked() ? null : "");
                    else attribute("checked", "");
                });
            }
            case "hidden", "image", "range", "color", "file" -> {
            }
            default -> {
                String says = attribute("value");
                if (says == null) says = type.equals("submit") ? "Submit" : type.equals("reset") ? "Reset" : attribute("placeholder");
                if (says != null && !says.isEmpty()) append(UIText.node(says));
            }
        }
    }

    String type() {
        String type = lower(attribute("type"));
        return type.isEmpty() ? "text" : type;
    }

    /** A checkbox and a radio button as Chrome draws them, off and on, then the same disabled. */
    private static final SvgPicture[] CHECKBOX = {box("white", "#767676", ""), box("#0075ff", "#0075ff", TICK), box("white", "#d1d1d1", ""), box("#c5c5c5", "#c5c5c5", TICK)},
            RADIO = {circle("#767676", ""), circle("#0075ff", "#0075ff"), circle("#d1d1d1", ""), circle("#c5c5c5", "#c5c5c5")};

    private static SvgPicture box(String fill, String line, String more) {
        return picture("<rect x='.5' y='.5' width='12' height='12' rx='1.5' fill='" + fill + "' stroke='" + line + "'/>" + more);
    }

    private static SvgPicture circle(String line, String dot) {
        return picture("<circle cx='6.5' cy='6.5' r='6' fill='white' stroke='" + line + "'/>"
                + (dot.isEmpty() ? "" : "<circle cx='6.5' cy='6.5' r='3.5' fill='" + dot + "'/>"));
    }

    private static SvgPicture picture(String shapes) {
        return SvgPicture.parse("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 13 13'>" + shapes + "</svg>");
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        super.paintContent(ctx, box);
        String type = type();
        boolean checkbox = type.equals("checkbox");
        if (!checkbox && !type.equals("radio") || computedStyle().get(WebCompat.APPEARANCE).equals("none")) return;
        ctx.canvas().svg((checkbox ? CHECKBOX : RADIO)[(isChecked() ? 1 : 0) + (isEnabled() ? 0 : 2)], 0f, 0f, box.width(), box.height());
    }

    @Override
    public void attributesChanged() {
        repaint();
    }

    @Override
    public void computedChanged(StyleProperty<?> property, @Nullable Object oldValue, @Nullable Object newValue) {
        super.computedChanged(property, oldValue, newValue);
        if (property == WebCompat.APPEARANCE) repaint();
    }
}
