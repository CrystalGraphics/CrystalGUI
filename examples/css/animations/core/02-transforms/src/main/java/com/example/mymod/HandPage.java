package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** Five cards that fan out from one point. */
public final class HandPage extends UIElement {

    public HandPage() {
        addClass("table");
        UIElement hand = new UIElement();
        hand.addClass("hand");
        String[] faces = {"🐶", "🐱", "🦊", "🐻", "🦉"};
        String[] words = {"der Hund", "die Katze", "der Fuchs", "der Bär", "die Eule"};
        for (int i = 0; i < words.length; i++) {
            UIText face = new UIText(faces[i]);
            face.addClass("animal");

            UIElement card = new UIElement();
            card.addClass("card");
            card.append(face, new UIText(words[i]));

            UIElement place = new UIElement();
            place.addClass("place");
            place.append(card);
            hand.append(place);
        }
        append(hand);
    }
}
