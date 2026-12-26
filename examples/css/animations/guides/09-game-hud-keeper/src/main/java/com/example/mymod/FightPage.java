package com.example.mymod;

import java.util.Random;

import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** A boss fight, seen from its HUD. Four buttons stand in for the game. */
public final class FightPage extends UIElement {

    private static final int BOSS = 1500;
    private static final int PLAYER = 300;

    private final UIElement arena = box("arena", box("layer sky"), box("layer far"), box("layer mid"), box("boss"), box("layer water"), box("layer near"));
    private final UIElement numbers = box("numbers");
    private final UIElement bossBar = bar("boss-bar");
    private final UIElement playerBar = bar("player-bar");
    private final UIText playerText = text("player-text", PLAYER + "");
    private final UIElement combo = box("combo");
    private final Random random = new Random(5);

    private int boss = BOSS;
    private int player = PLAYER;
    private int hits;
    private int lane;
    private boolean guarding;

    public FightPage() {
        addClass("page");
        append(arena, numbers,
                box("top", text("boss-name", "Hrímgarð, the Bay's Keeper"), bossBar),
                box("you", text("your-name", "Mia"), playerBar, playerText),
                combo,
                box("skills", skill("strike", "Strike", 0.7, () -> hit(31 + random.nextInt(18), 0.35f)),
                        skill("heavy", "Heavy", 3, () -> hit(190 + random.nextInt(40), 1)),
                        skill("guard", "Guard", 5, () -> guard()),
                        skill("flare", "Flare", 8, () -> flare(6))));
        arena.onAnimation.connect(event -> {
            if (event.phase() == AnimationPhase.END) {
                arena.removeClass("shaking");
            }
        });
    }

    @Override
    protected void connected() {
        super.connected();
        document().scheduler().repeat(this, 6, () -> strikeBack());
    }

    /** What every hit on the boss does. The force is from 0, for a touch, to 1, for the hardest there is. */
    private void hit(int damage, float force) {
        if (boss <= 0) {
            return;
        }
        boss = Math.max(0, boss - damage);
        bossBar.setVariable("--health", "" + (float) boss / BOSS);
        number(damage, force > 0.7f);
        shake(force);
        count();
        if (boss == 0) {
            // Everything stands still for a moment, and then the bar breaks
            addClass("stopped");
            document().scheduler().after(this, 0.15, () -> {
                removeClass("stopped");
                addClass("won");
            });
        }
    }

    /** Each number has a lane of its own, so that two of them are never on top of each other. */
    private void number(int damage, boolean heavy) {
        UIText number = text("number", "" + damage);
        number.toggleClass("heavy", heavy);
        lane = (lane + 2) % 5;
        number.setVariable("--lane", "" + lane);
        number.onAnimation.connect(event -> {
            if (event.phase() == AnimationPhase.END) {
                number.removeSelf();
            }
        });
        numbers.append(number);
    }

    /** Twice the force counts four times as much, so small hits hardly shake at all. */
    private void shake(float force) {
        arena.setVariable("--force", "" + force * force);
        arena.addClass("shaking");
    }

    /** A new counter for each hit, so that its animations start again. When the ring runs out, so does the combo. */
    private void count() {
        hits++;
        combo.removeAll();
        UIElement ring = box("ring");
        ring.onAnimation.connect(event -> {
            if (event.phase() == AnimationPhase.END) {
                hits = 0;
                combo.removeAll();
            }
        });
        combo.setVariable("--heat", "" + Math.min(1f, hits / 12f));
        combo.append(ring, text("hits", "" + hits), text("hits-word", hits == 1 ? "hit" : "hits"));
    }

    private void flare(int left) {
        hit(40 + random.nextInt(25), 0.5f);
        if (left > 1) {
            document().scheduler().after(this, 0.16, () -> flare(left - 1));
        }
    }

    private void guard() {
        guarding = true;
        addClass("guarding");
        document().scheduler().after(this, 2.5, () -> {
            guarding = false;
            removeClass("guarding");
        });
    }

    private void strikeBack() {
        if (boss <= 0) {
            return;
        }
        player = Math.max(30, player - (guarding ? 12 : 85));
        playerBar.setVariable("--health", "" + (float) player / PLAYER);
        playerText.setText("" + player);
        shake(guarding ? 0.3f : 0.9f);
    }

    /** A button, and a shadow that runs round it for as long as it can't be used. */
    private UIElement skill(String icon, String name, double seconds, Runnable use) {
        UIElement shade = box("shade");
        UIElement skill = box("skill", box("icon " + icon), shade, box("flash"), text("skill-name", name));
        skill.setVariable("--seconds", seconds + "s");
        skill.onMouseDown.connect(press -> {
            if (!skill.hasClass("cooling")) {
                skill.addClass("cooling");
                document().scheduler().after(skill, seconds, () -> skill.removeClass("cooling"));
                use.run();
            }
        });
        return skill;
    }

    /** Two stripes, a red one on a pale one, and the pieces for when it breaks. */
    private static UIElement bar(String name) {
        UIElement bar = box("bar " + name, box("pale"), box("red"));
        for (int i = 0; i < 8; i++) {
            bar.append(box("shard"));
        }
        return bar;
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
