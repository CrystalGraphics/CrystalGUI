package com.example.wolfquest;

import com.crystalgui.application.nav.Navigator;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class RulesPage extends UIElement {

    public RulesPage() {
        addClass("board");

        UIText heading = new UIText("Pack rules");
        heading.setId("heading");

        UIText first = new UIText("Never howl before sunrise.");
        UIText second = new UIText("Share every bone.");

        Button back = new Button("Back");
        back.addClass("back");
        back.onPressed.connect(() -> Navigator.of(this).back());

        append(heading, first, second, back);
    }
}
