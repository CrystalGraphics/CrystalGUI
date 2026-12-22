package com.example.drawings;

import com.crystalgraphics.svg.element.SvgForeignObject;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class NotePage extends UIElement {

    public NotePage() {
        addClass("note-page");

        SvgShape paper = SvgShape.path("M14 12 L24 16 L40 10 L120 14 L200 10 L226 14 L230 146 L200 150 L120 146 L30 152 L10 146 Z");
        paper.addClass("paper");
        SvgShape seal = SvgShape.circle(200, 128, 16);
        seal.addClass("seal");

        SvgForeignObject words = new SvgForeignObject().at(30, 26, 180, 100);     // left, top, width and height, on the grid

        SvgElement note = new SvgElement().viewBox(0, 0, 240, 160);
        note.addClass("note");
        note.append(paper).append(words).append(seal);

        Button sign = new Button("Sign it");
        sign.onPressed.connect(() -> seal.addClass("signed"));
        note.element(words).append(new UIText("Bring back three wolf fangs"), sign);

        append(note);
    }
}
