package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

/** Three files on their way to a friend. Nothing is really sent: a clock pretends to be the network. */
public final class SendPage extends UIElement {

    private final UIText status = text("status", "Finding Priya");
    private final UIElement progress = box("progress", box("sent", box("stripes")));

    public SendPage() {
        addClass("page");
        UIElement send = box("send", new Button("Send 3 files"),
                new SvgElement("mymod:textures/gui/ring.svg"), new SvgElement("mymod:textures/gui/tick.svg"));
        send.onMouseDown.connect(press -> {
            if (hasClass("ready")) {
                show("sending", "Sending");
                sent(0);
            }
        });

        append(box("top", text("title", "Send to Priya"), status, box("track", box("runner"))),
                box("files", file("holiday", "holiday.mp4", "84 MB"), file("menu", "menu-draft.pdf", "2 MB"), file("tiles", "tiles.png", "6 MB")),
                box("ghosts", ghost(), ghost(), ghost(), box("light")),
                progress, send,
                box("splash", box("logo", box("fold"), box("fold"), box("fold"), box("fold"))));
        addClass("opening");
    }

    @Override
    protected void connected() {
        super.connected();
        document().scheduler().after(this, 2.2, () -> show("looking", "Finding Priya"));
        document().scheduler().after(this, 5.4, () -> show("ready", "Priya is here"));
    }

    /** Where in the story we are: one class on the page, which the stylesheet reads. */
    private void show(String part, String words) {
        for (String other : new String[] {"opening", "looking", "ready", "sending", "done"}) {
            removeClass(other);
        }
        addClass(part);
        status.setText(words);
    }

    /** In a real app, whatever does the sending calls this. From 0, for nothing, to 1, for all of it. */
    private void sent(float part) {
        progress.setVariable("--sent", "" + part);
        if (part >= 1) {
            document().scheduler().after(this, 0.5, () -> show("done", "Priya has them"));
        } else {
            document().scheduler().after(this, 0.5, () -> sent(Math.min(1, part + 0.17f)));
        }
    }

    private static UIElement file(String picture, String name, String size) {
        return box("file", box("picture " + picture), box("about", text("file-name", name), text("size", size)));
    }

    private static UIElement ghost() {
        return box("ghost", box("grey ghost-picture"), box("about", box("grey ghost-name"), box("grey ghost-size")));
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
