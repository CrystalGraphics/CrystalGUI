package com.example.brew;

import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class BrewPage extends UIElement {

    private final UIText label = new UIText("");
    private int brewed;                                        // how much of the potion is done, from 0 to 100

    public BrewPage() {
        addClass("brew-page");

        SvgShape track = SvgShape.circle(60, 60, 50);          // the dark ring, which never changes
        track.addClass("track");

        SvgShape ring = SvgShape.circle(60, 60, 50);           // the gold ring in front of it, which fills up
        ring.addClass("ring");

        SvgShape potion = SvgShape.path("M48 62 L41 76 Q38 82 45 82 H75 Q82 82 79 76 L72 62 Z");
        potion.addClass("potion");

        SvgShape bottle = SvgShape.path("M50 36 H70 M53 36 V54 L41 76 Q38 82 45 82 H75 Q82 82 79 76 L67 54 V36");
        bottle.addClass("bottle");

        SvgElement picture = new SvgElement().viewBox(0, 0, 120, 120);
        picture.addClass("picture");
        picture.append(track).append(ring).append(potion).append(bottle);

        Button add = new Button("Add an ingredient");
        add.onPressed.connect(() -> show(brewed == 100 ? 0 : brewed + 25));

        append(picture, label, add);
        show(25);
    }

    private void show(int percent) {
        brewed = percent;
        setVariable("--brewed", percent + "px");               // the ring's CSS uses this
        toggleClass("ready", percent == 100);
        label.setText(percent == 100 ? "Ready to drink!" : percent + "% brewed");
    }
}
