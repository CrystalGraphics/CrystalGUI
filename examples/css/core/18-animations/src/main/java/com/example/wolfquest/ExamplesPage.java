package com.example.wolfquest;

import com.crystalgraphics.mc.entity.CgEntityRef;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.mc.render.entity.CgEntityPose;
import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.game.EntityView;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.text.UIText;

import java.util.function.Supplier;

/** Seven finished examples. Press a name to make its elements again, which plays their animations again. */
public final class ExamplesPage extends UIElement {

    private final UIElement names = box("names");
    private final UIElement frame = box("frame");

    public ExamplesPage() {
        addClass("examples");
        append(names, frame);
        example("Notifications", ExamplesPage::notifications);
        example("Level bar", ExamplesPage::level);
        example("Menu", ExamplesPage::menu);
        example("jeb_", ExamplesPage::jeb);
        example("Toasts", ExamplesPage::toasts);
        example("XP bar", ExamplesPage::xp);
        example("Shortcuts", ExamplesPage::shortcuts);
        frame.append(notifications());
    }

    private void example(String name, Supplier<UIElement> make) {
        Button pick = new Button(name);
        pick.addClass("pick");
        pick.onPressed.connect(() -> {
            frame.removeAll();
            frame.append(make.get());
        });
        names.append(pick);
    }

    // ── Modern ──────────────────────────────────────────────────────────────────────────────

    private static UIElement notifications() {
        UIElement saved = box("note saved", box("world", box("tick")),
                box("words", text("what", "Riverside saved"), text("more", "214 days, 38 MB")), box("time"));
        UIElement friend = box("note friend", box("face", text("", "M")),
                box("words", text("what", "Mia joined your world"), text("more", "Waiting at the front gate")), box("time"));
        UIElement failed = box("note failed", box("cross"),
                box("words", text("what", "Couldn't upload Riverside"), text("more", "It's 12 MB too big")),
                box("fix", text("", "Make room")));
        UIElement notes = box("notes", saved, friend, failed);
        removeAfter(failed, "refuse", notes);
        return box("scene notifications-scene", notes);
    }

    private static UIElement level() {
        return box("scene level-scene", box("level",
                box("top",
                        box("num", text("digits old", "12"), text("digits new", "13")),
                        box("lines",
                                box("line", text("big old", "Builder"), text("big new", "Level 13")),
                                box("line", text("little old", "360 XP to go"),
                                        text("little new", "You can now build above the clouds"))),
                        box("gain", text("", "+360 XP"))),
                box("bar", box("earned"), box("fill", box("wave")))));
    }

    private static UIElement menu() {
        return box("scene menu-scene", box("choices",
                box("choice", text("word", "Continue"), text("note-text", "Riverside, day 214")),
                box("choice", text("word", "New world")),
                box("choice", text("word", "Friends"), text("note-text", "3 online")),
                box("choice", text("word", "Settings")),
                box("choice", text("word", "Quit"))));
    }

    // ── In Minecraft style ──────────────────────────────────────────────────────────────────

    private static UIElement jeb() {
        EntityView sheep = new EntityView(CgEntityRef.parse("sheep{CustomName:'{\"text\":\"jeb_\"}'}"));
        sheep.pose().set(CgEntityPose.parse("body 62 head 30 4"));
        sheep.addClass("sheep");
        return box("scene jeb-scene", box("pen", box("pen-glow", box("wool")), box("pen-edge", box("wool")),
                box("field", box("garden"), box("dusk"), box("shade"), sheep,
                        text("name-tag", "jeb_"), text("fact", "One sheep, sixteen colours of wool"),
                        box("shear", item("tool", "shears"), text("", "Shear")))));
    }

    private static UIElement toasts() {
        UIElement last = toast("short", "emerald", "You need 38 more emeralds", "A saddle costs 50");
        UIElement toasts = box("toasts", toast("home", "red_bed", "Home set", "You will wake up at Riverside"),
                toast("pal", "bone", "Fang joined your party", "4 of 5 wolves"), last);
        removeAfter(last, "refuse", toasts);
        return box("scene toasts-scene", toasts);
    }

    private static UIElement toast(String kind, String item, String title, String detail) {
        return box("toast " + kind, item("icon", item),
                box("says", text("title", title), text("detail", detail)), box("left"));
    }

    private static UIElement xp() {
        UIElement track = box("track", box("green", box("shine-through")));
        for (int i = 0; i < 9; i++) {
            track.append(box("notch"));
        }
        track.append(box("notes-flash"));
        return box("scene xp-scene", box("hud",
                box("count", text("lv was", "29"), text("lv now", "30")), track,
                box("said", item("book", "enchanted_book"), text("", "Level 30. The best enchantments are open."))));
    }

    private static UIElement shortcuts() {
        return box("scene shortcuts-scene", box("rows", text("place", "Riverside"),
                row("", "filled_map", "Map", "", "M"),
                row("", "bundle", "Backpack", "41 / 54", "E"),
                row(" ready", "writable_book", "Quests", "2 ready", "J"),
                row("", "blaze_powder", "Abilities", "", "K"),
                row("", "comparator", "Settings", "", "O")));
    }

    private static UIElement row(String kind, String item, String name, String amount, String key) {
        UIElement row = box("row" + kind, item("thing", item), text("called", name));
        if (!amount.isEmpty()) {
            row.append(text("amount", amount));
        }
        row.append(box("key", text("", key)));
        return row;
    }

    // ── Making elements ─────────────────────────────────────────────────────────────────────

    /** Takes {@code all} off the page once {@code last} has finished the animation called {@code name}. */
    private static void removeAfter(UIElement last, String name, UIElement all) {
        last.onAnimation.connect(event -> {
            if (event.name().equals(name) && event.phase() == AnimationPhase.END) {
                all.removeSelf();
            }
        });
    }

    private static ItemView item(String name, String item) {
        ItemView view = new ItemView(CgItemStack.of("minecraft:" + item, 1));
        view.addClass(name);
        return view;
    }

    /** An element with these classes, with a space between them, holding {@code inside}. */
    private static UIElement box(String names, UIElement... inside) {
        UIElement box = new UIElement();
        for (String name : names.split(" ")) {
            box.addClass(name);
        }
        for (UIElement each : inside) {
            box.append(each);
        }
        return box;
    }

    private static UIText text(String names, String words) {
        UIText text = new UIText(words);
        for (String name : names.split(" ")) {
            if (!name.isEmpty()) {
                text.addClass(name);
            }
        }
        return text;
    }
}
