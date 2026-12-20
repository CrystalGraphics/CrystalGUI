package com.example.wolfquest;

import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class ScoresPage extends UIElement {

    // Which team a wolf is on. Giving it a name here is what lets CSS read it
    private static final Attribute<String> TEAM = Attribute.of("team", String.class, "");

    private final UIElement rows = new UIElement();
    private final UIText yourPoints = text("points", "395");
    private final UIElement you = row("You", yourPoints, "frost");

    public ScoresPage() {
        addClass("scores");
        you.addClass("you");

        rows.addClass("rows");
        rows.append(row("Luna", text("points", "980"), "frost captain"),
                row("Ash", text("points", "870"), "ember captain"),
                row("Fang", text("points", "640"), "frost"),
                row("Moss", text("points", "410"), "ember"),
                you,
                row("Pip", text("points", "95"), "ember"));

        Button win = new Button("Win a round");
        win.addClass("win");
        win.onPressed.connect(this::winRound);

        append(text("heading", "Top wolves"), rows, win);
    }

    // You overtake whoever is above you: your row moves up one, and you get a few more points than they have
    private void winRound() {
        int place = rows.indexOf(you);
        if (place == 0) {
            return;
        }
        UIText theirs = (UIText) rows.children().get(place - 1).querySelector(".points");
        yourPoints.setText(String.valueOf(Integer.parseInt(theirs.getText()) + 25));
        rows.remove(you);
        rows.insertAt(place - 1, you);
    }

    private static UIElement row(String name, UIText points, String team) {
        UIElement row = new UIElement();
        row.addClass("row");
        row.set(TEAM, team);
        row.append(text("name", name), points);
        return row;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }
}
