package com.crystalgui.html.element.form;

import com.crystalgui.html.element.HtmlElement;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.text.UIText;

/** {@code <input>}: a checkbox and a radio button that can be pressed; any other kind shows its value. */
public final class HtmlInput extends HtmlElement {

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
}
