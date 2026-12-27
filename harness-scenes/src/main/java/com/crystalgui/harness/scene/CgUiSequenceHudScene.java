package com.crystalgui.harness.scene;

import com.crystalgraphics.asset.tree.CgAssetData;
import com.crystalgraphics.asset.codec.CgAssetYaml;
import com.crystalgraphics.frame.CgWorld;
import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgraphics.asset.kind.CgSequenceKinds;
import com.crystalgraphics.sequence.CgSequencePlayer;
import com.crystalgraphics.sequence.CgSequencer;
import com.crystalgraphics.sequence.definition.CgSequenceDefinition;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.GroupEffect;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.SequenceEffect;
import com.crystalgui.style.animation.SequenceTimeline;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

import java.util.List;
import java.util.Map;

/**
 * A HUD keeping time with a CrystalGraphics sequence: an objective banner, two subtitles one after another and a marker
 * that pulses, each a group or sequence effect following the sequence's playhead through a {@link SequenceTimeline}. At
 * 3.5 s the sequence is sought back to 1 s, and the HUD goes back with it.
 *
 * <pre>{@code
 * ./gradlew :gl-debug-harness:runHarness --args="--mode=cgui-sequence-hud --seconds=7" \
 *     -Dcrystalgraphics.harness.fixedDelta=0.0166667 -Dcrystalgui.harness.sequenceHud.capture=true
 * }</pre>
 *
 * With {@code capture}, every frame of the first 6.5 s is written as {@code sequence-hud-<nnn>}.
 */
public class CgUiSequenceHudScene extends UiDocumentScene {

    private static final boolean CAPTURE = Boolean.getBoolean("crystalgui.harness.sequenceHud.capture");
    /** The frame the sequence is sought back at, and where to. */
    private static final int SEEK_AT = 210;
    private static final double SEEK_TO = 1.0;

    private static final String STYLES = """
            * { box-sizing: border-box; }
            .hud { color: #FFFFFF; display: flex; flex-direction: column; width: 100%; height: 100%; padding: 24px; background-color: #0e1116; }
            .banner { align-self: center; padding: 10px 22px; border-radius: 8px; background-color: #2b3a55; opacity: 0; }
            .banner text { font-size: 20px; font-weight: bold; color: #ffd60a; }
            .marker { position: absolute; left: 467px; top: 120px; width: 26px; height: 26px; border-radius: 13px;
                      background-color: #ff6b4b; opacity: 0; }
            .subtitles { position: absolute; left: 0px; right: 0px; bottom: 40px; height: 40px; }
            .line { display: flex; flex-direction: column; position: absolute; left: 0px; right: 0px; top: 0px; align-items: center; opacity: 0; }
            .line text { padding: 6px 14px; border-radius: 6px; background-color: #000000aa; }
            .line text { font-size: 17px; color: #ffffff; }
            .clock { position: absolute; right: 20px; top: 20px; }
            .clock text { font-size: 14px; color: #8b95a7; }
            """;

    private CgSequencer sequencer;
    private CgSequencePlayer player;
    private UIText clock;

    @Override
    protected void style(StyleEngine styles) {
        styles.addStylesheet(StyleSheet.DEFAULT);
        styles.addStylesheet(StyleSheet.parse(STYLES, "the sequence HUD scene"));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        // A sequence 6 s long with nothing in it: its playhead is what the HUD follows
        sequencer = new CgWorld().add(new CgSequencer());
        CgSequenceDefinition definition = CgSequenceDefinition.compile(CgAssetData.of("harness:hud_cue",
                CgSequenceKinds.SEQUENCE, (Map<?, ?>) CgAssetYaml.read("_v: 1\ntick_resolution: 1000\ndisplay_rate: 60\n"
                        + "range: [0, 6000]\nroles: []\ntracks: []\n"), null));
        player = sequencer.play(definition, Map.of());

        UIElement hud = new UIElement().addClass("hud");
        hud.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIElement banner = new UIElement().addClass("banner");
        banner.append(new UIText("Objective: reach the north gate"));
        UIElement marker = new UIElement().addClass("marker");
        UIElement subtitles = new UIElement().addClass("subtitles");
        UIElement first = line("Captain: The gate opens at dawn.");
        UIElement second = line("Captain: Stay close, and keep low.");
        subtitles.append(first, second);
        clock = new UIText("");
        UIElement clockBox = new UIElement().addClass("clock");
        clockBox.append(clock);
        hud.append(banner, marker, subtitles, clockBox);

        SequenceTimeline cue = new SequenceTimeline(hud, player);
        // The banner drops in, holds, and leaves; the marker pulses while it shows
        GroupEffect objective = new GroupEffect(List.of(
                new KeyframeEffect(banner, List.of(
                        Keyframe.at(0).set("opacity", "0").set("transform", "translate(0px, -20px)"),
                        Keyframe.at(0.12).set("opacity", "1").set("transform", "translate(0px, 0px)"),
                        Keyframe.at(0.88).set("opacity", "1").set("transform", "translate(0px, 0px)"),
                        Keyframe.at(1).set("opacity", "0").set("transform", "translate(0px, -20px)")),
                        EffectTiming.of(4500).delay(300)),
                new KeyframeEffect(marker, List.of(
                        Keyframe.at(0).set("opacity", "0").set("transform", "scale(0.6)"),
                        Keyframe.at(0.5).set("opacity", "1").set("transform", "scale(1.15)"),
                        Keyframe.at(1).set("opacity", "0").set("transform", "scale(0.6)")),
                        EffectTiming.of(900).delay(800).iterations(4))), EffectTiming.auto());
        // The subtitles one after the other
        SequenceEffect lines = new SequenceEffect(List.of(subtitle(first), subtitle(second)),
                EffectTiming.auto().delay(1200));
        cue.follow(new Animation(objective, AnimationTimeline.AUTO));
        cue.follow(new Animation(lines, AnimationTimeline.AUTO));
        return hud;
    }

    private static UIElement line(String words) {
        UIElement line = new UIElement().addClass("line");
        line.append(new UIText(words));
        return line;
    }

    private static KeyframeEffect subtitle(UIElement line) {
        return new KeyframeEffect(line, List.of(
                Keyframe.at(0).set("opacity", "0"), Keyframe.at(0.12).set("opacity", "1"),
                Keyframe.at(0.88).set("opacity", "1"), Keyframe.at(1).set("opacity", "0")),
                EffectTiming.of(1600).endDelay(200));
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        long n = frame.getFrameNumber() - 1;
        if (n == SEEK_AT) player.seek(SEEK_TO);
        sequencer.evaluate(frame.getDeltaTime());
        document().execute(() -> clock.setText(String.format("sequence %.2f s", player.seconds())));
        if (CAPTURE && n < 390) ctx.getArtifactService().requestClipFrame(String.format("sequence-hud-%03d", n));
    }
}
