package com.example.ordersteps;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/** Where somebody's bread is. The Java is fine: everything that's broken is in the stylesheet. */
public final class OrderPage extends UIElement {

    public OrderPage() {
        addClass("page");

        UIElement bag = box("bag", box("row", new UIText("What's in the bag"), box("arrow")),
                box("list", line("Two loaves of rye", "4.20"), line("Three cinnamon buns", "5.40")));
        bag.onMouseDown.attachListener((el, press) -> bag.toggleClass("open", !bag.hasClass("open")), false, true);

        UIElement paid = box("paid", new UIText("Paid, thank you"));
        Button pay = new Button("Pay 9.60");
        pay.onPressed.connect(() -> paid.toggleClass("shown", !paid.hasClass("shown")));

        Button call = new Button("Call the bakery");
        call.addClass("call");

        append(text("title", "Your bread is on its way"),
                box("road", box("track"), stop("Ordered"), stop("In the oven"), stop("On its way", "here"), stop("Enjoy!"),
                        box("van")),
                bag,
                box("money", pay, paid),
                text("small", "Loading the map"), box("bar", box("fill")),
                call);
    }

    private static UIElement stop(String words, String... more) {
        UIElement stop = box("stop", box("dot"), new UIText(words));
        for (String name : more) {
            stop.addClass(name);
        }
        return stop;
    }

    private static UIElement line(String what, String price) {
        return box("line", new UIText(what), new UIText(price));
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }

    private static UIElement box(String name, UIElement... inside) {
        UIElement box = new UIElement();
        box.addClass(name);
        box.append(inside);
        return box;
    }
}
