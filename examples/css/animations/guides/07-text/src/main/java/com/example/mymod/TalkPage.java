package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** A talk on a pier. The Java cuts the words into letters and numbers them, and the stylesheet does the rest. */
public final class TalkPage extends UIElement {

    /** Words between two ~ are hummed, and words between two ! are whispered in fear. */
    private static final String[] LINES = {
            "You came back. After all this time.",
            "~Mm, mm,~ do you still know the song?",
            "Quiet! There's !something! under the pier.",
            "Take me home. That's 25, for the lamp oil."};

    private final UIElement speech = box("speech");
    private final UIElement sign = box("sign", text("side", "The pier"), text("side", "Marta's house"));
    private final UIElement purse = box("purse", box("coin"), digit(), digit(), digit());
    private int next;

    public TalkPage() {
        addClass("page");
        UIElement talk = box("talk", text("who", "Old Marta"), speech, box("more"));
        append(box("scene"), sign, purse, talk, box("chapter", text("number", "Chapter 3"), words("The Lamp That Stayed Lit")));
        count(120);
        onMouseDown.connect(press -> goOn());
    }

    @Override
    protected void connected() {
        super.connected();
        document().scheduler().after(this, 3.2, () -> begin());
    }

    private void begin() {
        if (!hasClass("talking")) {
            addClass("talking");
            say(LINES[0]);
        }
    }

    /** A press shows the whole line. If it's all there already, it goes on to the next one. */
    private void goOn() {
        if (!hasClass("talking")) {
            begin();
        } else if (!speech.hasClass("all")) {
            speech.addClass("all");
        } else if (next < LINES.length) {
            say(LINES[next]);
            if (next == LINES.length) {
                addClass("home");
                count(95);
            }
        }
    }

    /** Puts each letter into an element of its own, which knows when it's its turn: --at, in seconds. */
    private void say(String line) {
        next++;
        speech.removeAll();
        speech.removeClass("all");
        double at = 0.1;
        int number = 0;
        String mood = "";
        for (String word : line.split(" ")) {
            UIElement whole = box("word");
            for (char sign : word.toCharArray()) {
                if (sign == '~') {
                    mood = mood.isEmpty() ? "hummed" : "";
                    continue;
                }
                if (sign == '!' && !word.equals("Quiet!")) {
                    mood = mood.isEmpty() ? "afraid" : "";
                    continue;
                }
                UIText letter = text("letter", "" + sign);
                if (!mood.isEmpty()) {
                    letter.addClass(mood);
                }
                letter.setVariable("--at", at + "s");
                letter.setVariable("--n", "" + number++);
                whole.append(letter);
                at += sign == ',' ? 0.25 : sign == '.' || sign == '!' || sign == '?' ? 0.5 : 0.04;
            }
            speech.append(whole);
        }
        int turn = next;
        document().scheduler().after(this, at, () -> {
            if (turn == next) {
                speech.addClass("all");
            }
        });
    }

    /** Each word in a window of its own, with its number. */
    private static UIElement words(String line) {
        UIElement title = box("title");
        int number = 0;
        for (String word : line.split(" ")) {
            UIElement window = box("window", text("title-word", word));
            window.setVariable("--n", "" + number++);
            title.append(window);
        }
        return title;
    }

    /** A strip with 0 to 9 on it. Its window shows one of them. */
    private static UIElement digit() {
        UIElement strip = box("strip");
        for (int i = 0; i < 10; i++) {
            strip.append(text("figure", "" + i));
        }
        return box("digit", strip);
    }

    private void count(int coins) {
        String figures = String.format("%03d", coins);
        for (int i = 0; i < 3; i++) {
            UIElement digit = purse.children().get(i + 1);
            digit.setVariable("--digit", figures.substring(i, i + 1));
            digit.toggleClass("unused", i == 0 && coins < 100);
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
