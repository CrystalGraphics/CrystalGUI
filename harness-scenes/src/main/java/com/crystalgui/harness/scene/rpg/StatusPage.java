package com.crystalgui.harness.scene.rpg;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/** Status: what the player raises on the left, the fighter in the middle, and what those add up to on the right. */
final class StatusPage extends UIElement {

    private static final int[] AMOUNTS = {1, 10, 25};

    private final SampleFighter fighter;
    final FighterStage stage;
    private final UIText battlePower = text("", "status-power"), cost = text("", "status-cost");
    private final List<Row> rows = new ArrayList<>();
    private final List<Button> amounts = new ArrayList<>();
    private int amount = 10;

    StatusPage(SampleFighter fighter) {
        this.fighter = fighter;
        this.stage = new FighterStage(fighter);
        addClass("status");
        append(stage, left(), right());
        refresh();
        whileConnected(() -> fighter.changed.connect(this::refresh));
    }

    private UIElement left() {
        UIElement who = new UIElement().addClass("status-who");
        UIText name = text("", "status-name");
        fit(name, fighter.name);
        who.append(name, text(fighter.race + ", level " + fighter.level, "status-race"));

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
        UIElement plate = new UIElement().addClass("plate");
        plate.append(text("Attributes", "plate-title"));
        for (SampleFighter.Attribute a : fighter.attributes) {
            Row row = new Row(a);
            rows.add(row);
            plate.append(row);
        }
        UIElement foot = new UIElement().addClass("status-foot");
        foot.append(choose, cost);
        plate.append(foot);
        return new UIElement().addClass("status-side").addClass("status-left").append(who, plate);
    }

    private UIElement right() {
        UIElement power = new UIElement().addClass("status-who");
        power.append(battlePower, text("Battle Power", "status-race"));

        UIElement plate = new UIElement().addClass("plate");
        plate.append(text("Resources", "plate-title"));
        for (SampleFighter.Resource r : fighter.resources) {
            UIElement head = new UIElement().addClass("resource-head");
            head.append(text(r.name(), "resource-name"), text("+" + r.regen(), "status-hint"),
                    text(number(r.value()), "resource-value"), text("/ " + number(r.max()), "resource-max"));
            UIElement bar = new UIElement().addClass("resource-bar");
            bar.append(new UIElement().addClass("resource-fill").setVariable("--full", String.valueOf((float) r.value() / r.max())));
            plate.append(new UIElement().addClass("resource").append(head, bar));
        }
        UIElement stats = new UIElement().addClass("stats");
        for (SampleFighter.Stat s : fighter.stats) {
            stats.append(new UIElement().addClass("stat").append(text(s.value(), "stat-value"), text(s.name(), "status-hint")));
        }
        plate.append(stats);
        return new UIElement().addClass("status-side").addClass("status-right").append(power, plate);
    }

    private void refresh() {
        for (int i = 0; i < AMOUNTS.length; i++) amounts.get(i).toggleClass("chosen", AMOUNTS[i] == amount);
        for (Row row : rows) row.refresh();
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
        fit(battlePower, number(fighter.battlePower(buys ? gain : 0)));
        price(shown && gain > 0 ? gain : amount);
        battlePower.toggleClass("raised", buys);
        for (Row row : rows) row.toggleClass("previewed", buys && row.attribute == attribute);
    }

    /** One attribute: its colour, name and value, and the button that raises it. */
    private final class Row extends UIElement {
        private final SampleFighter.Attribute attribute;
        private final UIText value = text("", "row-value"), next = text("", "row-next");
        final Button raise = new Button("");

        Row(SampleFighter.Attribute attribute) {
            this.attribute = attribute;
            addClass("row");
            UIElement colour = new UIElement().addClass("row-colour");
            // Registry data: a mod may register an attribute in any colour
            StyleGroup.inlinePipeline(colour.getStyle().getGeneralGroup(), g -> g.backgroundColor(attribute.argb));
            raise.addClass("row-raise");
            raise.attachListener(() -> {
                fighter.buy(attribute, amount);
                preview(attribute, true);
            });
            raise.onMouseEnter.attachListener((e, event) -> preview(attribute, true), false, true);
            raise.onMouseLeave.attachListener((e, event) -> preview(attribute, false), false, true);
            raise.onFocus.attachListener((e, event) -> preview(attribute, true), false, true);
            raise.onBlur.attachListener((e, event) -> preview(attribute, false), false, true);
            append(colour, text(attribute.name, "row-name"), value, next, raise);
        }

        void refresh() {
            value.setText(String.valueOf(attribute.value));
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

    static String number(int n) {
        return String.format(Locale.ROOT, "%,d", n);
    }
}
