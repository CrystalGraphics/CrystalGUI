package com.crystalgui.app.machine.ui;

import com.crystalgui.app.machine.Machine;
import com.crystalgui.app.machine.MachineExample;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.state.Replica;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.text.UIText;

/** The machine's engine: its load edited, its temperature read, a restart asked once it stalls. */
public final class EnginePage extends UIElement {

    public final Slider load = new Slider();
    public final UIText reading = new UIText("");
    public final Button restart = new Button("Restart");

    /** The page for {@code app}'s machine. */
    public static UIElement build(AppContext app) {
        return new EnginePage(app);
    }

    private EnginePage(AppContext app) {
        Replica<Machine> m = app.state(MachineExample.STATE);
        addClass("machine-engine");
        load.bindBidirectional(Slider.VALUE, m.edited(x -> x.engine.load, (x, v) -> x.engine.load = v));
        reading.bind(UIText.TEXT, m.value(x -> (x.engine.stalled ? "stalled at " : "running at ")
                + Math.round(x.engine.temperature * 100) + "% heat"));
        m.value(x -> x.engine.stalled).changed.connect((was, stalled) -> restart.setEnabled(Boolean.TRUE.equals(stalled)));
        restart.setEnabled(false);
        restart.onPressed.connect(() -> m.send(MachineExample.RESTART, null));
        Button back = new Button("Back");
        back.onPressed.connect(() -> app.nav().back());
        append(MainPage.row(new UIText("Load"), load), reading, MainPage.row(restart, back));
    }
}
