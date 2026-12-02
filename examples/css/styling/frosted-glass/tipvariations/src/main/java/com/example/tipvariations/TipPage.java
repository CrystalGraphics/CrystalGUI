package com.example.tipvariations;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public final class TipPage extends UIElement {

    public TipPage() {
        addClass("tip-page");        // the page that gets the glass

        UIText title = new UIText("Tip of the day");
        title.addClass("title");

        append(title, new UIText("Sneak near an edge, and you won't fall off."));
    }
}
