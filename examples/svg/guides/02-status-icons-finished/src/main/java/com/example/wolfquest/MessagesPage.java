package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class MessagesPage extends UIElement {

    private final SvgElement bell = new SvgElement("wolfquest:ui/icons/bell.svg");
    private final UIElement list = new UIElement();
    private int unread;

    public MessagesPage() {
        addClass("page");

        UIText title = new UIText("Messages");
        title.addClass("title");
        bell.addClass("bell");
        UIElement top = new UIElement();
        top.addClass("top");
        top.append(title, bell);

        list.addClass("list");
        Button again = new Button("Show them again");
        again.onPressed.connect(this::showAll);

        UIElement app = new UIElement();
        app.addClass("app");
        app.append(top, list, again);
        append(app, sheets());
        showAll();
    }

    private void showAll() {
        list.removeAll();
        unread = 0;
        add("success", "Everything's backed up", "214 photos, a minute ago");
        add("info", "A new version is ready", "It takes about two minutes");
        add("warning", "Nearly out of space", "1.2 GB left on this computer");
        add("error", "Can't reach the server", "Trying again in 30 seconds");
    }

    private void add(String kind, String words, String more) {
        UIElement icon = new UIElement();
        icon.addClass("icon");
        icon.addClass(kind);
        UIText first = new UIText(words);
        first.addClass("words");
        UIText second = new UIText(more);
        second.addClass("more");
        UIElement lines = new UIElement();
        lines.append(first, second);

        Button read = new Button("OK");
        UIElement message = new UIElement();
        message.addClass("message");
        message.append(icon, lines, read);
        read.onPressed.connect(() -> {
            list.remove(message);
            count(-1);
        });
        list.append(message);
        count(1);
    }

    // The dot is only there while something's unread
    private void count(int more) {
        unread += more;
        bell.toggleClass("quiet", unread == 0);
    }

    // The five sheets of squared paper, with an icon on each
    private UIElement sheets() {
        UIElement sheets = new UIElement();
        sheets.addClass("sheets");
        for (String icon : new String[] {"success", "error", "info", "warning", "bell-sheet"}) {
            UIElement sheet = new UIElement();
            sheet.addClass("sheet");
            sheet.addClass(icon);
            sheets.append(sheet);
        }
        return sheets;
    }
}
