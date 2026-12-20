package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class RewardPage extends UIElement {

    public RewardPage() {
        addClass("stage");

        UIElement rays = new UIElement();
        rays.addClass("rays");                        // the light behind everything

        UIElement stars = new UIElement();
        stars.addClass("stars");
        for (int i = 0; i < 6; i++) {
            stars.append(text("star", "⭐"));
        }

        UIElement reward = new UIElement();
        reward.addClass("reward");
        reward.append(text("sword", "🗡️"), text("rank", "LEGENDARY"), text("name", "Moonfang"));

        Button present = new Button("🎁");
        present.addClass("present");

        Button claim = new Button("Claim");
        claim.addClass("claim");

        append(rays, stars, reward, present);

        // Open the present: the whole page gets the class "open", and the Claim button is added to it
        present.onPressed.connect(() -> {
            addClass("open");
            append(claim);
        });

        // Wrap it up again, so you can watch it as often as you like
        claim.onPressed.connect(() -> {
            removeClass("open");
            remove(claim);
        });
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }
}
