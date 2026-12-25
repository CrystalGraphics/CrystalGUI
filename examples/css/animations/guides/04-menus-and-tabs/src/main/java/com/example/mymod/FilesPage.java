package com.example.mymod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** A file manager. The Java says what's open and which way you're going, and the stylesheet says how it moves. */
public final class FilesPage extends UIElement {

    private static final String[] TABS = {"All", "Photos", "Papers", "Shared with me"};
    private static final String[] ORDERS = {"Newest", "Oldest", "Name", "Biggest", "Smallest"};

    private static final Saved[] SAVED = {
            new Saved("lake.jpg", "lake", 4100, 1), new Saved("rent.pdf", "paper", 210, 2),
            new Saved("cat.jpg", "cat", 2900, 3), new Saved("kite.jpg", "kite", 3600, 5),
            new Saved("recipe.txt", "paper", 4, 8), new Saved("cake.jpg", "cake", 5200, 9),
            new Saved("moving.pdf", "paper", 730, 12), new Saved("team.pdf", "paper", 95, 20)};

    private final UIElement tabs = box("tabs");
    private final UIElement line = box("line");
    private final UIElement sheets = box("sheets");
    private final UIText order = text("order", ORDERS[0]);
    private final UIElement menu = box("menu", box("light"));
    private final UIElement tools = box("tools");
    private Connection waiting;
    private int tab;

    public FilesPage() {
        addClass("page");

        UIElement fold = box("fold", box("icon sidebar"));
        fold.onMouseDown.connect(press -> toggleClass("narrow", !hasClass("narrow")));
        append(box("side", fold, place("home", "Home"), place("clock", "Recent"), place("star", "Starred"),
                place("people", "Shared"), place("bin", "Bin")));

        String[][] each = {{"plus", "New folder"}, {"copy", "Copy"}, {"move", "Move to"}, {"pen", "Rename"}, {"share", "Share"}};
        for (String[] tool : each) {
            tools.append(box("tool", box("icon " + tool[0]), box("tip", text("tip-words", tool[1]))));
        }
        tools.onMouseEnter.connect(event -> soon(() -> tools.addClass("warm")));
        tools.onMouseLeave.connect(event -> soon(() -> tools.removeClass("warm")));

        UIElement sort = box("sort", text("by", "Sort by:"), order, box("arrow"));
        sort.onMouseDown.connect(press -> toggleClass("open", !hasClass("open")));
        for (int i = 0; i < ORDERS.length; i++) {
            int row = i;
            UIElement choice = box("choice", text("choice-words", ORDERS[i]));
            choice.onMouseEnter.connect(event -> menu.setVariable("--row", "" + row));
            choice.onMouseDown.connect(press -> {
                removeClass("open");
                order.setText(ORDERS[row]);
                fill();
            });
            menu.append(choice);
        }

        for (int i = 0; i < TABS.length; i++) {
            int to = i;
            UIElement name = box("tab", text("tab-words", TABS[i]));
            name.onMouseDown.connect(press -> go(to));
            tabs.append(name);
            sheets.append(box("sheet"));
        }
        tabs.append(line);
        append(box("main", box("bar", tools, box("sorting", sort, menu)), tabs, sheets));
        fill();
        go(0);
    }

    @Override
    protected void connected() {
        super.connected();
        // The words have a width once they've been laid out
        document().scheduler().after(this, 0.05, () -> go(tab));
    }

    /** Opens a tab. Every page before it is {@code before}, and every page after it is {@code after}. */
    private void go(int to) {
        tabs.toggleClass("leftwards", to < tab);
        tab = to;
        for (int i = 0; i < TABS.length; i++) {
            tabs.children().get(i).toggleClass("on", i == to);
            UIElement sheet = sheets.children().get(i);
            sheet.toggleClass("before", i < to);
            sheet.toggleClass("here", i == to);
            sheet.toggleClass("after", i > to);
        }
        UIElement name = tabs.children().get(to);
        if (name.box() != null) {
            float left = name.box().x();
            tabs.setVariable("--left", left + "px");
            tabs.setVariable("--right", (tabs.box().width() - left - name.box().width()) + "px");
        }
    }

    /** Runs this in half a second, unless something else is asked for before that. */
    private void soon(Runnable run) {
        if (waiting != null) {
            waiting.disconnect();
        }
        waiting = document().scheduler().after(this, 0.5, run);
    }

    private void fill() {
        List<Saved> all = new ArrayList<>(Arrays.asList(SAVED));
        all.sort(inOrder(order.getText()));
        for (int i = 0; i < TABS.length; i++) {
            UIElement sheet = sheets.children().get(i);
            sheet.removeAll();
            for (Saved one : all) {
                boolean paper = one.picture.equals("paper");
                boolean shared = one.name.equals("kite.jpg") || one.name.equals("team.pdf") || one.name.equals("cake.jpg");
                if (i == 0 || i == 1 && !paper || i == 2 && paper || i == 3 && shared) {
                    sheet.append(box("file", box("picture " + one.picture), text("file-name", one.name)));
                }
            }
        }
    }

    private static Comparator<Saved> inOrder(String order) {
        switch (order) {
            case "Oldest":
                return Comparator.comparing(one -> -one.days);
            case "Name":
                return Comparator.comparing(one -> one.name);
            case "Biggest":
                return Comparator.comparing(one -> -one.size);
            case "Smallest":
                return Comparator.comparing(one -> one.size);
            default:
                return Comparator.comparing(one -> one.days);
        }
    }

    private static UIElement place(String icon, String name) {
        return box("place", box("icon " + icon), text("word", name));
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
