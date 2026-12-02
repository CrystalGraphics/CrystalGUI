package com.example.wolfquest;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.text.UIText;

public final class QuestPage extends UIElement {

    private final UIElement progress = new UIElement();
    private int accepted = 0;

    public QuestPage() {
        addClass("board");

        UIText heading = new UIText("Wolf quests");
        heading.setId("heading");

        UIElement feedPanel = questPanel("Feed the wolves", "Bring 5 bones to the pack.", 10);
        UIElement findPanel = questPanel("Find the lost wolf", "Follow its tracks into the forest.", 5);
        findPanel.addClass("new");                                   // this whole quest is new
        feedPanel.querySelector(".item-name").addClass("new");       // this quest isn't new, but its reward is

        UIElement quests = new UIElement();
        quests.setId("quests");
        quests.append(feedPanel, findPanel);

        progress.addClass("progress");

        UIElement bar = new UIElement();
        bar.addClass("bar");
        bar.append(progress);

        TextField name = new TextField();
        name.addClass("name");
        name.setPlaceholder("Name your wolf");
        name.setPlaceholderShownUnfocused(true);
        name.attachListener(wolf -> heading.setText(wolf.isEmpty() ? "Wolf quests" : wolf + "'s quests"));

        Checkbox hide = new Checkbox("Hide accepted quests");

        UIElement options = new UIElement();
        options.addClass("options");
        options.append(name, hide);

        append(heading, quests, bar, options, new UIText("Come back tomorrow."));
    }

    // One quest's panel, like the Introduction's: its title, its details, and a row with the reward and Accept
    private UIElement questPanel(String quest, String task, int emeralds) {
        UIText title = new UIText(quest);
        title.addClass("title");

        UIText details = new UIText(task);
        details.addClass("details");

        ItemView item = new ItemView(CgItemStack.of("minecraft:emerald", emeralds));
        item.addClass("item");

        UIText rewardLabel = new UIText("Reward");
        rewardLabel.addClass("reward-label");

        UIText itemName = new UIText("Emeralds");
        itemName.addClass("item-name");

        UIElement words = new UIElement();
        words.addClass("words");
        words.append(rewardLabel, itemName);

        Button accept = new Button("Accept");
        accept.addClass("accept");        // a class, because each panel has its own button

        UIElement bottom = new UIElement();
        bottom.addClass("bottom");
        bottom.append(item, words, accept);

        UIElement panel = new QuestPanel();
        panel.append(title, details, bottom);

        accept.onPressed.connect(() -> {
            panel.addClass("accepted");
            accept.setEnabled(false);
            accepted++;
            progress.layout(l -> l.widthPercent(accepted * 50));
        });
        return panel;
    }
}
