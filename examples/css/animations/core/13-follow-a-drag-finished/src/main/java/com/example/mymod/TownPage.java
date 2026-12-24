package com.example.mymod;

import com.crystalgraphics.easing.CgSpringEasing;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.DrivenTimeline;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/** A map with a drawer at the bottom, about a bakery. */
public final class TownPage extends UIElement {

    /** The top of the drawer, which people take hold of. */
    private final Button grip = new Button("Harbour Bakery");
    /** How far the drawer is open, from 0 to 1. */
    private final DrivenTimeline open = new DrivenTimeline(this);

    public TownPage() {
        addClass("page");
        grip.addClass("grip");
        append(box("map"), box("shade"), box("drawer", grip, box("arrow"),
                text("small", "4.6 stars, open until 22:00"),
                box("photos", box("photo boats"), box("photo bun"), box("photo window")),
                text("words", "Cinnamon buns, and a view of the boats. In winter, there's soup."),
                box("line"),
                text("small", "Harbour Road 4"), text("small", "Two minutes from the ferry")));

        DrivenTimeline.publish(this, "--drawer", open);
        open.followDrag(grip, AnimationTimeline.Axis.Y, -320);
        grip.onPressed.connect(() ->
                open.animateTo(open.at() < 0.5f ? 1 : 0, CgSpringEasing.physics(1, 170, 26, 0)));
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }

    /** An element with these classes, with a space between them. */
    private static UIElement box(String names, UIElement... inside) {
        UIElement box = new UIElement();
        for (String name : names.split(" ")) {
            box.addClass(name);
        }
        box.append(inside);
        return box;
    }
}
