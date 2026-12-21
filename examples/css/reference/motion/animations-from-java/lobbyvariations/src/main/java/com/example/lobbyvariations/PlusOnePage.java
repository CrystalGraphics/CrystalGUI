package com.example.lobbyvariations;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class PlusOnePage extends UIElement {

    private int players = 7;

    public PlusOnePage() {
        addClass("lobby-page");

        UIElement spinner = new UIElement();
        spinner.addClass("spinner");
        UIElement searching = new UIElement();
        searching.addClass("searching");
        searching.append(spinner, new UIText("Finding a game"));

        UIText count = new UIText(players + " of 10 players");
        count.addClass("count");

        Button hold = new Button("Pause");
        Button join = new Button("Someone joins");
        UIElement buttons = new UIElement();
        buttons.addClass("buttons");
        buttons.append(hold, join);

        UIElement countRow = new UIElement();
        countRow.addClass("count-row");
        countRow.append(count);

        append(searching, countRow, buttons);

        // Pause holds the ring's animation where it is, and Play runs it on from there
        hold.onPressed.connect(() -> {
            for (Animation spin : spinner.getAnimations()) {
                if (spin.playState() == Animation.PlayState.PAUSED) {
                    spin.play();
                    hold.setText("Pause");
                } else {
                    spin.pause();
                    hold.setText("Play");
                }
            }
        });

        // A new count, and the +1 of the row's ::after rising and fading above it
        join.onPressed.connect(() -> {
            if (players == 10) {
                return;
            }
            players++;
            count.setText(players + " of 10 players");
            countRow.animate(new KeyframeEffect(countRow, "::after",
                    Keyframe.indexed()
                            .values("opacity", "1", "1", "0")
                            .values("transform", "translateY(0px)", "translateY(-18px)")
                            .build(),
                    EffectTiming.of(800)));
        });
    }
}
