package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class CallPage extends UIElement {

    public CallPage() {
        addClass("page");

        SvgElement projector = new SvgElement("wolfquest:textures/gui/projector.svg");
        projector.addClass("stage-light");

        UIText name = new UIText("Juno");
        name.addClass("name");
        UIElement buttons = new UIElement();
        buttons.addClass("buttons");
        buttons.append(new Button("Talk"), new Button("Hang up"));

        UIElement card = new UIElement();
        card.addClass("card");
        card.append(name, new UIText("Calling from the night train"), buttons);

        append(projector, card);
    }
}
