package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;

/** 98 squares, one for every few days. They light up in a wave, from one rule. */
public final class YearPage extends UIElement {

    private UIElement year = makeYear();

    public YearPage() {
        addClass("page");
        Button again = new Button("Again");
        again.onPressed.connect(() -> {
            year.removeSelf();
            year = makeYear();
            insertAt(0, year);
        });
        append(year, again);
    }

    private static UIElement makeYear() {
        UIElement year = new UIElement();
        year.addClass("year");
        for (int i = 0; i < 98; i++) {
            UIElement day = new UIElement();
            day.addClass("day");
            if (i % 5 == 0 || i % 7 == 3) {
                day.addClass("busy");
            }
            year.append(day);
        }
        return year;
    }
}
