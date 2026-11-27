package com.crystalgui.example.furnace;

import com.crystalgui.application.AppContext;
import com.crystalgui.application.state.Replica;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Switch;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.display.ProgressBar;
import com.crystalgui.widget.text.UIText;

/** The furnace's main page: its state read, edited and asked of, on the client. */
final class FurnacePage extends UIElement {

    final Switch lit = new Switch();
    final ProgressBar burn = new ProgressBar();
    final UIText summary = new UIText("");
    final UIText status = new UIText("");
    final UIText hint = new UIText("Light it, then wait for a full burn.");
    final TextField name = new TextField();
    final Button rename = new Button("Rename"), purge = new Button("Purge"), stats = new Button("Stats");

    // docs:begin page
    FurnacePage(AppContext app) {
        addClass("furnace");
        Replica<Furnace> furnace = app.state(FurnaceApp.STATE);

        lit.bindBidirectional(Switch.CHECKED, furnace.edited(f -> f.lit, (f, on) -> f.lit = on));   // edited: the server checks it
        burn.bind(ProgressBar.FRACTION, furnace.value(f -> f.burn));                                 // read
        summary.bind(UIText.TEXT, furnace.value(f -> f.label + ": " + f.smelted + " smelted"));

        purge.onPressed.connect(() -> furnace.send(FurnaceApp.PURGE, null));                        // a command
        rename.onPressed.connect(() -> {
            var call = furnace.call(FurnaceApp.RENAME, name.getText());                             // a call
            rename.setEnabled(false);                                                               // never twice at once
            call.pending().changed.connect((was, now) -> rename.setEnabled(!now));
            call.reply().then(now -> status.setText("Renamed " + now))
                    .onError(e -> status.setText("Refused: " + e.code()));
        });
        stats.onPressed.connect(() -> app.nav().push("stats"));                                     // a page

        append(summary, lit, burn, name, rename, purge, stats, status, hint);
        // a preference is read where the page is, walking out to whoever holds it
        whileConnected(() -> {
            hint.setDisplayed(resolve(FurnaceApp.HINTS));
            return () -> { };
        });
    }
    // docs:end page
}
