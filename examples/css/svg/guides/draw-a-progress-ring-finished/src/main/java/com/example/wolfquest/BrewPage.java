package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class BrewPage extends UIElement {

    private final UIText label = new UIText("");
    private int brewed;                                  // how much of the potion is done, from 0 to 100

    public BrewPage() {
        addClass("brew-page");

        SvgElement picture = new SvgElement("wolfquest:textures/gui/brew.svg");
        picture.addClass("picture");

        Button add = new Button("Add an ingredient");
        add.onPressed.connect(() -> show(brewed == 100 ? 0 : brewed + 25));

        append(picture, label, add);
        show(25);
    }

    private void show(int percent) {
        brewed = percent;
        setVariable("--brewed", percent + "px");         // the ring's CSS uses this
        toggleClass("empty", percent == 0);
        toggleClass("ready", percent == 100);
        label.setText(percent == 100 ? "Ready to drink!" : percent + "% brewed");
    }
}
