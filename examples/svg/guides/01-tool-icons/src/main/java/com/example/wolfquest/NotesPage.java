package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.TextField;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class NotesPage extends UIElement {

    private final UIElement list = new UIElement();
    private final List<Note> notes = new ArrayList<>();

    public NotesPage() {
        addClass("page");

        UIElement glass = new UIElement();
        glass.addClass("glass");
        TextField words = new TextField();
        words.setPlaceholder("Search your notes");
        words.setPlaceholderShownUnfocused(true);
        words.attachListener(this::showMatching);
        UIElement search = new UIElement();
        search.addClass("search");
        search.append(glass, words);

        list.addClass("list");
        UIElement app = new UIElement();
        app.addClass("app");
        app.append(search, list);
        append(app, sheets());

        add("Chorus idea, slower", "0:42", 0);
        add("What the landlord said", "3:10", 1);
        add("Grandma's soup", "6:25", 2);
        add("Train to Lisbon", "1:08", 3);
    }

    void add(String name, String length, int place) {
        Note note = new Note(this, name, length);
        notes.add(place, note);
        list.insertAt(place, note);
    }

    // Pauses whatever was playing, then plays this one, unless it was the one that was playing
    void play(Note pressed) {
        for (Note note : notes) {
            note.toggleClass("playing", note == pressed && !note.hasClass("playing"));
        }
    }

    void copy(Note note) {
        add(note.name + " 2", note.length, notes.indexOf(note) + 1);
    }

    void delete(Note note) {
        notes.remove(note);
        list.remove(note);
    }

    private void showMatching(String words) {
        for (Note note : notes) {
            note.setDisplayed(note.name.toLowerCase(Locale.ROOT).contains(words.toLowerCase(Locale.ROOT)));
        }
    }

    // The five sheets of squared paper, with an icon on each
    private UIElement sheets() {
        UIElement sheets = new UIElement();
        sheets.addClass("sheets");
        for (String icon : new String[] {"pause", "play", "search", "copy", "delete"}) {
            UIElement sheet = new UIElement();
            sheet.addClass("sheet");
            sheet.addClass(icon);
            sheets.append(sheet);
        }
        return sheets;
    }
}
