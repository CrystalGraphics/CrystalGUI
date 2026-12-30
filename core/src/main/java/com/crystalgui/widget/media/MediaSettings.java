package com.crystalgui.widget.media;

import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.CgMediaTrack;
import com.crystalgraphics.platform.CgFileDialog;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.widget.text.UIText;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;

/**
 * A bar's settings: one panel over the bar, a page at a time. A row opens its page in the same panel: the pages slide
 * past each other while the panel takes the new one's size. The arrow by the title goes back.
 *
 * <pre>{@code
 * MediaSettings settings = new MediaSettings(playback);
 * settings.toggle(corner, button);    // on the button
 * settings.tick();                    // each frame
 * }</pre>
 */
final class MediaSettings extends Popover {

    private static final float[] PRESETS = {1f, 1.25f, 1.5f, 2f, 3f};
    private static final float SPEED_STEP = 0.05f;

    private final MediaBar.Playback playback;
    /** Null where there is no sound or film behind the bar. */
    @Nullable
    private final UIMedia media;
    /** The pages over the first, the shown one last. */
    private final List<Runnable> open = new ArrayList<>();
    /** Keeps the shown page's values true. */
    private Runnable refresh = () -> {};
    @Nullable
    private UIElement page;
    /** The page sliding out, and the ticks it has had. */
    @Nullable
    private UIElement leaving;
    private int leavingFor;

    MediaSettings(MediaBar.Playback playback) {
        this.playback = playback;
        this.media = playback.media();
        addClass("media-settings");
    }

    void toggle(UIElement anchor, UIElement invoker) {
        if (isPopoverOpen()) {
            hide();
            return;
        }
        open.clear();
        setState("paging", false);
        drop();
        show(this::rootPage, null);
        showFor(anchor, invoker);
    }

    /** Takes the shown page's size, which the sheet eases to, and keeps what it says current. */
    void tick() {
        if (!isPopoverOpen() || page == null) return;
        if (leaving != null && left(leaving, ++leavingFor)) drop();
        refresh.run();
        Box box = page.box();
        if (box == null || box.width() <= 0f) return;
        float width = box.width(), height = box.height();
        layout(l -> l.width(width).height(height));
    }

    private void go(Runnable next) {
        open.add(next);
        setState("paging", true);
        show(next, "forward");
    }

    private void back() {
        if (open.isEmpty()) return;
        open.remove(open.size() - 1);
        show(open.isEmpty() ? this::rootPage : open.get(open.size() - 1), "back");
    }

    /** Whether {@code old}'s slide is over: the sheet's animation says, and one that gives none has nothing to wait for. */
    private static boolean left(UIElement old, int ticks) {
        List<Animation> slides = old.getAnimations();
        // The first tick is before its style has been computed
        if (slides.isEmpty()) return ticks > 1;
        for (Animation slide : slides) if (slide.playState() != Animation.PlayState.FINISHED) return false;
        return true;
    }

    private void drop() {
        if (leaving != null) remove(leaving);
        leaving = null;
    }

    /** {@code way} is how the panel is moving, "forward" or "back", or null for a page that is simply there. */
    private void show(Runnable build, @Nullable String way) {
        drop();
        if (page != null && way != null) {
            leaving = page;
            leavingFor = 0;
            leaving.removeClass("media-settings-forward");
            leaving.removeClass("media-settings-back");
            leaving.addClass("media-settings-leaving-" + way);
            leaving.setHitTest(false);
        } else if (page != null) {
            remove(page);
        }
        page = new UIElement();
        page.addClass("media-settings-page");
        if (way != null) page.addClass("media-settings-" + way);
        refresh = () -> {};
        build.run();
        append(page);
        refresh.run();
    }

    // ── Pages ──

    private void rootPage() {
        Row loop = row("media-settings-loop", "Loop", () -> playback.loop(!playback.loops()));
        CgMediaPlayer player = media == null ? null : media.playerIfOpen();
        boolean files = media instanceof UIVideo && CgFileDialog.isAvailable();
        Row subtitles = null;
        if (files || player != null && (!player.textTracks().isEmpty() || player.audioTracks().size() > 1)) {
            boolean audio = player != null && player.audioTracks().size() > 1;
            subtitles = row("media-settings-subtitles", audio ? "Subtitles and Audio" : "Subtitles",
                    () -> go(this::tracksPage));
            subtitles.leads();
        }
        Row speed = row("media-settings-speed-row", "Playback Speed", () -> go(this::speedPage));
        speed.leads();
        Row tracks = subtitles;
        refresh = () -> {
            loop.chosen(playback.loops());
            speed.value(playback.speed() == 1 ? "Normal" : MediaBar.speedName(playback.speed()));
            if (tracks != null) tracks.value(subtitleName());
        };
    }

    private void tracksPage() {
        header("Subtitles");
        CgMediaPlayer player = media.playerIfOpen();
        List<Row> rows = new ArrayList<>(), sounds = new ArrayList<>();
        if (player != null) {
            List<CgMediaTrack> text = player.textTracks(), audio = player.audioTracks();
            if (!text.isEmpty()) {
                rows.add(choice("Off", () -> media.showSubtitles(-1)));
                for (int i = 0; i < text.size(); i++) {
                    int at = i;
                    rows.add(choice(MediaCommands.name(text.get(i), "Subtitles", i), () -> media.showSubtitles(at)));
                }
            }
            if (audio.size() > 1) {
                heading("Audio");
                for (int i = 0; i < audio.size(); i++) {
                    int at = i;
                    sounds.add(choice(MediaCommands.name(audio.get(i), "Audio", i), () -> media.audioTrack(at)));
                }
            }
        }
        if (media instanceof UIVideo video && CgFileDialog.isAvailable()) {
            row("media-settings-add", "Add Subtitles…", () -> {
                hide();
                video.chooseSubtitles();
            });
        }
        refresh = () -> {
            CgMediaPlayer now = media.playerIfOpen();
            if (now == null) return;
            // The first is Off, track -1
            for (int i = 0; i < rows.size(); i++) rows.get(i).chosen(now.textTrack() == i - 1);
            for (int i = 0; i < sounds.size(); i++) sounds.get(i).chosen(now.audioTrack() == i);
        };
    }

    private void speedPage() {
        header("Playback Speed");
        UIText readout = new UIText("");
        readout.addClass("media-settings-readout");
        page.append(readout);

        Slider slider = new Slider();
        slider.addClass("media-settings-slider");
        slider.setRange(0.25f, 4f);
        slider.setStep(SPEED_STEP);
        // Written from the speed each frame, which must not be read back as a choice
        boolean[] following = {false};
        slider.onValueChanged.connect(value -> {
            if (!following[0]) playback.speed(value);
        });
        UIElement line = group("media-settings-adjust");
        line.append(pill("media-settings-step", "−", () -> playback.speed(stepped(-SPEED_STEP))), slider,
                pill("media-settings-step", "+", () -> playback.speed(stepped(SPEED_STEP))));

        UIElement presets = group("media-settings-presets");
        List<Button> pills = new ArrayList<>();
        for (float preset : PRESETS) {
            Button pill = pill("media-settings-preset", MediaBar.speedName(preset), () -> playback.speed(preset));
            pills.add(pill);
            presets.append(pill);
        }
        refresh = () -> {
            float speed = (float) playback.speed();
            MediaBar.say(readout, String.format(Locale.ROOT, "%.2f×", speed));
            following[0] = true;
            if (slider.getValue() != speed) slider.setValue(speed);
            following[0] = false;
            for (int i = 0; i < pills.size(); i++) {
                pills.get(i).setState("selected", Math.abs(speed - PRESETS[i]) < SPEED_STEP / 2f);
            }
        };
    }

    /** The speed a step away, on a whole step. */
    private double stepped(float by) {
        return Math.round((playback.speed() + by) / SPEED_STEP) / (double) Math.round(1 / SPEED_STEP);
    }

    private String subtitleName() {
        CgMediaPlayer player = media.playerIfOpen();
        if (player == null || player.textTrack() < 0) return "Off";
        return MediaCommands.name(player.textTracks().get(player.textTrack()), "Subtitles", player.textTrack());
    }

    // ── Parts ──

    private void header(String title) {
        UIElement header = group("media-settings-header");
        Button arrow = pill("media-settings-back-button", "", this::back);
        UIElement chevron = new UIElement();
        chevron.addClass("media-settings-arrow");
        chevron.setHitTest(false);
        arrow.append(chevron);
        UIText text = new UIText(title);
        text.addClass("media-settings-title");
        header.append(arrow, text);
    }

    private void heading(String title) {
        UIText text = new UIText(title);
        text.addClass("media-settings-heading");
        page.append(text);
    }

    private UIElement group(String cssClass) {
        UIElement group = new UIElement();
        group.addClass(cssClass);
        page.append(group);
        return group;
    }

    /** A round button. Its words are a child, not its text: a workbench pads and frames a button that has text. */
    private static Button pill(String cssClass, String text, Runnable press) {
        Button button = new Button();
        button.addClass(cssClass);
        if (!text.isEmpty()) {
            UIText words = new UIText(text);
            words.setHitTest(false);
            button.append(words);
        }
        button.onPressed.connect(press);
        return button;
    }

    /** A row for one of a list: taking it is the end of the visit, so the panel closes. */
    private Row choice(String label, Runnable take) {
        return row("media-settings-choice", label, () -> {
            take.run();
            hide();
        });
    }

    private Row row(String cssClass, String label, Runnable press) {
        Row row = new Row(label);
        row.button.addClass(cssClass);
        row.button.onPressed.connect(press);
        page.append(row.button);
        return row;
    }

    /** A line of a page: an icon the sheet gives, its name, its value, and a tick or an arrow at the far end. */
    private static final class Row {

        private final Button button = new Button();
        private final UIText value = new UIText("");
        private final UIElement end = new UIElement();

        Row(String label) {
            button.addClass("media-settings-row");
            UIElement icon = new UIElement();
            icon.addClass("media-settings-icon");
            UIText name = new UIText(label);
            name.addClass("media-settings-name");
            value.addClass("media-settings-value");
            end.addClass("media-settings-end");
            for (UIElement part : new UIElement[] {icon, name, value, end}) {
                part.setHitTest(false);
                button.append(part);
            }
        }

        /** Says it opens a page. */
        void leads() {
            end.addClass("media-settings-leads");
        }

        void value(String text) {
            MediaBar.say(value, text);
        }

        void chosen(boolean on) {
            button.setState("selected", on);
        }
    }
}
