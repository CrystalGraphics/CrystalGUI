package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;

public final class AwardPage extends UIElement {

    public AwardPage() {
        addClass("page");

        SvgElement award = new SvgElement("wolfquest:textures/gui/award.svg");
        award.addClass("award");

        // Puts the drawing's clock back to its start
        Button again = new Button("Again");
        again.onPressed.connect(() -> award.setCurrentTime(0));

        append(award, again);
    }
}
