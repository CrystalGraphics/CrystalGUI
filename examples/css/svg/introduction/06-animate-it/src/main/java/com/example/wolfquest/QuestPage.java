package com.example.wolfquest;

import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class QuestPage extends UIElement {

    public QuestPage() {
        UIText title = new UIText("Feed the wolves");
        title.addClass("title");        // CSS can find it by this name

        UIText details = new UIText("Bring 5 bones to the pack.");
        details.addClass("details");

        SvgElement item = SvgElement.parse(CgIO.loadSource("wolfquest:textures/gui/potion.svg"));
        item.addClass("item");

        UIText rewardLabel = new UIText("Reward");
        rewardLabel.addClass("reward-label");

        UIText itemName = new UIText("Healing potion");
        itemName.addClass("item-name");

        UIElement words = new UIElement();
        words.addClass("words");
        words.append(rewardLabel, itemName);

        Button accept = new Button("Accept");
        accept.setId("accept");

        UIElement bottom = new UIElement();
        bottom.addClass("bottom");
        bottom.append(item, words, accept);

        UIElement panel = new UIElement();
        panel.addClass("panel");
        panel.append(title, details, bottom);

        append(panel);
    }
}
