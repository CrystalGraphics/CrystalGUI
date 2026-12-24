package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.text.UIText;

/** A rocket that's as high as you've read. */
public final class LaunchPage extends UIElement {

    private static final String[] STORY = {
            "Three. Two. One. There's a roar that you feel in your chest before you hear it, and the ground lets go.",
            "The town is a map now, and then a spot. You look for your house, and can't find it any more.",
            "Two minutes up, the engines stop and fall away. It's so quiet that you can hear the fans.",
            "A pencil drifts out of your pocket. You watch it turn, and nobody says anything for a while.",
            "The sky was blue this morning. Now it's black, in the middle of the day, and full of stars.",
            "Down there is the whole sea at once. It has a round edge.",
            "Somebody opens the good chocolate. It's three days to the moon, but nobody wants to wait for that."};

    public LaunchPage() {
        addClass("page");
        ScrollerView story = new ScrollerView();
        story.addClass("story");
        for (String words : STORY) {
            story.append(new UIText(words));
        }

        UIElement rocket = new UIElement();
        rocket.addClass("rocket");
        UIElement sky = new UIElement();
        sky.addClass("sky");
        sky.append(rocket);
        append(sky, story);
    }
}
