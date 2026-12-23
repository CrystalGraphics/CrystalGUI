package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class NotesPage extends UIElement {

    public NotesPage() {
        addClass("page");

        // Only its defs matter, so nobody sees it
        SvgElement tools = new SvgElement("wolfquest:textures/gui/tools.svg");
        tools.addClass("tools");

        append(
                tools,
                note("large", "Harbour soup", "Two onions, a leek, and whatever the boat brought in. "
                        + "Cook it slowly for an hour, and don't tell Mira about the butter."),
                note("small", "Tonight", "Soup at seven. Bring bread!"));
    }

    // A sheet of paper, with words in front of it
    private UIElement note(String size, String title, String words) {
        UIElement paper = new UIElement();
        paper.addClass("paper");
        UIText heading = new UIText(title);
        heading.addClass("title");
        UIText message = new UIText(words);
        message.addClass("message");

        UIElement note = new UIElement();
        note.addClass("note");
        note.addClass(size);
        note.append(paper, heading, message);
        return note;
    }
}
