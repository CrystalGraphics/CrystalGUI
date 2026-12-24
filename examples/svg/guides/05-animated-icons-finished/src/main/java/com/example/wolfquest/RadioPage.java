package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

import java.util.ArrayList;
import java.util.List;

public final class RadioPage extends UIElement {

    private final SvgElement bell = new SvgElement("wolfquest:textures/gui/bell.svg");
    private final List<Song> songs = new ArrayList<>();

    public RadioPage() {
        addClass("page");

        UIElement live = new UIElement();
        live.addClass("live");
        UIText station = new UIText("Harbour FM");
        station.addClass("station");
        bell.addClass("bell");
        UIElement top = new UIElement();
        top.addClass("top");
        top.append(live, station, bell);
        append(top);

        add("Salt on the Window", "Ines Marlowe");
        add("Last Ferry Home", "The Tidewater Set");
        add("Copper and Rain", "Odo Finch");
        add("Lanterns", "Ines Marlowe");
        play(songs.get(0));
    }

    private void add(String name, String artist) {
        Song song = new Song(this, name, artist);
        songs.add(song);
        append(song);
    }

    void play(Song chosen) {
        songs.forEach(song -> song.toggleClass("playing", song == chosen));
    }

    // Something's ready, so the bell says so
    void ring() {
        bell.play("ring");
    }
}
