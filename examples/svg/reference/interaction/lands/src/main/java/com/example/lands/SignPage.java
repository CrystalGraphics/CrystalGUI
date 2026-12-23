package com.example.lands;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class SignPage extends UIElement {

    public SignPage() {
        addClass("sign-page");
        UIText place = new UIText("Where to?");

        SvgElement sign = SvgElement.parse(
                "<svg class=\"sign\" viewBox=\"0 0 240 120\">"
                + "<path fill=\"#5c3b22\" d=\"M115 12 H125 V120 H115 Z\"/>"
                + "<a href=\"wood\"><path fill=\"#8a5a2b\" d=\"M128 24 H40 L20 40 L40 56 H128 Z\"/></a>"
                + "<a href=\"hills\"><path fill=\"#a86f38\" d=\"M112 62 H200 L220 78 L200 94 H112 Z\"/></a>"
                + "</svg>");
        sign.onLink(href -> place.setText("You chose " + href));

        append(sign, place);
    }
}
