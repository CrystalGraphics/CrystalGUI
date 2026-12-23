package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class ProfilePage extends UIElement {

    private final SvgElement profile = new SvgElement("wolfquest:textures/gui/profile.svg");
    private final UIText name = new UIText("Mira");
    private final UIText about = new UIText("Bakes on Thursdays");

    public ProfilePage() {
        addClass("page");
        profile.addClass("profile");
        name.addClass("name");

        UIElement friends = new UIElement();
        friends.addClass("friends");
        friends.append(
                friend("mira", "Mira", "Bakes on Thursdays"),
                friend("kofi", "Kofi", "Repairs clocks and radios"),
                friend("juno", "Juno", "Plays the cello, loudly"),
                friend("otis", "Otis", "Has a boat, and stories"));

        UIElement words = new UIElement();
        words.addClass("words");
        words.append(name, about, friends);

        append(profile, words);
    }

    // A button with a friend's picture on it
    private Button friend(String file, String who, String line) {
        Button button = new Button("");
        button.addClass("friend");
        button.addClass(file);
        button.onPressed.connect(() -> show(file, who, line));
        return button;
    }

    private void show(String file, String who, String line) {
        name.setText(who);
        about.setText(line);
        profile.image("portrait").href("wolfquest:textures/gui/" + file + ".svg");
    }
}
