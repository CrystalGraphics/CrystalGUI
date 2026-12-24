package com.example.mymod;

import com.crystalgui.style.animation.DrivenTimeline;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.Drag;

/** A knob that stays where you turn it. Drag up for louder. */
public final class KnobPage extends UIElement {

    public KnobPage() {
        addClass("page");
        UIElement mark = new UIElement();
        mark.addClass("mark");
        UIElement knob = new UIElement();
        knob.addClass("knob");
        knob.append(mark);
        UIElement level = new UIElement();
        level.addClass("level");
        append(knob, level);

        DrivenTimeline volume = new DrivenTimeline(this);
        DrivenTimeline.publish(this, "--volume", volume);
        volume.follow(0.3f);

        knob.onMouseDown.attachListener((el, press) -> {
            float from = volume.at();
            Drag.start(knob, press.getPosition().x(), press.getPosition().y(), new Drag.Listener() {
                @Override
                public void onDragUpdate(float x, float y, float startX, float startY, float across, float down) {
                    volume.follow(Math.max(0, Math.min(1, from - down / 200)));
                }
            }).measuredIn(this);
        }, false, true);
    }
}
