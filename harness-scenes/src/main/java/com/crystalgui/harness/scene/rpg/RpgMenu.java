package com.crystalgui.harness.scene.rpg;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/** The V menu's frame: its tabs, the player's points, and the page that's open. */
final class RpgMenu extends UIElement {

    /** The designs being tried. All of a look is its stylesheet, {@code rpg/<sheet>.css}: the tree never changes. */
    enum Look {
        ROOM("room"), SCOUTER("scouter"), HEXAGON("hexagon"), SLASH("slash"),
        /** {@link #SLASH} in the teal room, with none of the world. */
        SLASH_ROOM("slash", "in-room"),
        /** And with the chart behind the fighter, as tall as they are; then with its attributes named. */
        SLASH_CHART("slash", "in-room", "chart-behind"), SLASH_CHART_NAMED("slash", "in-room", "chart-behind", "chart-named"),
        /** {@link #SLASH_CHART_NAMED} in orange. */
        SLASH_EMBER("slash", "in-room", "chart-behind", "chart-named", "ember"),
        /** The chart as the wheel under the fighter's feet, as in {@link #ROOM}, in teal. */
        SLASH_WHEEL("slash", "in-room", "wheel"),
        /** {@link #SLASH_WHEEL}, its floor fading into the world at the horizon. */
        SLASH_HORIZON("slash", "in-room", "wheel", "over-world");

        final String sheet;
        private final List<String> changes;

        Look(String sheet, String... changes) {
            this.sheet = sheet;
            this.changes = List.of(changes);
        }
    }

    enum Tab {
        STATUS, SKILLS, ABILITIES, FORMS, STYLES, SLOTS, OPTIONS;

        /** The class that gives an element this page's icon. */
        String icon() {
            return "page-" + name().toLowerCase(Locale.ROOT);
        }

        String title() {
            return name().charAt(0) + name().substring(1).toLowerCase(Locale.ROOT);
        }
    }

    private final StatusPage status;
    private final UIElement body = new UIElement(), titleIcon = new UIElement().addClass("menu-title-icon");
    private final UIText title = StatusPage.text("", "menu-title-text");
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
            button.addClass("menu-tab").addClass(tab.icon());
            button.attachListener(() -> open(tab));
            tabs.put(tab, button);
            strip.append(button);
        }
        strip.append(StatusPage.text("E", "keycap"));

        var points = StatusPage.text("", "menu-points-value");
        UIElement held = new UIElement().addClass("menu-points");
        held.append(StatusPage.text("Lv. " + fighter.level, "menu-level"), new UIElement().addClass("menu-lamp"), points, StatusPage.text("TP", "menu-points-unit"));
        Runnable count = () -> {
            points.setText(StatusPage.number(fighter.points));
            held.toggleClass("spent", fighter.points < fighter.cost(1));
        };
        count.run();
        whileConnected(() -> fighter.changed.connect(count));

        body.addClass("menu-body");
        append(room, body, new UIElement().addClass("menu-head").append(
                new UIElement().addClass("menu-title").append(title, titleIcon), strip, held));
        open(Tab.STATUS);
        look(Look.ROOM);
    }

    void look(Look look) {
        for (Look l : Look.values()) toggleClass("look-" + l.sheet, l.sheet.equals(look.sheet));
        for (String change : List.of("in-room", "chart-behind", "chart-named", "ember", "wheel", "over-world")) toggleClass(change, look.changes.contains(change));
    }

    StatusPage status() {
        return status;
    }

    void open(Tab tab) {
        if (tab == open) return;
        open = tab;
        tabs.forEach((t, button) -> button.toggleClass("chosen", t == tab));
        title.setText(tab.title()).setVariable("--letters", String.valueOf(tab.title().length()));
        for (Tab t : Tab.values()) titleIcon.toggleClass(t.icon(), t == tab);
        body.removeAll();
        body.append(tab == Tab.STATUS ? status : new UIElement().addClass("unbuilt").append(
                StatusPage.text(tab.title(), "status-name"), StatusPage.text("This page isn't built yet.", "status-race")));
    }

    /** For the scene's own pictures. */
    Button tab(Tab tab) {
        return tabs.get(tab);
    }

    /** The tab {@code by} along, stopping at the ends. */
    void step(int by) {
        open(Tab.values()[Math.clamp(open.ordinal() + by, 0, Tab.values().length - 1)]);
    }
}
