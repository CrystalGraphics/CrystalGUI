package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

/** A row with a song. Press its name to play it. */
final class Song extends UIElement {

    private final RadioPage page;
    private final SvgElement copy = new SvgElement("wolfquest:textures/gui/copy.svg");
    private final SvgElement download = new SvgElement("wolfquest:textures/gui/download.svg");
    private boolean downloading;

    Song(RadioPage page, String name, String artist) {
        this.page = page;
        addClass("song");

        UIElement bars = new UIElement();
        bars.addClass("bars");
        UIText by = new UIText(artist);
        by.addClass("artist");
        Button title = new Button(name);
        title.addClass("title");
        title.onPressed.connect(() -> page.play(this));
        UIElement words = new UIElement();
        words.addClass("words");
        words.append(title, by);

        append(bars, words,
                tool(copy, "Copy a link", () -> copy.play("copied")),
                tool(download, "Download", this::startDownload));
    }

    private void startDownload() {
        if (!downloading) {
            downloading = true;
            download.play("drop");
            downloaded(0);
        }
    }

    // In a real app, whatever does the downloading calls this. Here, a clock pretends to be it
    private void downloaded(float part) {
        download.setVariable("--done", "" + part);
        if (part >= 1) {
            download.play("done");
            page.ring();
        } else {
            document().scheduler().after(this, 0.25, () -> downloaded(part + 0.125f));
        }
    }

    private static Button tool(SvgElement icon, String does, Runnable action) {
        Button button = new Button();
        button.addClass("tool");
        button.append(icon);
        Tooltip.attach(button, does);
        button.onPressed.connect(action::run);
        return button;
    }
}
