package com.example.tipvariations;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public final class PanelPage extends UIElement {

    public PanelPage() {
        addClass("tip-page");        // the page that gets the glass

        UIText title = new UIText("Tip of the day");
        title.addClass("title");

        UIElement colours = new UIElement();
        colours.addClass("colours");        // the red and yellow background

        UIElement panel = new UIElement();
        panel.addClass("panel");            // the panel that gets its own glass
        panel.append(new UIText("Sneak near an edge, and you won't fall off."));

        colours.append(panel);              // puts the panel in front of the background
        append(title, colours);
    }
}
