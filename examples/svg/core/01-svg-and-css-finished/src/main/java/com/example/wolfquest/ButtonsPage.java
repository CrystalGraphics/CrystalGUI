package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.svg.SvgElement;

import java.util.ArrayList;
import java.util.List;

public final class ButtonsPage extends UIElement {

    private final UIElement row = new UIElement();
    private final List<Button> buttons = new ArrayList<>();

    public ButtonsPage() {
        addClass("page");
        row.addClass("row");

        add("flame");
        add("drop");
        add("bolt");
        add("leaf");
        add("sun");
        add("moon");

        Checkbox off = new Checkbox("Switched off");
        off.attachListener(on -> buttons.forEach(button -> button.setEnabled(!on)));

        append(row, off);
    }

    // A button with the drawing textures/gui/<icon>.svg in it
    private void add(String icon) {
        Button button = new Button();
        button.addClass("tool");
        button.append(new SvgElement("wolfquest:textures/gui/" + icon + ".svg"));
        button.onPressed.connect(() -> choose(button));

        buttons.add(button);
        row.append(button);
    }

    // Gives the pressed button the class "chosen", and takes it from the others
    private void choose(Button pressed) {
        buttons.forEach(button -> button.toggleClass("chosen", button == pressed));
    }
}
