package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

import java.util.ArrayList;
import java.util.List;

public final class RewardsPage extends UIElement {

    private final UIElement row = new UIElement();
    private final Button claim = new Button("Claim");
    private final List<UIElement> days = new ArrayList<>();
    private int today;

    public RewardsPage() {
        addClass("page");
        UIText title = new UIText("Come back tomorrow for more");
        title.addClass("title");
        row.addClass("row");
        claim.addClass("claim");
        claim.onPressed.connect(this::claim);
        append(title, row, claim);

        add("coin", "200 coins");
        add("key", "Vault key");
        add("gem", "40 gems");
        add("shield", "Crown shield");
        add("chest", "Epic chest");
        days.get(0).addClass("today");
    }

    // A day's reward is the drawing textures/gui/<name>.svg, with words under it
    private void add(String name, String words) {
        UIText number = new UIText("Day " + (days.size() + 1));
        number.addClass("number");
        SvgElement picture = new SvgElement("wolfquest:textures/gui/" + name + ".svg");
        picture.addClass("picture");
        UIText what = new UIText(words);
        what.addClass("what");

        UIElement day = new UIElement();
        day.addClass("day");
        day.append(number, picture, what);
        days.add(day);
        row.append(day);
    }

    private void claim() {
        days.get(today).removeClass("today").addClass("claimed");
        today++;
        if (today < days.size()) {
            days.get(today).addClass("today");
        }
        claim.setEnabled(today < days.size());
    }
}
