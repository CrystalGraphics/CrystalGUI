package com.crystalgui.harness.scene.rpg;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;

/** The V menu's frame: its tabs, the player's points, and the page that's open. */
final class RpgMenu extends UIElement {

    /** The designs being tried. All of a look is its stylesheet, {@code rpg/<look>.css}: the tree never changes. */
    enum Look {
        ROOM, SCOUTER, HEXAGON;

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    enum Tab {
        STATUS, SKILLS, ABILITIES, FORMS, STYLES, SLOTS, OPTIONS;

        String title() {
            return name().charAt(0) + name().substring(1).toLowerCase(Locale.ROOT);
        }
    }

    private final StatusPage status;
    private final UIElement body = new UIElement();
    private final Map<Tab, Button> tabs = new EnumMap<>(Tab.class);
    private Tab open;

    RpgMenu(SampleFighter fighter) {
        UIElement room = new UIElement().addClass("menu-room");
        this.status = new StatusPage(fighter, room);
        addClass("rpg-menu");
        UIElement strip = new UIElement().addClass("menu-tabs");
        strip.append(StatusPage.text("Q", "keycap"));
        for (Tab tab : Tab.values()) {
            Button button = new Button(tab.title());
            button.addClass("menu-tab");
            button.attachListener(() -> open(tab));
            tabs.put(tab, button);
            strip.append(button);
        }
        strip.append(StatusPage.text("E", "keycap"));

        var points = StatusPage.text("", "menu-points-value");
        UIElement held = new UIElement().addClass("menu-points");
        held.append(new UIElement().addClass("menu-lamp"), points, StatusPage.text("TP", "menu-points-unit"));
        Runnable count = () -> {
            points.setText(StatusPage.number(fighter.points));
            held.toggleClass("spent", fighter.points < fighter.cost(1));
        };
        count.run();
        whileConnected(() -> fighter.changed.connect(count));

        body.addClass("menu-body");
        append(room, body, new UIElement().addClass("menu-head").append(strip, held));
        open(Tab.STATUS);
        look(Look.ROOM);
    }

    void look(Look look) {
        for (Look l : Look.values()) toggleClass("look-" + l.id(), l == look);
    }

    StatusPage status() {
        return status;
    }

    void open(Tab tab) {
        if (tab == open) return;
        open = tab;
        tabs.forEach((t, button) -> button.toggleClass("chosen", t == tab));
        body.removeAll();
        body.append(tab == Tab.STATUS ? status : new UIElement().addClass("unbuilt").append(
                StatusPage.text(tab.title(), "status-name"), StatusPage.text("This page isn't built yet.", "status-race")));
    }

    /** The tab {@code by} along, stopping at the ends. */
    void step(int by) {
        open(Tab.values()[Math.clamp(open.ordinal() + by, 0, Tab.values().length - 1)]);
    }
}
