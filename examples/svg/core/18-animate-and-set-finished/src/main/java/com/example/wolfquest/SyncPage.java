package com.example.wolfquest;

import com.crystalgraphics.svg.anim.SvgAnimation;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class SyncPage extends UIElement {

    private final SvgElement spinner = new SvgElement("wolfquest:textures/gui/spinner.svg");
    private final UIText words = new UIText("Fetching your photos...");

    public SyncPage() {
        addClass("page");
        spinner.addClass("spinner");
        words.addClass("words");

        // A small one in a row. It's only a background
        UIElement icon = new UIElement();
        icon.addClass("icon");
        UIElement row = new UIElement();
        row.addClass("row");
        row.append(icon, new UIText("harbour-at-night.png"));

        Button finish = new Button("It's done");
        finish.onPressed.connect(this::done);

        append(spinner, words, row, finish);
    }

    private void done() {
        spinner.find("dots").append(
                SvgAnimation.animate("opacity").values("1", "0").dur("0.4s").freeze(true));
        words.setText("All 24 photos are here");
    }
}
