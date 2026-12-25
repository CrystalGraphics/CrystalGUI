package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.text.UIText;
import org.joml.Vector2f;

/** The weather in four towns. The Java says which town, what time it is, and where the pointer is. */
public final class WeatherPage extends UIElement {

    /** Class, name, weather, and the hour it is there. */
    private static final String[][] TOWNS = {
            {"bergen", "Bergen", "6°, rain", "15"},
            {"sapporo", "Sapporo", "-4°, snow", "9"},
            {"lisbon", "Lisbon", "21°, clear", "13"},
            {"nairobi", "Nairobi", "17°, clear night", "22"}};

    private final UIText name = text("name", "");
    private final UIText weather = text("weather", "");
    private final UIText clock = text("clock", "");
    private final UIElement choices = box("choices");
    private final Slider slider = new Slider();

    public WeatherPage() {
        addClass("page");
        UIElement scene = box("scene", box("sky"), box("patch"), box("patch"), box("patch"), box("dusk"), box("night"),
                box("sun"), box("far"));
        for (String[] town : TOWNS) {
            scene.append(box("town town-" + town[0], box("houses"), box("windows")));
        }
        scene.append(box("street", box("ground"), box("lamps")), box("rain", box("drops back"), box("drops middle"), box("drops front")),
                box("rings", box("ring"), box("ring"), box("ring"), box("ring"), box("ring"), box("ring")),
                box("snow", box("sway", box("flakes back")), box("sway", box("flakes middle")), box("sway", box("flakes front"))));

        for (int i = 0; i < TOWNS.length; i++) {
            int to = i;
            UIElement choice = box("choice", text("choice-words", TOWNS[i][1]));
            choice.onMouseDown.connect(press -> go(to));
            choices.append(choice);
        }
        slider.setRange(0, 24);
        slider.attachListener(hour -> time(hour));
        append(scene, box("words", name, weather), choices, box("hours", slider, clock));

        // From -1 at one edge of the page to 1 at the other
        onMouseMove.connect(move -> {
            Vector2f spot = toLocal(move.getPosition().x(), move.getPosition().y());
            setVariable("--x", "" + (spot.x / box().width() * 2 - 1));
            setVariable("--y", "" + (spot.y / box().height() * 2 - 1));
        });
        go(2);
    }

    private void go(int to) {
        for (int i = 0; i < TOWNS.length; i++) {
            toggleClass(TOWNS[i][0], i == to);
            choices.children().get(i).toggleClass("on", i == to);
        }
        name.setText(TOWNS[to][1]);
        weather.setText(TOWNS[to][2]);
        slider.setValue(Float.parseFloat(TOWNS[to][3]));
        time(slider.getValue());
    }

    private void time(float hour) {
        setVariable("--hour", "" + hour);
        clock.setText(String.format("%02d:%02d", (int) hour % 24, (int) (hour * 60) % 60));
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
