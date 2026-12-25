package com.example.mymod;

import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;

/** Signing in to a bakery's rota. The right staff number is 4821, and any six digits will do for the code. */
public final class StaffPage extends UIElement {

    private final TextField number = new TextField().setPlaceholder("Staff number");
    private final UIElement ask = box("ask", number, text("reason", "Nobody here has that number"));
    private final UIElement bell = box("bell");
    private final UIElement boxes = box("boxes");
    private final TextField code = new TextField().setMaxLength(6);

    public StaffPage() {
        addClass("page");
        Button go = new Button("Sign in");
        go.addClass("go");
        go.onPressed.connect(() -> signIn());
        Button offline = new Button("Pull the plug");
        offline.addClass("plug");
        offline.onPressed.connect(() -> toggleClass("offline", !hasClass("offline")));

        for (int i = 0; i < 6; i++) {
            boxes.append(box("digit"));
        }
        code.addClass("code");
        code.onTextChanged.connect(typed -> showCode(typed));

        append(box("banner", text("banner-words", "You're offline. Everything you change is kept until you're back.")),
                box("bar", text("name", "Nightshift"), offline, bell),
                box("rota", text("week", "This week"), shift("Mon", "Mia, Noah", "22:00 to 06:00"), shift("Tue", "Mia, Leo", "22:00 to 06:00"),
                        shift("Wed", "Noah, Priya", "23:00 to 07:00"), shift("Thu", "Mia, Priya", "22:00 to 06:00"), shift("Fri", "Everybody", "20:00 to 06:00")),
                box("door", box("card", text("name", "Nightshift"), text("where", "Harbour Bakery, for the people who bake"), ask, go)),
                box("veil", box("dialog", text("question", "Six digits, please"), text("where", "They're on your phone."), box("typing", boxes, code))));

        ask.onAnimation.connect(event -> {
            if (event.phase() == AnimationPhase.END) {
                ask.removeClass("shaking");
            }
        });
    }

    private void signIn() {
        if (number.getText().equals("4821")) {
            ask.removeClass("wrong");
            addClass("asking");
            say("We've sent you a code");
            // A moment later, when it can be seen. A hidden text box cannot take the typing
            document().scheduler().after(this, 0.1, () -> document().focus().requestFocus(code));
        } else {
            ask.addClass("wrong");
            ask.addClass("shaking");
        }
    }

    /** A message in the corner. It goes when the line under it has run out. */
    private void say(String words) {
        UIElement time = box("time");
        UIElement message = box("message", text("message-words", words), time);
        time.onAnimation.connect(event -> {
            if (event.phase() == AnimationPhase.END) {
                message.removeSelf();
            }
        });
        append(message);
    }

    private void showCode(String typed) {
        for (int i = 0; i < 6; i++) {
            UIElement digit = boxes.children().get(i);
            digit.removeAll();
            if (i < typed.length()) {
                digit.append(text("figure", typed.substring(i, i + 1)));
            }
        }
        if (typed.length() == 6) {
            boxes.addClass("right");
            document().scheduler().after(this, 0.9, () -> comeIn());
        }
    }

    private void comeIn() {
        removeClass("asking");
        addClass("in");
        bell.append(box("badge", text("count", "3")));
    }

    private static UIElement shift(String day, String who, String when) {
        return box("shift", text("day", day), text("who", who), text("when", when));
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
