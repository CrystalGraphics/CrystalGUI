package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

import java.util.Arrays;

public final class MusicPage extends UIElement {

    private static final String[] SONGS = {"Harbour lights", "Two cups", "The long way home", "Kites",
            "Someone's birthday", "Paper boats", "Stay for one more", "Out like a lamp"};

    private final Album[] albums = Album.ALL.clone();
    /** The album that was opened last. */
    private Album last;
    private boolean byYear;

    public MusicPage() {
        addClass("page");
        showLibrary();
    }

    /** All six albums. The one you come back from has the class "last" on its cover. */
    private void showLibrary() {
        UIElement grid = box("grid");
        for (Album album : albums) {
            UIElement cover = box("cover " + album.cover);
            if (album == last) {
                cover.addClass("last");
            }
            UIElement tile = box("tile", cover, text("title", album.title), text("small", album.by + ", " + album.year));
            tile.onMouseDown.attachListener((el, press) -> {
                markLast(grid, cover, album);
                document().startViewTransition(() -> showAlbum(album));
            }, false, true);
            grid.append(tile);
        }

        Button sort = new Button(byYear ? "Sort by name" : "Sort by year");
        sort.onPressed.connect(() -> {
            forgetLast(grid);
            document().startViewTransition(() -> sort(grid, sort));
        });

        removeAll();
        append(box("bar", text("heading", "My music"), sort), grid);
    }

    /** One album, with its songs. */
    private void showAlbum(Album album) {
        Button back = new Button("Back");
        back.onPressed.connect(() -> document().startViewTransition(() -> showLibrary(), "back"));

        UIElement songs = box("songs");
        for (int i = 0; i < SONGS.length; i++) {
            songs.append(box("song", text("small", "" + (i + 1)), new UIText(SONGS[i])));
        }

        removeAll();
        append(box("bar", back),
                box("album", box("cover big " + album.cover),
                        box("about", text("heading", album.title), text("small", album.by + ", " + album.year), songs)));
    }

    /** Puts the albums in the other order. The tiles are the same elements, in new places. */
    private void sort(UIElement grid, Button sort) {
        byYear = !byYear;
        UIElement[] tiles = new UIElement[albums.length];
        for (int i = 0; i < tiles.length; i++) {
            tiles[i] = (UIElement) grid.children().get(i);
        }
        Album[] before = albums.clone();
        Arrays.sort(albums, (a, b) -> byYear ? a.year - b.year : a.title.compareTo(b.title));
        for (Album album : albums) {
            grid.append(tiles[Arrays.asList(before).indexOf(album)]);
        }
        sort.setText(byYear ? "Sort by name" : "Sort by year");
    }

    private void markLast(UIElement grid, UIElement cover, Album album) {
        forgetLast(grid);
        cover.addClass("last");
        last = album;
    }

    /** Takes the class "last" off the cover that has it. */
    private void forgetLast(UIElement grid) {
        last = null;
        for (Object tile : grid.children()) {
            ((UIElement) ((UIElement) tile).children().get(0)).removeClass("last");
        }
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
