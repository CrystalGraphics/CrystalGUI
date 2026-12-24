package com.example.moves;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.crystalgraphics.easing.CgEasings;
import com.crystalgraphics.easing.CgSpringEasing;
import com.crystalgui.style.animation.AnimatedValue;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationEffect;
import com.crystalgui.style.animation.AnimationRange;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.AnimationTrigger;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.GroupEffect;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.SequenceEffect;
import com.crystalgui.style.animation.TimelineTrigger;
import com.crystalgui.style.animation.ViewTimeline;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.text.UIText;

/** The pages the reference's clips are taken from. */
final class Pages {

    private Pages() {
    }

    private static UIElement page(UIElement... children) {
        UIElement page = new UIElement();
        page.addClass("page");
        page.append(children);
        return page;
    }

    private static UIElement buttons(Button... all) {
        UIElement row = new UIElement();
        row.addClass("buttons");
        row.append(all);
        return row;
    }

    private static List<Keyframe> across(int from, int to) {
        return Arrays.asList(Keyframe.at(0).set("transform", "translateX(" + from + "px)"),
                Keyframe.at(1).set("transform", "translateX(" + to + "px)"));
    }

    /** A card that turns once and goes, the first thing on the page. */
    static UIElement spin() {
        UIElement card = new UIElement();
        card.addClass("card");
        card.append(new UIText("Press me"));
        card.onMouseDown.attachListener((el, press) -> {
            Animation spin = card.animate(Arrays.asList(
                    Keyframe.at(0).set("transform", "rotate(0deg)"), Keyframe.at(1).set("transform", "rotate(360deg)")),
                    EffectTiming.of(800).easing("ease-out"));
            spin.onFinish.connect(done -> card.removeSelf());
        }, false, true);
        return page(card);
    }

    static UIElement control() {
        Track track = new Track("getAnimation(\"run\")");
        track.dot.addClass("running");
        Button pause = new Button("Pause"), play = new Button("Play"), reverse = new Button("Reverse"),
                fast = new Button("Twice as fast");
        pause.onPressed.connect(() -> track.dot.getAnimation("run").pause());
        play.onPressed.connect(() -> track.dot.getAnimation("run").play());
        reverse.onPressed.connect(() -> track.dot.getAnimation("run").reverse());
        fast.onPressed.connect(() -> {
            Animation run = track.dot.getAnimation("run");
            run.playbackRate(run.playbackRate() * 2);
        });
        return page(track, buttons(pause, play, reverse, fast));
    }

    static UIElement timing() {
        EffectTiming once = EffectTiming.of(1000);
        Map<String, EffectTiming> ways = new LinkedHashMap<>();
        ways.put("of(1000)", once);
        ways.put(".fill(FORWARDS)", once.fill(EffectTiming.Fill.FORWARDS));
        ways.put(".delay(700)", once.delay(700));
        ways.put(".iterations(2)", once.iterations(2));
        ways.put(".direction(ALTERNATE)", once.iterations(2).direction(EffectTiming.Direction.ALTERNATE));
        ways.put(".easing(\"ease-out\")", once.easing("ease-out"));

        UIElement page = page();
        Button play = new Button("Play");
        ways.forEach((name, timing) -> {
            Track track = new Track(name);
            page.append(track);
            play.onPressed.connect(() -> track.dot.animate(across(0, Track.LENGTH), timing));
        });
        page.append(buttons(play));
        return page;
    }

    static UIElement composite() {
        UIElement page = page();
        Button play = new Button("Play");
        for (Composite each : Composite.values()) {
            Track track = new Track(each.name());
            track.dot.addClass("resting");
            page.append(track);
            play.onPressed.connect(() -> {
                KeyframeEffect run = new KeyframeEffect(track.dot, across(0, 120), EffectTiming.of(1200));
                run.composite(each);
                track.dot.animate(run);
            });
        }
        page.append(buttons(play));
        return page;
    }

    static UIElement together() {
        UIElement sets = new UIElement();
        sets.addClass("sets");
        Button play = new Button("Play");
        for (boolean inTurn : new boolean[] {false, true}) {
            UIElement set = new UIElement();
            set.addClass("set");
            UIText title = new UIText(inTurn ? "SequenceEffect" : "GroupEffect");
            title.addClass("title");
            set.append(title);
            Track[] tracks = {new Track("first"), new Track("second"), new Track("third")};
            set.append(tracks);
            sets.append(set);
            play.onPressed.connect(() -> {
                KeyframeEffect[] runs = new KeyframeEffect[tracks.length];
                for (int i = 0; i < runs.length; i++) {
                    runs[i] = new KeyframeEffect(tracks[i].dot, across(0, Track.LENGTH),
                            EffectTiming.of(900).fill(EffectTiming.Fill.FORWARDS).easing("ease-in-out"));
                }
                List<AnimationEffect> all = Arrays.asList(runs);
                EffectTiming whole = EffectTiming.auto().fill(EffectTiming.Fill.FORWARDS);
                new Animation(inTurn ? new SequenceEffect(all, whole) : new GroupEffect(all, whole)).play();
            });
        }
        return page(sets, buttons(play));
    }

    /** Each game rises once all of it has scrolled into view, and stays. */
    static UIElement trigger() {
        ScrollerView games = new ScrollerView();
        games.addClass("games");
        for (String name : new String[] {"Moon Gate", "Riverside", "Cherry Grove", "Old Mill", "Frost Peak", "Lantern Bay"}) {
            UIElement card = new UIElement();
            card.addClass("game");
            card.append(new UIText(name));
            games.append(card);
            Animation arrive = card.animate(Arrays.asList(
                    Keyframe.at(0).set("transform", "translateX(-80px)").set("opacity", "0"), Keyframe.at(1)),
                    EffectTiming.of(500).easing("ease-out").fill(EffectTiming.Fill.BOTH));
            TimelineTrigger seen = new TimelineTrigger(new ViewTimeline(card, AnimationTimeline.Axis.BLOCK, null, null),
                    AnimationRange.parse("contain"), AnimationRange.NORMAL);
            seen.addAnimation(arrive, AnimationTrigger.Action.PLAY_ONCE, AnimationTrigger.Action.NONE);
        }
        return page(games);
    }

    /** One blink on two dots, recoloured while it plays. */
    static UIElement recolour() {
        UIElement dots = new UIElement();
        dots.addClass("buttons");
        for (int i = 0; i < 3; i++) {
            UIElement light = new UIElement();
            light.addClass("light");
            dots.append(light);
        }
        Button alert = new Button("Alert");
        alert.onPressed.connect(() -> StyleSheetRegistry.of("moves:moves")
                .keyframesRule("blink").findRule("from").setProperty("background-color", "#ff4b4b"));
        return page(dots, buttons(alert));
    }

    /** Three numbers sent the same way, each writing its dot's place. */
    static UIElement values() {
        UIElement page = page();
        Button go = new Button("Go");
        String[] names = {"0.6 seconds", "SPRING", "visual(0.5, 0.5, 0)"};
        for (int i = 0; i < names.length; i++) {
            int kind = i;
            Track track = new Track(names[i]);
            page.append(track);
            // Its stop is short of the track's end, so a bounce has room
            AnimatedValue x = new AnimatedValue(track, now -> track.dot.generalStyle(
                    style -> style.transform(Transform.translate(now.value(), 0))), 0f).threshold(0.5f);
            go.onPressed.connect(() -> {
                float to = x.target(0) == 0 ? 290 : 0;
                if (kind == 0) x.animateTo(0.6, CgEasings.EASE_OUT, to);
                else x.animateTo(kind == 1 ? AnimatedValue.SPRING : CgSpringEasing.visual(0.5, 0.5, 0), to);
            });
        }
        page.append(buttons(go));
        return page;
    }
}
