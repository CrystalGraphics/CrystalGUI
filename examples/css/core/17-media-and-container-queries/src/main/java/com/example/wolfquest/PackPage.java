package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class PackPage extends UIElement {

    public PackPage() {
        addClass("pack");

        UIElement profile = new UIElement();
        profile.addClass("profile");
        profile.append(card("🐺", "Fang", 72));

        UIElement party = new UIElement();
        party.addClass("party");
        party.append(card("🦊", "Ash", 45), card("🐻", "Moss", 90), card("🦉", "Luna", 20));

        UIElement places = new UIElement();
        places.addClass("places");
        places.append(profile, party);

        // Each press makes the party's column narrow, or wide again, with the class "tucked"
        Button tuck = new Button("Tuck the party in");
        tuck.addClass("tuck");
        tuck.onPressed.connect(() -> party.toggleClass("tucked", !party.hasClass("tucked")));

        append(text("heading", "Your pack"), places, tuck, text("tip", "Wolves heal while they sleep."));
    }

    // Every card is made here, the same way, wherever it ends up
    private static UIElement card(String picture, String name, int health) {
        UIElement face = new UIElement();
        face.addClass("face");
        face.append(text("picture", picture));

        UIElement fill = new UIElement();
        fill.addClass("fill");
        fill.layout(l -> l.widthPercent(health));
        UIElement bar = new UIElement();
        bar.addClass("bar");
        bar.append(fill);

        UIElement info = new UIElement();
        info.addClass("info");
        info.append(text("name", name), bar, text("stats", "⚔️ 24   🛡️ 11"));

        UIElement card = new UIElement();
        card.addClass("card");
        card.append(face, info);
        return card;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }
}
