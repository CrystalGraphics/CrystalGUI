package com.crystalgui.html.element.form;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.svg.SvgPicture;
import com.crystalgui.html.element.HtmlElement;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.text.UIText;
import org.jetbrains.annotations.Nullable;

/** {@code <input>}: a checkbox, a radio button and a slider that can be used; any other kind shows its value. */
public final class HtmlInput extends HtmlElement {

    private static final String TICK = "<path d='M2.6 6.6 5.3 9.2 10.4 3.8' fill='none' stroke='white' stroke-width='1.9'/>";
    private static final int BLUE = 0xFF0075FF, OFF = 0xFFCBCBCB;
    private static final float THUMB = 16f;

    public HtmlInput(HtmlNode node) {
        super(node);
        switch (type()) {
            case "checkbox", "radio" -> {
                set(Attribute.FOCUS_POLICY, FocusPolicy.CLICK);
                events.getGroup(MouseEvent.Up.class).connect(event -> {
                    if (event.getButtonId() == 0 && event.isWasPressTarget()) press();
                });
            }
            case "range" -> {
                set(Attribute.FOCUS_POLICY, FocusPolicy.CLICK);
                events.getGroup(MouseEvent.Down.class).connect(event -> {
                    if (event.getButtonId() != 0 || !isEnabled() || document() == null) return;
                    document().input().setPointerCapture(this);
                    slide(event);
                });
                events.getGroup(MouseEvent.Move.class).connect(event -> {
                    if (document() != null && document().input().pointerCaptureTarget() == this) slide(event);
                });
                events.getGroup(MouseEvent.Up.class).connect(event -> {
                    if (document() != null && document().input().pointerCaptureTarget() == this) document().input().releasePointerCapture();
                });
            }
            case "hidden", "color", "file" -> {
            }
            default -> {
                String says = says(type());
                if (!says.isEmpty()) append(UIText.node(says));
            }
        }
    }

    private String says(String type) {
        String value = attribute("value");
        boolean none = value == null || value.isEmpty();
        return switch (type) {
            case "submit" -> value == null ? "Submit" : value;
            case "reset" -> value == null ? "Reset" : value;
            case "button" -> value == null ? "" : value;
            case "image" -> attribute("alt") != null ? attribute("alt") : value == null ? "Submit" : value;
            case "password" -> none ? hint() : "\u2022".repeat(value.length());
            case "date" -> none ? "mm/dd/yyyy" : date(value);
            case "time" -> none ? "--:-- --" : time(value);
            case "datetime-local" -> none || value.indexOf('T') < 0 ? "mm/dd/yyyy --:-- --"
                    : date(value.substring(0, value.indexOf('T'))) + " " + time(value.substring(value.indexOf('T') + 1));
            case "month" -> none ? "--------- ----" : value;
            case "week" -> none ? "Week --, ----" : value;
            default -> none ? hint() : value;
        };
    }

    private String hint() {
        return attribute("placeholder") == null ? "" : attribute("placeholder");
    }

    private static String date(String value) {
        String[] parts = value.split("-");
        return parts.length == 3 ? parts[1] + "/" + parts[2] + "/" + parts[0] : "mm/dd/yyyy";
    }

    private static String time(String value) {
        String[] parts = value.split(":");
        try {
            int hour = Integer.parseInt(parts[0]);
            return String.format("%02d:%s %s", hour % 12 == 0 ? 12 : hour % 12, parts[1], hour < 12 ? "AM" : "PM");
        } catch (NumberFormatException | IndexOutOfBoundsException no) {
            return "--:-- --";
        }
    }

    /** What a click on it does, or on its label: ticks a checkbox, and turns on a radio button and off the others of its group. */
    public void press() {
        if (!isEnabled()) return;
        if (type().equals("checkbox")) attribute("checked", isChecked() ? null : "");
        if (!type().equals("radio") || isChecked()) return;
        UIElement top = this;
        while (top.parentElement() instanceof HtmlElement around) {
            top = around;
            if (around.html().tag().equals("form")) break;
        }
        String group = attribute("name");
        if (group != null && !group.isEmpty()) letGo(top, group);
        attribute("checked", "");
    }

    private static void letGo(UIElement in, String group) {
        for (UIElement each : in.children()) {
            if (each instanceof HtmlInput radio && radio.type().equals("radio") && group.equals(radio.attribute("name"))) radio.attribute("checked", null);
            letGo(each, group);
        }
    }

    private void slide(MouseEvent event) {
        Box box = box();
        if (box == null) return;
        float at = HtmlBar.clamp((toLocal(event.getPosition().x(), event.getPosition().y()).x - THUMB / 2f) / (box.width() - THUMB), 0f, 1f);
        float least = HtmlBar.number(attribute("min"), 0f), step = HtmlBar.number(attribute("step"), 1f);
        float value = least + at * (most() - least);
        if (step > 0f && !"any".equalsIgnoreCase(attribute("step"))) value = least + Math.round((value - least) / step) * step;
        value = HtmlBar.clamp(value, least, most());
        attribute("value", value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value));
    }

    private float most() {
        return Math.max(HtmlBar.number(attribute("min"), 0f), HtmlBar.number(attribute("max"), 100f));
    }

    /** Where a slider's handle is, from 0 to 1: half way until it is moved. */
    private float slid() {
        float least = HtmlBar.number(attribute("min"), 0f), most = most();
        return most <= least ? 0f : (HtmlBar.clamp(HtmlBar.number(attribute("value"), (least + most) / 2f), least, most) - least) / (most - least);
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
        if (computedStyle().get(WebCompat.APPEARANCE).equals("none")) return;
        CgCanvas canvas = ctx.canvas();
        switch (type) {
            case "checkbox", "radio" -> canvas.svg((type.equals("checkbox") ? CHECKBOX : RADIO)[(isChecked() ? 1 : 0) + (isEnabled() ? 0 : 2)],
                    0f, 0f, box.width(), box.height());
            case "range" -> {
                float at = THUMB / 2f + slid() * (box.width() - THUMB), top = (box.height() - THUMB) / 2f;
                int blue = isEnabled() ? BLUE : OFF;
                HtmlBar.track(canvas, 0f, top + 4f, box.width(), 0f, at / box.width(), blue, 0x80767676);
                HtmlBar.round(canvas, at - THUMB / 2f, top, THUMB, THUMB, THUMB / 2f, blue);
            }
            case "color" -> {
                float right = box.width() - 10f, bottom = box.height() - 12f;
                canvas.fill(5f, 6f, right, bottom, 0xFF777777);
                canvas.fill(6f, 7f, right - 2f, bottom - 2f, colour());
            }
            default -> {
            }
        }
    }

    private int colour() {
        String said = lower(attribute("value"));
        return said.matches("#[0-9a-f]{6}") ? 0xFF000000 | Integer.parseInt(said.substring(1), 16) : 0xFF000000;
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
