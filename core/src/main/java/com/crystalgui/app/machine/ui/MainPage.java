package com.crystalgui.app.machine.ui;

import java.util.function.IntConsumer;

import com.crystalgui.app.machine.Machine;
import com.crystalgui.app.machine.MachineExample;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.state.Replica;
import com.crystalgui.core.property.ObservableList;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.collection.list.ListRenderer;
import com.crystalgui.widget.collection.list.ListView;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.control.Switch;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;

/**
 * The machine's main page: its settings edited where they are shown, its slots, and a strip asking the server each
 * way there is to ask.
 */
public final class MainPage extends UIElement {

    public final Switch power = new Switch();
    public final Slider throughput = new Slider();
    public final UIText status = new UIText("");
    /** The machine's slots as they arrive: a keyed list, a slot that changes sent alone. */
    public final ObservableList<Machine.Slot> slotRows;
    public final ListView<Machine.Slot> slots;
    public final TextField name = new TextField();
    public final Button rename = new Button("Rename");
    public final Button stats = new Button("Ask stats");
    public final Button announce = new Button("Announce");
    public final Button summary = new Button("Summary by name");
    public final Button blank = new Button("Rename to ''");
    /** What the last answer, event or refusal said. */
    public final UIText result = new UIText("nothing yet");

    /** The page for {@code app}'s machine. */
    public static UIElement build(AppContext app) {
        return new MainPage(app);
    }

    private MainPage(AppContext app) {
        Replica<Machine> m = app.state(MachineExample.STATE);
        addClass("machine-main");
        power.bindBidirectional(Switch.CHECKED, m.edited(x -> x.running, (x, v) -> x.running = v));
        throughput.bindBidirectional(Slider.VALUE, m.edited(x -> x.throughput, (x, v) -> x.throughput = v));
        status.bind(UIText.TEXT, m.value(x -> x.label + ": " + (x.running ? "running" : "stopped") + ", "
                + Math.round(x.progress * 100) + "% of cycle " + (x.cycles + 1)));

        slotRows = m.list(x -> x.slots);
        slots = new ListView<>(slotRows);
        slots.setRenderer(new ListRenderer<>() {
            @Override
            public UIElement createTemplate() {
                return new SlotRow(index -> m.send(MachineExample.TAKE, index));
            }

            @Override
            public void bind(Machine.Slot slot, int index, UIElement template) {
                ((SlotRow) template).show(slot);
            }
        });
        slots.addClass("machine-slots");

        rename.onPressed.connect(() -> rename(m, name.getText()));
        blank.onPressed.connect(() -> rename(m, ""));
        stats.onPressed.connect(() -> m.call(MachineExample.STATS, 3).reply()
                .then(text -> result.setText("stats: " + text))
                .onError(e -> result.setText("refused: " + e.detail())));
        announce.onPressed.connect(() -> m.send(MachineExample.SHOUT, "hello from a viewer"));
        m.on(MachineExample.ANNOUNCE, text -> result.setText("heard: " + text));
        summary.onPressed.connect(() -> app.call(MachineExample.SUMMARY, p -> {
        }).then(out -> result.setText("summary: " + out.getInt("cycles", 0) + " cycles, " + out.getInt("lines", 0) + " lines"))
                .onError(e -> result.setText("refused: " + e.detail())));

        Button engine = new Button("Engine");
        engine.onPressed.connect(() -> app.nav().push("engine"));
        Button streams = new Button("Log");
        streams.onPressed.connect(() -> app.nav().push("streams"));
        Button purge = new Button("Purge");
        purge.onPressed.connect(() -> m.send(MachineExample.PURGE, null));

        append(row(power, new UIText("Throughput"), throughput, purge), status, slots, row(name, rename),
                row(stats, announce, summary, blank), result, row(engine, streams));
    }

    private void rename(Replica<Machine> m, String label) {
        m.call(MachineExample.RENAME, label).reply()
                .then(now -> result.setText("renamed: " + now))
                // a refusal's reason is its code: what the server's handler said
                .onError(e -> result.setText("refused: " + e.code()));
    }

    static UIElement row(UIElement... children) {
        UIElement row = new UIElement();
        row.addClass("machine-row");
        row.append(children);
        return row;
    }

    /** One slot: what it holds, and a button emptying it. */
    private static final class SlotRow extends UIElement {
        private final UIText text = new UIText("");
        private final Button take = new Button("Take");
        private int index = -1;

        SlotRow(IntConsumer taken) {
            addClass("machine-row");
            take.onPressed.connect(() -> {
                if (index >= 0) taken.accept(index);
            });
            append(text, take);
        }

        void show(Machine.Slot slot) {
            index = slot.index;
            text.setText("#" + slot.index + "  " + slot.item + " x " + slot.count);
            take.setEnabled(slot.count > 0);
        }
    }
}
