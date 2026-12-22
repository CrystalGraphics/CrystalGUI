package com.crystalgui.harness.scene.rpg;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.text.UIText;

/**
 * Status: the fighter, what the player raises, and what those add up to. Its parts lie side by side in the tree and each
 * look's stylesheet places them, so a look can put any of them anywhere.
 */
final class StatusPage extends UIElement {

    private static final int[] AMOUNTS = {1, 10, 25};

    private final SampleFighter fighter;
    final FighterStage stage;
    private final AttributeChart chart;
    private final UIText battlePower = text("", "status-power"), cost = text("", "status-cost");
    private final List<Row> rows = new ArrayList<>();
    private final List<Button> amounts = new ArrayList<>();
    private int amount = 10;

    StatusPage(SampleFighter fighter, UIElement room) {
        this.fighter = fighter;
        this.stage = new FighterStage(fighter, room);
        addClass("status");
        chart = new AttributeChart(fighter, "status-radar");
        UIElement charts = new UIElement().addClass("status-chart");
        charts.append(chart.next, chart.now);
        for (int i = 0; i < fighter.attributes.size(); i++) {
            SampleFighter.Attribute a = fighter.attributes.get(i);
            UIText label = text(a.alias, "chart-label");
            label.setVariable("--at", 360f * i / fighter.attributes.size() + "deg").setVariable("--stat", hex(a.argb));
            charts.append(label);
        }
        append(charts, stage, who(), power(), attributes(), foot(), scroller("resources", resources()), scroller("stats", stats()));
        refresh();
        whileConnected(() -> fighter.changed.connect(this::refresh));
    }

    private UIElement who() {
        UIText name = text("", "status-name");
        fit(name, fighter.name);
        return new UIElement().addClass("status-who").append(name,
                text("Level " + fighter.level + " " + fighter.race + ", " + fighter.rank, "status-race"),
                text(fighter.race + ", " + fighter.rank, "status-kind"));
    }

    private UIElement power() {
        return new UIElement().addClass("status-reading").append(battlePower, text("Battle Power", "status-race"));
    }

    private UIElement attributes() {
        UIElement list = new UIElement().addClass("attributes");
        for (SampleFighter.Attribute a : fighter.attributes) {
            Row row = new Row(a);
            rows.add(row);
            list.append(row);
        }
        return list;
    }

    private UIElement foot() {
        UIElement choose = new UIElement().addClass("status-amounts");
        choose.append(text("Upgrade by", "status-hint"));
        for (int n : AMOUNTS) {
            Button button = new Button(String.valueOf(n));
            button.addClass("status-amount");
            button.attachListener(() -> {
                amount = n;
                refresh();
            });
            amounts.add(button);
            choose.append(button);
        }
        return new UIElement().addClass("status-foot").append(choose, cost);
    }

    private UIElement resources() {
        UIElement list = new UIElement().addClass("resources");
        for (SampleFighter.Resource r : fighter.resources) {
            UIElement head = new UIElement().addClass("resource-head");
            head.append(text(r.name(), "resource-name"), text("+" + r.regen(), "status-hint"),
                    text(number(r.value()), "resource-value"), text("/ " + number(r.max()), "resource-max"));
            UIElement bar = new UIElement().addClass("resource-bar");
            bar.append(new UIElement().addClass("resource-fill").setVariable("--full", String.valueOf((float) r.value() / r.max())));
            list.append(new UIElement().addClass("resource").append(head, bar));
        }
        return list;
    }

    private UIElement stats() {
        UIElement list = new UIElement().addClass("stats");
        for (SampleFighter.Stat s : fighter.stats) {
            list.append(new UIElement().addClass("stat").append(text(s.value(), "stat-value"), text(s.name(), "status-hint")));
        }
        return list;
    }

    /** A list a mod can add to: it scrolls once a look gives it a height, and is placed by its {@code <name>-scroll}. */
    private static ScrollerView scroller(String name, UIElement list) {
        ScrollerView scroller = new ScrollerView();
        scroller.addClass(name + "-scroll");
        scroller.append(list);
        return scroller;
    }

    private void refresh() {
        for (int i = 0; i < AMOUNTS.length; i++) amounts.get(i).toggleClass("chosen", AMOUNTS[i] == amount);
        for (Row row : rows) row.refresh();
        chart.refresh();
        fit(battlePower, number(fighter.battlePower(0)));
        price(amount);
    }

    /** Shows {@code words} on one line of the column: {@code --letters} is what the stylesheet sizes them by. */
    private static void fit(UIText text, String words) {
        text.setText(words).setVariable("--letters", String.valueOf(words.length()));
    }

    private void price(int gain) {
        int price = fighter.cost(gain);
        cost.setText("+" + gain + " costs " + number(price) + " TP");
        cost.toggleClass("short", price > fighter.points);
    }

    /** One at a time: a row pointed at takes the preview from one that has the focus. */
    private void preview(SampleFighter.Attribute attribute, boolean shown) {
        boolean buys = shown && fighter.canBuy(attribute, amount);
        int gain = fighter.gain(attribute, amount);
        stage.preview(buys ? attribute : null, gain);
        chart.preview(buys ? attribute : null, gain);
        fit(battlePower, number(fighter.battlePower(buys ? gain : 0)));
        price(shown && gain > 0 ? gain : amount);
        battlePower.toggleClass("raised", buys);
        for (Row row : rows) row.toggleClass("previewed", buys && row.attribute == attribute);
    }

    /** One attribute: its colour, name and value, and the button that raises it. */
    private final class Row extends UIElement {
        private final SampleFighter.Attribute attribute;
        private final UIText value = text("", "row-value"), next = text("", "row-next"), xpText = text("", "row-xp-text");
        private final UIElement xp = new UIElement().addClass("row-xp");
        final Button raise = new Button("");

        Row(SampleFighter.Attribute attribute) {
            this.attribute = attribute;
            addClass("row");
            // Registry data: a mod may register an attribute in any colour
            setVariable("--stat", hex(attribute.argb));
            raise.addClass("row-raise");
            raise.attachListener(() -> {
                fighter.buy(attribute, amount);
                preview(attribute, true);
            });
            raise.onMouseEnter.attachListener((e, event) -> preview(attribute, true), false, true);
            raise.onMouseLeave.attachListener((e, event) -> preview(attribute, false), false, true);
            raise.onFocus.attachListener((e, event) -> preview(attribute, true), false, true);
            raise.onBlur.attachListener((e, event) -> preview(attribute, false), false, true);
            append(new UIElement().addClass("row-colour"), text(attribute.name, "row-name"), value, next, raise, xp, xpText);
        }

        void refresh() {
            value.setText(String.valueOf(attribute.value));
            xp.setVariable("--full", String.valueOf(Math.min(1f, (float) attribute.xp / attribute.xpNeeded())));
            xpText.setText(number(attribute.xp) + " / " + number(attribute.xpNeeded()) + " XP");
            int gain = fighter.gain(attribute, amount);
            next.setText(String.valueOf(attribute.value + gain));
            raise.setText(gain > 0 ? "+" + gain : "Max");
            raise.setEnabled(fighter.canBuy(attribute, amount));
        }
    }

    /** For the scene's own pictures. */
    Button raiseButton(int row) {
        return rows.get(row).raise;
    }

    Button amountButton(int i) {
        return amounts.get(i);
    }

    static UIText text(String text, String name) {
        UIText made = new UIText(text);
        made.addClass(name);
        return made;
    }

    private static String hex(int argb) {
        return String.format(Locale.ROOT, "#%06x", argb & 0xFFFFFF);
    }

    static String number(int n) {
        return String.format(Locale.ROOT, "%,d", n);
    }
}
