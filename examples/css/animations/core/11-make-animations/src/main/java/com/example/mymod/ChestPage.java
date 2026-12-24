package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;
import org.joml.Vector2f;

import java.util.HashMap;
import java.util.Map;

public final class ChestPage extends UIElement {

    private static final String[] LOOT = {"key", "potion", "ruby", "map", "lantern", "purse"};

    private final UIElement chest = box("chest");
    private final UIText count = new UIText("0");
    private final UIElement bag = box("bag");
    /** What's still in the chest, by its name. */
    private final Map<String, UIElement> left = new HashMap<>();
    private int carried;

    public ChestPage() {
        addClass("page");
        count.addClass("count");
        bag.append(count);

        Button all = new Button("Take all");
        all.onPressed.connect(() -> takeAll());
        Button fill = new Button("Fill it again");
        fill.onPressed.connect(() -> fill());

        append(chest, box("bottom", all, fill, bag));
        fill();
    }

    /** Somebody pressed something in the chest. Its name is "key", "potion" and so on. */
    private void take(String name) {
    }

    private void takeAll() {
    }

    /** Puts all six back, and empties the backpack. Not while one is still on its way. */
    private void fill() {
        boolean flying = carried + left.size() < LOOT.length;
        if (flying && !chest.children().isEmpty()) {
            return;
        }
        chest.removeAll();
        left.clear();
        for (String name : LOOT) {
            UIElement item = box("item " + name);
            item.onMouseDown.attachListener((el, press) -> {
                if (left.containsKey(name)) {
                    take(name);
                }
            }, false, true);
            left.put(name, item);
            chest.append(item);
        }
        carried = 0;
        count.setText("0");
    }

    /** The place in the chest is empty now. */
    private void takeOut(String name) {
        left.remove(name).addClass("empty");
    }

    /** A spot, written as CSS has it: "120px 80px". */
    private static String px(Vector2f spot) {
        return spot.x + "px " + spot.y + "px";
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
