package com.example.mymod;

import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.style.transition.TransitionPhase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;
import org.joml.Vector2f;

/** The main menu of a game. */
public final class MenuPage extends UIElement {

    private final Button resume = button("resume", "Continue: Day 12", box("arrow"));
    private final UIElement erase = covered("erase", "Erase this save");
    private final UIElement levels = box("levels", level("Calm", "No storms"), level("Fair", "As it's meant"), level("Harsh", "One life"));

    public MenuPage() {
        addClass("page");
        append(box("layer sky"), box("layer far"), box("layer mid"), box("layer water"), box("layer near"), box("layer shade"),
                box("menu",
                        text("name", "The Frozen"), text("name", "Harbour"),
                        button("play", "Play"),
                        resume,
                        covered("plain", "Settings"),
                        covered("plain", "Credits"),
                        levels,
                        erase));

        UIElement red = erase.children().get(1);
        red.onTransition.connect(event -> {
            if (event.phase() == TransitionPhase.END && erase.isPressed()) {
                eraseSave();
            }
        });
    }

    /** One of the three difficulties. A press starts a ripple where the pointer is. */
    private UIElement level(String name, String about) {
        UIElement level = box("level", text("label", name), text("about", about));
        level.onMouseDown.connect(press -> {
            choose(level);
            Vector2f spot = level.toLocal(press.getPosition().x(), press.getPosition().y());
            UIElement ripple = box("ripple");
            ripple.setVariable("--x", spot.x + "px");
            ripple.setVariable("--y", spot.y + "px");
            ripple.onAnimation.connect(event -> {
                if (event.phase() == AnimationPhase.END) {
                    ripple.removeSelf();
                }
            });
            level.append(ripple);
        });
        return level;
    }

    private void choose(UIElement level) {
        for (UIElement other : levels.children()) {
            other.removeClass("chosen");
        }
        level.addClass("chosen");
    }

    private void eraseSave() {
        resume.setEnabled(false);
        resume.setText("No save yet");
        erase.removeSelf();
    }

    /** A button, and a cover on top of it: the same words again, in other colours. CSS decides how much of it shows. */
    private static UIElement covered(String name, String words) {
        return box(name, new Button(words), box("cover", text("label", words)));
    }

    private static Button button(String name, String words, UIElement... inside) {
        Button button = new Button(words);
        button.addClass(name);
        button.append(inside);
        return button;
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
