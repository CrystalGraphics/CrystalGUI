package com.example.mymod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

/** A list of things to do. The Java only says which place each row has, and the stylesheet gets it there. */
public final class ListPage extends UIElement {

    /** How high one row is, with the gap under it. The stylesheet has the same number. */
    private static final int ROW = 50;

    private final List<UIElement> open = new ArrayList<>();
    private final List<UIElement> done = new ArrayList<>();
    private final UIElement list = box("list");
    private final UIElement heading = box("heading", text("heading-words", "Done"));
    private final Random random = new Random(3);
    private boolean onlyToday;

    public ListPage() {
        addClass("page");
        UIElement today = box("choice", text("choice-words", "Today"));
        UIElement all = box("choice", text("choice-words", "All"));
        all.addClass("on");
        today.onMouseDown.connect(press -> show(true, today, all));
        all.onMouseDown.connect(press -> show(false, all, today));

        TextField add = new TextField().setPlaceholder("Something to do");
        add.onSubmit.connect(words -> {
            if (!words.isEmpty()) {
                UIElement row = row(words, true);
                row.addClass("new");
                open.add(0, row);
                add.setText("");
                place();
            }
        });
        UIElement shuffle = box("shuffle", text("shuffle-words", "Shuffle"));
        shuffle.onMouseDown.connect(press -> {
            Collections.shuffle(open, random);
            place();
        });

        append(box("top", text("title", "Saturday"), box("choices", today, all)), box("adding", add, shuffle), list);
        list.append(heading);
        open.add(row("Bread", true));
        open.add(row("Call Leo", true));
        open.add(row("Water the plants", false));
        open.add(row("Fix the gate", false));
        open.add(row("Birthday card", true));
        UIElement rent = row("Pay the rent", true);
        rent.addClass("done");
        done.add(rent);
        place();
    }

    /** Gives every row that shows a place, from 0 at the top. A row that doesn't show keeps its old one. */
    private void place() {
        int next = 0;
        for (UIElement row : open) {
            next = place(row, next);
        }
        heading.setVariable("--place", "" + next++);
        for (UIElement row : done) {
            next = place(row, next);
        }
    }

    private int place(UIElement row, int next) {
        boolean away = onlyToday && !row.hasClass("today");
        row.toggleClass("away", away);
        if (away) {
            return next;
        }
        row.setVariable("--place", "" + next);
        return next + 1;
    }

    private void show(boolean today, UIElement chosen, UIElement other) {
        onlyToday = today;
        chosen.addClass("on");
        other.removeClass("on");
        place();
    }

    private UIElement row(String words, boolean today) {
        UIElement tick = box("tick", new SvgElement("mymod:textures/gui/tick.svg"));
        UIElement body = box("body", box("words", text("what", words), box("strike")));
        UIElement grip = box("grip");
        UIElement row = box("row", box("floor", text("floor-words", "Remove")), box("face", tick, body, grip));
        row.toggleClass("today", today);
        tick.onMouseDown.connect(press -> tick(row));
        body.onMouseDown.connect(press -> swipe(row, press.getPosition().x(), press.getPosition().y()));
        grip.onMouseDown.connect(press -> carry(row, press.getPosition().x(), press.getPosition().y()));
        list.append(row);
        return row;
    }

    private void tick(UIElement row) {
        boolean now = !row.hasClass("done");
        row.toggleClass("done", now);
        // The tick has its moment first, and then the row goes where it belongs
        document().scheduler().after(row, 0.45, () -> {
            open.remove(row);
            done.remove(row);
            (now ? done : open).add(0, row);
            place();
        });
    }

    /** To the left only. Past half of its width, or with a quick flick, it goes. */
    private void swipe(UIElement row, float x, float y) {
        float half = row.box().width() / 2;
        Drag.start(row, x, y, new Drag.Listener() {
            private float pulled;
            private float speed;
            private double last = document().timeline().currentTime();

            @Override
            public void onDragUpdate(float nowX, float nowY, float startX, float startY, float across, float down) {
                double now = document().timeline().currentTime();
                float to = Math.min(0, across);
                if (now > last) {
                    speed = (float) ((pulled - to) / (now - last));       // pixels in a millisecond
                    last = now;
                }
                pulled = to;
                row.addClass("pulled");
                row.toggleClass("enough", -pulled > half);
                row.setVariable("--pull", "" + pulled);
            }

            @Override
            public void onDragEnd(float nowX, float nowY) {
                row.removeClass("pulled");
                if (document().timeline().currentTime() - last > 80) {
                    speed = 0;       // It stood still before it was let go
                }
                if (-pulled > half || speed > 1.2f && pulled < -30) {
                    row.addClass("gone");
                    open.remove(row);
                    done.remove(row);
                    place();
                    document().scheduler().after(row, 0.4, () -> row.removeSelf());
                } else {
                    row.setVariable("--pull", "0");
                }
            }

            @Override
            public void onDragCancel() {
                row.removeClass("pulled");
                row.setVariable("--pull", "0");
            }
        }).measuredIn(this);
    }

    private void carry(UIElement row, float x, float y) {
        int from = open.indexOf(row);
        if (from < 0) {
            return;
        }
        Drag.start(row, x, y, new Drag.Listener() {
            @Override
            public void onDragUpdate(float nowX, float nowY, float startX, float startY, float across, float down) {
                float top = from * ROW + down;
                row.addClass("held");
                row.setVariable("--top", "" + top);
                open.remove(row);
                open.add(Math.max(0, Math.min(open.size(), Math.round(top / ROW))), row);
                place();
            }

            @Override
            public void onDragEnd(float nowX, float nowY) {
                row.removeClass("held");
            }

            @Override
            public void onDragCancel() {
                row.removeClass("held");
            }
        }).measuredIn(this);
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
