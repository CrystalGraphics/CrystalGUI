package com.example.mymod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.joml.Vector2f;

import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/** Calls into the sky over a frozen bay, and what answers them. */
public final class CallsPage extends UIElement {

    /** What one call can bring: its picture, its name, what it is and how many stars it has. */
    private static final class Prize {
        final String picture, name, kind;
        final int stars;

        Prize(String picture, String name, String kind, int stars) {
            this.picture = picture;
            this.name = name;
            this.kind = kind;
            this.stars = stars;
        }
    }

    /** One banner. The first of its prizes is the large one on it, and the next two are the small ones. */
    private static final class Banner {
        final String one, two, line;
        final Prize[] on, ten;

        Banner(String one, String two, String line, Prize... all) {
            this.one = one;
            this.two = two;
            this.line = line;
            this.on = Arrays.copyOf(all, 3);
            this.ten = Arrays.copyOfRange(all, 3, 13);
        }
    }

    private static final Prize SWORD = new Prize("sword", "Icebreaker", "Sword", 3), SPEAR = new Prize("spear", "Harbour Pike", "Spear", 3),
            AXE = new Prize("axe", "Floe Splitter", "Axe", 3), BOW = new Prize("bow", "Gull's Reach", "Bow", 3),
            SHIELD = new Prize("shield", "Breakwater", "Shield", 3), WOLF = new Prize("wolf", "Úlfa", "Voice of the Pack", 4),
            OWL = new Prize("owl", "Ugla", "Eyes over the Ice", 4), KEEPER = new Prize("keeper", "Hrímgarð", "The Bay's Keeper", 5);
    /** The banners, one for each tab: who's on it, and what ten calls bring. */
    private static final Banner[] BANNERS = {
            new Banner("The Bay's", "Keeper", "He's awake this week", KEEPER, WOLF, OWL, SWORD, SPEAR, WOLF, SHIELD, AXE, BOW, OWL, SWORD, KEEPER, SHIELD),
            new Banner("The Pack's", "Voice", "She sings until Sunday", WOLF, OWL, SPEAR, SPEAR, AXE, SWORD, WOLF, BOW, SHIELD, SWORD, AXE, OWL, SPEAR),
            new Banner("The Smith's", "Table", "Forged from old ice", BOW, AXE, SHIELD, BOW, SWORD, AXE, SHIELD, OWL, SPEAR, BOW, SWORD, AXE, SHIELD)};
    /** What single calls bring, one after another, so that you can see every colour of the comet. */
    private static final Prize[] SINGLES = {SWORD, WOLF, KEEPER};
    /** How long each tier stays a shadow, in seconds. */
    private static final double[] SHADOW = {0, 0, 0, 1.1, 1.35, 2.35};

    private final UIElement sky = box("sky"), fall = box("fall", box("run behind", box("lit")), box("shock"), box("run", box("lit")), box("blaze")), white = box("white");
    private final UIElement stage = box("stage"), results = box("results");
    private final UIElement skip = text("skip", "Skip  »");
    private final UIElement banner = box("banner"), tabs = box("tabs");
    private final List<Connection> waiting = new ArrayList<>();
    private Prize[] ten = BANNERS[0].ten, drawn = {};
    private int at = -1, singles;

    public CallsPage() {
        addClass("page");
        Button one = new Button("Call ×1"), ten = new Button("Call ×10");
        one.addClass("call");
        ten.addClass("call");
        one.append(cost("1"));
        ten.append(cost("10"));
        one.onPressed.connect(() -> call(new Prize[] {SINGLES[singles++ % SINGLES.length]}));
        ten.onPressed.connect(() -> call(this.ten));
        for (Banner each : BANNERS) {
            UIElement tab = box("tab", box("tab-art " + each.on[0].picture));
            tab.onMouseDown.connect(press -> open(each, tab));
            tabs.append(tab);
        }
        open(BANNERS[0], tabs.children().get(0));

        append(sky, box("world", box("bank left", box("lit")), box("bank right", box("lit"))), box("comet"),
                box("menu",
                        box("title", box("spark"), text("", "Calls")),
                        tabs,
                        box("purse", box("stone"), text("", "14")),
                        banner,
                        box("chance", text("", "5-star guaranteed within"), text("many", "12 calls")),
                        box("buttons", one, ten)),
                fall, box("plunge", box("floor")), stage, results, white, skip);
        stage.onMouseDown.connect(press -> next());
        results.onMouseDown.connect(press -> close());
        skip.onMouseDown.connect(press -> skip());
        onMouseMove.connect(move -> {
            Vector2f spot = toLocal(move.getPosition().x(), move.getPosition().y());
            setVariable("--x", "" + (spot.x / box().width() * 2 - 1));
            setVariable("--y", "" + (spot.y / box().height() * 2 - 1));
        });
    }

    private void open(Banner what, UIElement tab) {
        ten = what.ten;
        for (UIElement each : tabs.children()) {
            each.toggleClass("on", each == tab);
        }
        Prize first = what.on[0];
        boolean weapon = first.stars == 3;
        empty(banner);
        banner.append(box("paper", box("band"), box("band low"), box("side")),
                box("small top " + what.on[2].picture), box("small bottom " + what.on[1].picture), box((weapon ? "large weapon " : "large ") + first.picture),
                box("words", text("heading one", what.one), text("heading", what.two), box("rule"), text("up", what.line),
                        box("promise", box("spark"), text("", "Every 10 calls include at least one 4-star spirit, or better.")),
                        text("note", "Calls are free: play to earn them."), text("note", "Ends in 6 days 14 hours")),
                text("tag", weapon ? "Featured weapon" : "Featured spirit"),
                box("plate", box("frost"), box("who", text("who-name", first.name), stars(first.stars))));
    }

    /** What comes is known before anything moves. The comet falls and breaks, everything goes white, and the first prize is there. */
    private void call(Prize[] prizes) {
        if (hasClass("calling")) {
            return;
        }
        drawn = prizes;
        at = -1;
        int best = 3;
        for (Prize prize : prizes) {
            best = Math.max(best, prize.stars);
        }
        for (int i = 3; i <= 5; i++) {
            toggleClass("best" + i, i == best);
        }
        addClass("calling");
        if (prizes.length == 1) {
            later(2.55, this::reveal);
            return;
        }
        later(2.55, () -> addClass("falling"));
        later(4.3, () -> addClass("plunging"));
        later(6.4, this::reveal);
    }

    private void reveal() {
        removeClass("falling");
        removeClass("plunging");
        addClass("revealing");
        next();
    }

    private void next() {
        if (at >= 0 && !stage.hasClass("shown")) {
            return;
        }
        at++;
        if (at < drawn.length) {
            show(drawn[at]);
        } else {
            finish();
        }
    }

    /** Straight to the end, but never past a 5-star. */
    private void skip() {
        forget();
        for (int i = at + 1; i < drawn.length; i++) {
            if (drawn[i].stars == 5 || drawn.length == 1) {
                at = i - 1;
                stage.addClass("shown");
                reveal();
                return;
            }
        }
        finish();
    }

    private void finish() {
        if (drawn.length == 1) {
            close();
        } else {
            results();
        }
    }

    /** Back to the banner. */
    private void close() {
        for (String step : new String[] {"calling", "falling", "plunging", "revealing", "ended"}) {
            removeClass(step);
        }
        stage.removeClass("shown");
        empty(stage);
        empty(results);
    }

    private void later(double seconds, Runnable what) {
        waiting.add(document().scheduler().after(this, seconds, what));
    }

    private void forget() {
        waiting.forEach(Connection::disconnect);
        waiting.clear();
    }

    private void show(Prize prize) {
        stage.removeClass("shown");
        empty(stage);
        for (int i = 3; i <= 5; i++) {
            stage.toggleClass("tier" + i, i == prize.stars);
        }
        stage.append(box("backdrop"), box("figure " + prize.picture), box("spikes"), box("black"), box("name-veil"), box("name-plate", box("frost"),
                box("who", text("prize-name", prize.name), text("prize-kind", prize.kind), stars(prize.stars))));
        later(SHADOW[prize.stars], () -> stage.addClass("shown"));
    }

    /** All ten, the best ones first. */
    private void results() {
        for (String step : new String[] {"falling", "plunging", "revealing"}) {
            removeClass(step);
        }
        addClass("ended");
        empty(results);
        results.append(box("backdrop"));
        UIElement row = box("row");
        for (int stars = 5; stars >= 3; stars--) {
            for (Prize prize : drawn) {
                if (prize.stars == stars) {
                    UIElement emblem = stars == 3 ? box("emblem", box("mini " + prize.picture)) : box("emblem ice");
                    UIElement shape = box("shape", box("art " + prize.picture), box("shade"), emblem, box("sheen"));
                    UIElement card = box("card tier" + stars, box("flame"), shape, box("frame"), stars(stars), box("seed"));
                    if (stars == 5) {
                        card.append(text("new", "New"));
                    }
                    card.setVariable("--turn", (0.20 + row.children().size() * 0.108) + "s");
                    card.setVariable("--seed", "" + row.children().size());
                    row.append(card);
                }
            }
        }
        results.append(row, text("close", "Close"));
    }

    private static void empty(UIElement box) {
        new ArrayList<>(box.children()).forEach(UIElement::removeSelf);
    }

    private static UIElement cost(String many) {
        return box("cost", box("stone"), text("", "× " + many));
    }

    private static UIElement stars(int many) {
        UIElement stars = box("stars");
        for (int i = 0; i < many; i++) {
            stars.append(box("star"));
        }
        return stars;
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
