package com.crystalgui.app.machine.ui;

import com.crystalgui.app.machine.Machine;
import com.crystalgui.app.machine.MachineExample;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.state.RowWindow;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.collection.list.ListRenderer;
import com.crystalgui.widget.collection.list.ListView;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/** The machine's log, as long as it grows: a window of it at a time, the rows the list shows and no others. */
public final class StreamsPage extends UIElement {

    public final RowWindow.Rows<Machine.Line> rows;
    public final ListView<Machine.Line> log;

    /** The page for {@code app}'s machine. */
    public static UIElement build(AppContext app) {
        return new StreamsPage(app);
    }

    private StreamsPage(AppContext app) {
        addClass("machine-streams");
        rows = MachineExample.LOG.rows(app);
        log = new ListView<>(rows.model());
        log.setRenderer(new ListRenderer<>() {
            @Override
            public UIElement createTemplate() {
                return new UIText("");
            }

            @Override
            public void bind(Machine.Line line, int index, UIElement template) {
                ((UIText) template).setText(line == null ? "#" + index + "  ..." : "#" + line.index + "  " + line.text);
            }
        });
        log.addClass("machine-log");
        rows.follow(log);
        Button back = new Button("Back");
        back.onPressed.connect(() -> app.nav().back());
        append(log, back);
    }
}
