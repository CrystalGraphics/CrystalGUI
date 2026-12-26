package com.example.mymod;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.joml.Vector2f;

import com.crystalgui.core.signal.Connection;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.text.UIText;

/**
 * A walk along a frozen bay, a giant that comes out of it, and everything the screen tells you about both.
 *
 * <p>It says what happens, with classes and variables. How that looks is in {@code bay.css}, and how it moves is in
 * {@code hud.css}.</p>
 */
public final class BayPage extends UIElement {

    private static final class Spirit {
        final String look, name, song;
        final int full;
        double health;
        double energy;
        UIElement row;

        Spirit(String look, String name, String song, int full, double health, double energy) {
            this.look = look;
            this.name = name;
            this.song = song;
            this.full = full;
            this.health = health;
            this.energy = energy;
        }
    }

    private final Spirit[] team = {
            new Spirit("fire", "Refur", "Nine Tails of Dawn", 27540, 0.93, 0.35),
            new Spirit("storm", "Úlfa", "Song of the Long Night", 30943, 0.87, 0.72),
            new Spirit("wind", "Ugla", "The Silent Wing", 24180, 0.24, 0.10),
            new Spirit("tide", "Selur", "The Turning Tide", 33610, 1, 0.70)};
    /** Where numbers jump up, from the middle of his chest, so that two in a row never cover each other. */
    private static final int[][] PLACES = {{-118, -26}, {96, 38}, {-30, -78}, {142, -44}, {-150, 58}, {24, 84}, {70, -96}, {-82, 122}, {168, 98}};
    /** What he leaves behind: its look, its name, how many, and where it lands. */
    private static final String[][] FOUND = {{"heart", "Heart of the Bay", "1", "600", "566"}, {"horn", "Splinter of a Horn", "3", "452", "588"}, {"ice", "Blue Ice", "24", "742", "584"},
            {"scale", "Frosted Scale", "6", "330", "562"}, {"salt", "White Sea Salt", "40", "860", "556"}};
    private final Random random = new Random(11);

    private final UIElement boss = box("boss", box("figure keeper"), box("figure keeper lit"));
    private final UIElement effects = box("effects"), numbers = box("numbers"), motes = box("motes"), drops = box("drops");
    private final UIElement world = box("world", box("bay"), box("deep", boss), box("foam"), effects, box("ground"), drops);
    private final UIElement quest = box("quest"), row = box("team"), bossBar = box("boss-bar"), health = box("health"), skills = box("skills");
    private final UIElement cut = box("cut"), loot = box("loot"), ending = box("ending"), pack = box("i pack");
    private Spirit active;
    private double keeper = 1;
    private int place;
    private boolean calm;
    private final List<UIElement> rows = new ArrayList<>(), left = new ArrayList<>();

    public BayPage() {
        addClass("page");
        for (int i = 0; i < team.length; i++) {
            Spirit spirit = team[i];
            spirit.row = box("spirit " + spirit.look, box("streak"), box("orb", box("icon")), box("who", text("name", spirit.name), box("life", box("fill"))), box("tip"),
                    box("face", box("picture " + spirit.look)), text("key", "" + (i + 1)));
            spirit.row.setVariable("--life", "" + spirit.health);
            spirit.row.onMouseDown.connect(press -> change(spirit));
            row.append(spirit.row);
        }
        bossBar.append(text("boss-name", "Hrímgarð"), text("boss-title", "Keeper of the Bay"), text("boss-level", "Lv. 88"),
                box("bar", box("notch a"), box("notch b"), box("notch c"), box("rail"), box("track", box("pale"), box("red"), box("gleam"))), box("end left"), box("end right"));
        for (int i = 0; i < 14; i++) {
            UIElement piece = box("piece");
            piece.setVariable("--i", "" + i);
            bossBar.append(piece);
        }
        health.append(text("level", "Lv. 80"), box("tube", box("pale"), box("green")), box("number"));
        UIElement hit = box("skill hit", box("dial"), box("icon"), text("key", "LMB"));
        UIElement skill = box("skill e", box("dial"), box("icon"), box("clock"), box("seconds"), box("ready"), text("key", "E"));
        UIElement burst = box("skill q", box("orb"), box("icon"), text("key", "Q"));
        skills.append(box("skill dash", box("dial"), box("icon"), text("key", "Shift")), hit, skill, burst);

        UIElement chart = box("chart", box("land"), box("place one"), box("place two"), box("goal"));
        UIElement hud = box("hud",
                box("emblem"), box("map", chart, box("view"), box("me"), box("rim"), text("north", "N")), box("small eye"), box("small horn"),
                quest,
                box("menu", box("i wheel"), box("i wing"), box("i star"), box("i book"), pack, box("i mask")), box("ping", box("bars"), text("", "24 ms")),
                bossBar, row, health, skills, loot);
        append(world, box("dusk"), box("hurt"), numbers, motes, hud, cut, box("white"), ending);

        quest("Cross the frozen bay", "gem", "240m");
        change(team[0]);
        world.onMouseDown.connect(press -> {
            if (press.getButtonId() == 1 && hasClass("met")) {
                lose(1);        // the right button beats him at once, for trying out the end
            } else {
                world();
            }
        });
        hit.onMouseDown.connect(press -> strike());
        skill.onMouseDown.connect(press -> skill());
        burst.onMouseDown.connect(press -> burst());
        setFocusPolicy(FocusPolicy.CLICK);        // so that it hears the keys after a click
        onKeyDown.connect(key -> {
            int code = key.getKeyCode();
            if (key.isRepeat()) {
                return;
            }
            if (code >= CgKeyCodes.KEY_1 && code < CgKeyCodes.KEY_1 + team.length) {
                change(team[code - CgKeyCodes.KEY_1]);
            } else if (code == CgKeyCodes.KEY_E) {
                skill();
            } else if (code == CgKeyCodes.KEY_Q) {
                burst();
            } else if (code == CgKeyCodes.KEY_F) {
                take();
            }
        });
        loot.onMouseDown.connect(press -> take());
        onMouseMove.connect(move -> {
            Vector2f spot = toLocal(move.getPosition().x(), move.getPosition().y());
            setVariable("--x", "" + (spot.x / box().width() * 2 - 1));
        });
    }

    private void world() {
        if (hasClass("won")) {
            if (calm) {
                sleep();
                document().scheduler().nextFrame(this, this::world);
            }
            return;
        }
        if (hasClass("fight")) {
            strike();
            return;
        }
        calm = false;
        addClass("fight");
        later(0.9, () -> quest("Defeat Hrímgarð", "goal", "He's right in front of you"));
        later(2.4, () -> addClass("met"));
        later(7.4, () -> attack(0.34));
    }

    /** He hits back every few seconds, for as long as he's there. */
    private void attack(double share) {
        if (hasClass("won")) {
            return;
        }
        if (!hasClass("singing") && !hasClass("storm")) {
            hurt(share);
        }
        later(4.5, () -> attack(share == 0.34 ? 0.30 : 0.34));
    }

    /** Everything as it was before he came, so that he can come again. */
    private void sleep() {
        for (String each : new String[] {"fight", "met", "won", "storm", "ouch"}) {
            removeClass(each);
        }
        keeper = 1;
        bossBar.setVariable("--life", "1");
        empty(loot);
        empty(drops);
        empty(effects);
        for (Spirit each : team) {
            each.health = Math.max(each.health, 0.8);
        }
        show();
    }

    private void quest(String words, String mark, String far) {
        for (UIElement old : new ArrayList<>(quest.children())) {
            old.addClass("done");
            later(0.5, old::removeSelf);
        }
        quest.append(box("task", box("mark " + mark), box("lines", text("words", words), box("under"), text("far", far))));
    }

    /** Another spirit steps forward. */
    private void change(Spirit spirit) {
        if (active == spirit) {
            return;
        }
        active = spirit;
        for (Spirit each : team) {
            each.row.toggleClass("on", each == spirit);
            toggleClass("as-" + each.look, each == spirit);
        }
        skills.removeClass("turned");
        health.removeClass("turned");
        if (document() != null) {
            health.addClass("swapped");
            later(0.1, () -> health.removeClass("swapped"));
            document().scheduler().nextFrame(this, () -> {
                skills.addClass("turned");
                health.addClass("turned");
            });
        }
        show();
        if (hasClass("met")) {
            effect("hit", 600, 300, 520, 0);
        }
    }

    private void strike() {
        if (!hasClass("met") || keeper <= 0) {
            return;
        }
        boolean great = random.nextInt(4) == 0;
        effect("slash", 600, 290, 470, -60 + random.nextInt(120) + (random.nextBoolean() ? 180 : 0));
        later(0.07, () -> {
            damage(great ? 4200 + random.nextInt(900) : 980 + random.nextInt(520), great, 0.028);
            energy(0.03);
        });
    }

    private void skill() {
        if (!hasClass("met") || keeper <= 0 || skills.hasClass("cooling")) {
            return;
        }
        skills.addClass("cooling");
        later(6.2, () -> {
            skills.removeClass("cooling");
            skills.addClass("back");
            later(0.6, () -> skills.removeClass("back"));
        });
        for (int i = 0; i < 3; i++) {
            int turn = i * 118 - 40;
            later(i * 0.12, () -> effect("slash", 600, 290, 620, turn));
        }
        later(0.30, () -> {
            effect("hit big", 600, 290, 760, 0);
            shake("hard");
            word(active.look.equals("fire") ? "Melt" : "Shatter");
            damage(14862, true, 0.10);
        });
        for (int i = 0; i < 6; i++) {
            later(0.55 + i * 0.09, () -> mote());
        }
        later(1.35, () -> {
            energy(0.30);
            for (Spirit each : team) {
                if (each != active) {
                    each.energy = Math.min(1, each.energy + 0.16);
                }
            }
            show();
        });
    }

    /** The strongest thing a spirit can do: everything stops, it looks at you, and then the storm comes. */
    private void burst() {
        if (active.energy < 1 || keeper <= 0 || hasClass("singing")) {
            return;
        }
        active.energy = 0;
        addClass("singing");
        cut.append(box("band " + active.look, box("rush"), box("picture " + active.look), box("shine"), text("song", active.song), text("singer", active.name)));
        later(1.25, () -> {
            removeClass("singing");
            empty(cut);
            show();
            addClass("storm");
            effects.append(box("bloom"));
            shake("quake");
        });
        for (int i = 0; i < 9; i++) {
            later(1.45 + i * 0.13, () -> damage(6100 + random.nextInt(2400), false, 0.02));
        }
        later(2.75, () -> {
            effect("hit big", 600, 280, 980, 0);
            shake("quake");
            number("great huge", 68213, 600, 210);
            lose(1);
        });
    }

    private void damage(int amount, boolean great, double share) {
        int[] at = PLACES[place++ % PLACES.length];
        number(great ? "great" : "small", amount, 600 + at[0], 270 + at[1]);
        boss.removeClass("struck");
        document().scheduler().nextFrame(this, () -> boss.addClass("struck"));
        if (great) {
            shake("soft");
        }
        lose(share);
    }

    private void lose(double share) {
        keeper = Math.max(hasClass("storm") || share == 1 ? 0 : 0.2, keeper - share);
        if (share < 1 && keeper == 0) {
            keeper = 0.06;
        }
        bossBar.setVariable("--life", "" + keeper);
        if (keeper == 0) {
            later(0.25, this::win);
        }
    }

    private void hurt(double share) {
        effect("hit cold", 600, 250, 420, 0);
        later(0.30, () -> {
            removeClass("ouch");
            document().scheduler().nextFrame(this, () -> addClass("ouch"));
            active.health = Math.max(0.12, active.health - share);
            shake("hard");
            show();
        });
    }

    private void win() {
        if (hasClass("won")) {
            return;
        }
        addClass("won");
        show();
        quest("The bay is calm", "gem", "Quest complete");
        for (int i = 0; i < FOUND.length; i++) {
            String[] each = FOUND[i];
            UIElement drop = box("drop " + each[0], box("beam"), box("spark"));
            drop.setVariable("--to-x", each[3] + "px");
            drop.setVariable("--to-y", each[4] + "px");
            later(0.7 + i * 0.09, () -> drops.append(drop));
            left.add(drop);
        }
        later(1.5, () -> ending.append(box("ribbon", box("wing-left"), text("calm", "The Bay Is Calm"), box("wing-right"), text("under-calm", "Hrímgarð sleeps again"))));
        later(4.0, () -> {
            ending.children().get(0).addClass("gone");
            later(0.5, () -> empty(ending));
        });
        later(4.3, this::list);
    }

    /** Everything that lies near you, the best first. */
    private void list() {
        loot.removeClass("empty");
        loot.append(box("press", text("key", "F")), box("point"));
        for (int i = 0; i < FOUND.length; i++) {
            String[] each = FOUND[i];
            UIElement row = box("found " + each[0], box("pill"), box("shimmer"), box("item"));
            if (!each[2].equals("1")) {
                row.append(text("badge", each[2]));
            }
            row.append(text("called", each[1]));
            row.setVariable("--i", "" + i);
            loot.append(row);
            rows.add(row);
        }
    }

    /** The first thing on the list goes into your bag. */
    private void take() {
        if (rows.isEmpty()) {
            return;
        }
        String look = FOUND[FOUND.length - rows.size()][0];
        rows.remove(0).addClass("taken");
        left.remove(0).addClass("taken");
        loot.toggleClass("empty", rows.isEmpty());
        calm = rows.isEmpty();
        UIElement flying = box("flying " + look, box("item"));
        motes.append(flying);
        later(0.52, () -> {
            flying.removeSelf();
            pack.removeClass("bump");
            document().scheduler().nextFrame(this, () -> pack.addClass("bump"));
        });
    }

    private void energy(double more) {
        active.energy = Math.min(1, active.energy + more);
        show();
    }

    private void show() {
        for (Spirit each : team) {
            each.row.setVariable("--life", "" + each.health);
            each.row.toggleClass("weak", each.health < 0.3);
            each.row.toggleClass("full", each.energy >= 1);
        }
        health.setVariable("--life", "" + active.health);
        health.setVariable("--now", "" + (int) Math.round(active.full * active.health));
        health.setVariable("--all", "" + active.full);
        toggleClass("low", active.health < 0.3 && !hasClass("won"));
        skills.setVariable("--fill", "" + active.energy);
        skills.toggleClass("full", active.energy >= 1);
    }

    private void effect(String kind, int x, int y, int size, int turn) {
        UIElement effect = box("effect " + kind);
        effect.setVariable("--left", (x - size / 2) + "px");
        effect.setVariable("--top", (y - size / 2) + "px");
        effect.setVariable("--size", size + "px");
        effect.setVariable("--turn", turn + "deg");
        effects.append(effect);
        later(0.8, effect::removeSelf);
    }

    private void number(String kind, int amount, int x, int y) {
        UIElement number = box("number-at " + kind, text("amount", String.format("%,d", amount)));
        number.setVariable("--left", x + "px");
        number.setVariable("--top", y + "px");
        numbers.append(number);
        later(1.6, number::removeSelf);
    }

    private void word(String words) {
        UIElement word = box("number-at word", text("amount", words));
        word.setVariable("--left", "740px");
        word.setVariable("--top", "190px");
        numbers.append(word);
        later(1.6, word::removeSelf);
    }

    private void mote() {
        UIElement mote = box("mote", box("light"));
        mote.setVariable("--from-x", (560 + random.nextInt(90)) + "px");
        mote.setVariable("--from-y", (220 + random.nextInt(130)) + "px");
        motes.append(mote);
        later(0.85, mote::removeSelf);
    }

    private void shake(String how) {
        for (String each : new String[] {"soft", "hard", "quake"}) {
            world.removeClass(each);
        }
        document().scheduler().nextFrame(this, () -> world.addClass(how));
    }

    private Connection later(double seconds, Runnable what) {
        return document() == null ? null : document().scheduler().after(this, seconds, what);
    }

    private static void empty(UIElement box) {
        List<UIElement> all = new ArrayList<>(box.children());
        all.forEach(UIElement::removeSelf);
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

    private static UIElement box(String names, UIElement... children) {
        UIElement box = new UIElement();
        for (String name : names.split(" ")) {
            box.addClass(name);
        }
        for (UIElement child : children) {
            box.append(child);
        }
        return box;
    }
}
