package com.example.mymod;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.widget.text.UIText;
import org.joml.Vector2f;

/** A table with cards: a row to flick through, a hand to choose from, and one card held up to the light. */
public final class TablePage extends UIElement {

    /** File, name, what it says, how wide its wings are, and what it weighs. */
    private static final String[][] BIRDS = {
            {"barn-owl", "Barn owl", "a long scream", "89 cm", "300 g"},
            {"nightjar", "Nightjar", "churrrrr", "60 cm", "80 g"},
            {"potoo", "Potoo", "a falling wail", "73 cm", "190 g"},
            {"tawny-owl", "Tawny owl", "hoo, hoo-hoo", "99 cm", "470 g"},
            {"night-heron", "Night heron", "quock", "115 cm", "800 g"},
            {"little-owl", "Little owl", "kiew", "56 cm", "180 g"}};

    /** How far apart the cards of the row are. The stylesheet has the same number. */
    private static final float STEP = 118;

    private final UIElement row = box("row");
    private final UIElement hand = box("hand");
    private final List<UIElement> places = new ArrayList<>();
    private float at = 2;
    private UIElement held;

    public TablePage() {
        addClass("page");
        for (int i = 0; i < BIRDS.length; i++) {
            UIElement slot = box("slot", card(BIRDS[i]));
            slot.setVariable("--i", "" + i);
            row.append(slot);
        }
        row.setVariable("--at", "" + at);
        row.onMouseDown.connect(press -> flick(press.getPosition().x(), press.getPosition().y()));

        UIElement deck = box("deck", box("back"), box("back"), box("back"));
        deck.onMouseDown.connect(press -> deal());
        append(text("title", "Night Birds"), row, hand, deck, text("deal", "Deal"));
        deal();
    }

    /** Five new cards in the hand. Each is a bit crooked, as nobody deals like a machine. */
    private void deal() {
        hand.removeAll();
        places.clear();
        float[] crooked = {1.5f, -2, 0.5f, 2, -1};
        for (int i = 0; i < 5; i++) {
            String[] bird = BIRDS[(i * 5 + 3) % BIRDS.length];
            UIElement place = box("place", card(bird));
            place.setVariable("--n", "" + i);
            place.setVariable("--crooked", crooked[i] + "deg");
            place.onMouseDown.connect(press -> hold(place, bird));
            places.add(place);
            hand.append(place);
        }
    }

    /** Pulling the row moves it with the pointer. Letting go sends it on, further if it was quick. */
    private void flick(float x, float y) {
        float from = at;
        Drag.start(row, x, y, new Drag.Listener() {
            private float speed;
            private double last = document().timeline().currentTime();

            @Override
            public void onDragUpdate(float nowX, float nowY, float startX, float startY, float across, float down) {
                double now = document().timeline().currentTime();
                float to = from - across / STEP;
                if (now > last) {
                    speed = (float) ((to - at) / (now - last));       // cards in a millisecond
                    last = now;
                }
                row.addClass("pulled");
                turn(to);
            }

            @Override
            public void onDragEnd(float nowX, float nowY) {
                row.removeClass("pulled");
                if (document().timeline().currentTime() - last > 80) {
                    speed = 0;       // It stood still before it was let go
                }
                turn(Math.round(at + speed * 200));
            }

            @Override
            public void onDragCancel() {
                row.removeClass("pulled");
                turn(Math.round(at));
            }
        }).measuredIn(this);
    }

    private void turn(float to) {
        at = Math.max(0, Math.min(BIRDS.length - 1, to));
        row.setVariable("--at", "" + at);
    }

    /** Holds a card up in the middle. Its place in the hand stays empty until it's back. */
    private void hold(UIElement place, String[] bird) {
        if (held != null) {
            return;
        }
        Vector2f from = Box.centreIn(place.box(), box());
        UIElement card = card(bird);
        card.append(box("facts", fact("Says", bird[2]), fact("Wings", bird[3]), fact("Weighs", bird[4])));
        UIElement lean = box("lean", card);
        UIElement big = box("big", lean);
        big.setVariable("--from-x", from.x - box().width() / 2 + "px");
        big.setVariable("--from-y", from.y - box().height() / 2 + "px");
        held = box("veil", big);
        place.addClass("empty");

        lean.onMouseMove.connect(move -> {
            // From -1 at one edge of the card to 1 at the other
            Vector2f spot = lean.toLocal(move.getPosition().x(), move.getPosition().y());
            lean.setVariable("--x", "" + (spot.x / lean.box().width() * 2 - 1));
            lean.setVariable("--y", "" + (spot.y / lean.box().height() * 2 - 1));
            lean.addClass("touched");
        });
        lean.onMouseLeave.connect(event -> {
            lean.removeClass("touched");
            lean.setVariable("--x", "0");
            lean.setVariable("--y", "0");
        });
        held.onMouseDown.connect(press -> putBack(place));
        append(held);
    }

    private void putBack(UIElement place) {
        UIElement veil = held;
        if (veil == null || veil.hasClass("leaving")) {
            return;
        }
        veil.addClass("leaving");
        document().scheduler().after(this, 0.3, () -> {
            veil.removeSelf();
            place.removeClass("empty");
            held = null;
        });
    }

    private static UIElement card(String[] bird) {
        return box("card", box("art " + bird[0], box("moon"), box("bird"), box("grass"), box("shine")), text("name", bird[1]));
    }

    private static UIElement fact(String what, String much) {
        return box("fact", text("what", what), text("much", much));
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
