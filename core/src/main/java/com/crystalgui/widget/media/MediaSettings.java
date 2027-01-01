package com.crystalgui.widget.media;

import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.CgMediaTrack;
import com.crystalgraphics.platform.CgFileDialog;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.widget.text.UIText;
import org.joml.Vector2f;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.annotation.Nullable;

/**
 * A bar's settings: one panel over the bar, a page at a time. A row opens into its page: its rectangle grows to the
 * whole panel as the panel takes the page's size, and its name flies up to be the title. The arrow goes back, which
 * closes the page into its row again.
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
    private final List<Opened> open = new ArrayList<>();
    /** Keeps the shown page's values true. */
    private Runnable refresh = () -> {};
    @Nullable
    private UIElement page;
    /** The page being morphed away from. */
    @Nullable
    private UIElement leaving;
    /** The shown page's title, which the first page has none of. */
    @Nullable
    private UIText title;
    /** Waiting for both pages to have been laid out. */
    @Nullable
    private Runnable morph;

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
        show(this::rootPage, null, null);
        showFor(anchor, invoker);
    }

    /** Takes the shown page's size, which the sheet eases to, and keeps what it says current. */
    void tick() {
        if (!isPopoverOpen() || page == null) return;
        refresh.run();
        Box box = page.box();
        if (box == null || box.width() <= 0f) return;
        float width = box.width(), height = box.height();
        layout(l -> l.width(width).height(height));
        if (morph != null && leaving != null && leaving.box() != null) {
            Runnable start = morph;
            morph = null;
            start.run();
            page.removeClass("media-settings-arriving");
        }
    }

    /** A page, and the class of the row it opened from. */
    private record Opened(String row, Runnable page) {}

    private void go(String row, Runnable next) {
        open.add(new Opened(row, next));
        setState("paging", true);
        show(next, row, true);
    }

    private void back() {
        if (open.isEmpty()) return;
        String row = open.remove(open.size() - 1).row();
        show(open.isEmpty() ? this::rootPage : open.get(open.size() - 1).page(), row, false);
    }

    private void drop() {
        if (leaving != null) remove(leaving);
        leaving = null;
        morph = null;
    }

    /** {@code row} and {@code opening} say what to morph between, both null for a page that is simply there. */
    private void show(Runnable build, @Nullable String row, @Nullable Boolean opening) {
        drop();
        if (page != null && opening != null) {
            leaving = page;
            leaving.setHitTest(false);
            if (!opening) leaving.addClass("media-settings-closing");
        } else if (page != null) {
            remove(page);
        }
        page = new UIElement();
        page.addClass("media-settings-page");
        if (opening != null) page.addClass("media-settings-arriving");
        title = null;
        UIText left = leaving == null ? null : titleOf(leaving);
        refresh = () -> {};
        build.run();
        append(page);
        refresh.run();
        if (opening != null) morph = () -> morph(row, opening, opening ? title : left);
    }

    @Nullable
    private static UIText titleOf(UIElement page) {
        return (UIText) page.querySelector(".media-settings-title");
    }

    /**
     * Opens {@code row} into the page it leads to, or closes that page back into it. Both pages hang from the panel's
     * bottom right, so a place is as far from that corner in one as in the other, whatever size the panel is on the way.
     */
    private void morph(String rowClass, boolean opening, @Nullable UIText heading) {
        UIElement list = opening ? leaving : page, whole = opening ? page : leaving;
        UIElement row = list.querySelector("." + rowClass);
        if (row == null || row.box() == null || heading == null || heading.box() == null) {
            drop();
            return;
        }
        UIElement name = row.querySelector(".media-settings-name");
        EffectTiming motion = EffectTiming.of(this, "--motion-morph", "250ms ease");
        EffectTiming stays = motion.fill(EffectTiming.Fill.BACKWARDS), goes = motion.fill(EffectTiming.Fill.BOTH);

        Vector2f at = Box.originIn(row.box(), list.box());
        float right = list.box().width() - at.x - row.box().width();
        float bottom = list.box().height() - at.y - row.box().height();
        String shut = String.format(Locale.ROOT, "inset(%.2fpx %.2fpx %.2fpx %.2fpx round var(--radius-small))",
                whole.box().height() - bottom - row.box().height(), right, bottom,
                whole.box().width() - right - row.box().width());
        String full = "inset(0px 0px 0px 0px round var(--radius-small))";
        String lit = "rgb(from var(--fg) r g b / 14%)", unlit = "rgb(from var(--fg) r g b / 0%)";
        Keyframe asRow = Keyframe.at(opening ? 0 : 1).set("clip-path", shut).set("background-color", lit);
        Keyframe asPage = Keyframe.at(opening ? 1 : 0).set("clip-path", full).set("background-color", unlit);
        Animation grows = whole.animate(opening ? List.of(asRow, asPage) : List.of(asPage, asRow),
                opening ? stays : goes);
        UIElement gone = leaving;
        grows.onFinish.connect(done -> {
            if (leaving == gone) drop();
        });

        if (opening) {
            fade(list, 1, 0, 0, 0.35, goes);
            // The title is it, from here
            name.animate(List.of(Keyframe.at(0).set("opacity", "0"), Keyframe.at(1).set("opacity", "0")), goes);
            for (UIElement part : whole.children()) {
                if (part.querySelector(".media-settings-title") == null) fade(part, 0, 1, 0.3, 1, stays);
            }
            for (UIElement part : heading.parentElement().children()) {
                if (part != heading) fade(part, 0, 1, 0.3, 1, stays);
            }
            fly(heading, whole, name, list, stays);
        } else {
            fade(whole, 1, 0, 0, 0.6, goes);
            for (UIElement other : list.children()) {
                if (other != row) fade(other, 0, 1, 0.3, 1, stays);
            }
            for (UIElement part : row.children()) {
                if (part != name) fade(part, 0, 1, 0.5, 1, stays);
            }
            // The row's name is it, from here
            heading.animate(List.of(Keyframe.at(0).set("opacity", "0"), Keyframe.at(1).set("opacity", "0")), goes);
            fly(name, list, heading, whole, stays);
        }
    }

    private static void fade(UIElement element, int from, int to, double start, double end, EffectTiming timing) {
        element.animate(List.of(Keyframe.at(0).set("opacity", String.valueOf(from)),
                Keyframe.at(start).set("opacity", String.valueOf(from)),
                Keyframe.at(end).set("opacity", String.valueOf(to)),
                Keyframe.at(1).set("opacity", String.valueOf(to))), timing);
    }

    /** Moves {@code words} to where they are from where {@code before} is. */
    private static void fly(UIElement words, UIElement on, UIElement before, UIElement was, EffectTiming timing) {
        Vector2f to = Box.originIn(words.box(), on.box()), from = Box.originIn(before.box(), was.box());
        float x = (from.x - was.box().width()) - (to.x - on.box().width());
        float y = (from.y - was.box().height()) - (to.y - on.box().height());
        words.animate(List.of(Keyframe.at(0).set("translate", String.format(Locale.ROOT, "%.2fpx %.2fpx", x, y)),
                Keyframe.at(1).set("translate", "0px 0px")), timing);
    }

    // ── Pages ──

    private void rootPage() {
        Row loop = row("media-settings-loop", "Loop", () -> {
            playback.loop(!playback.loops());
            hide();
        });
        CgMediaPlayer player = media == null ? null : media.playerIfOpen();
        boolean files = media instanceof UIVideo && CgFileDialog.isAvailable();
        Row subtitles = null, audio = null;
        if (player != null && player.audioTracks().size() > 1) {
            audio = row("media-settings-audio", "Audio Track", () -> go("media-settings-audio", this::audioPage));
            audio.leads();
        }
        if (files || player != null && !player.textTracks().isEmpty()) {
            subtitles = row("media-settings-subtitles", "Subtitles",
                    () -> go("media-settings-subtitles", this::subtitlesPage));
            subtitles.leads();
        }
        Row speed = row("media-settings-speed-row", "Playback Speed", () -> go("media-settings-speed-row", this::speedPage));
        speed.leads();
        Row quality = null;
        if (!MediaCommands.offered(media).isEmpty()) {
            quality = row("media-settings-quality-row", "Quality",
                    () -> go("media-settings-quality-row", this::qualityPage));
            quality.leads();
        }
        Row tracks = subtitles, sound = audio, picture = quality;
        refresh = () -> {
            loop.chosen(playback.loops());
            speed.value(playback.speed() == 1 ? "Normal" : MediaBar.speedName(playback.speed()));
            if (tracks != null) tracks.value(subtitleName());
            if (sound != null) sound.value(audioName());
            if (picture != null) picture.value(chosenQuality());
        };
    }

    /* "1080p", or "Auto (720p)" for what the connection has it at */
    private String chosenQuality() {
        CgMediaPlayer player = media.playerIfOpen();
        if (player == null) return "";
        if (player.quality() >= 0) return MediaCommands.qualityName(player, player.quality());
        String playing = MediaCommands.qualityName(player, player.playingQuality());
        return playing.isEmpty() ? "Auto" : "Auto (" + playing + ")";
    }

    private void qualityPage() {
        header("Quality");
        List<Integer> offered = MediaCommands.offered(media);
        if (offered.isEmpty()) return;
        CgMediaPlayer player = media.playerIfOpen();
        List<Row> rows = new ArrayList<>();
        List<Integer> heights = new ArrayList<>();
        for (int index : offered) {
            int lines = MediaCommands.lines(player.qualities().get(index));
            Row row = choice(lines + "p", () -> MediaCommands.choose(player, index));
            if (lines >= 1080) row.badge("HD");
            rows.add(row);
            heights.add(lines);
        }
        Row auto = choice("Auto", () -> MediaCommands.choose(player, -1));
        refresh = () -> {
            CgMediaPlayer now = media.playerIfOpen();
            if (now == null) return;
            int chosen = now.quality() < 0 || now.quality() >= now.qualities().size() ? -1
                    : MediaCommands.lines(now.qualities().get(now.quality()));
            for (int i = 0; i < rows.size(); i++) rows.get(i).chosen(heights.get(i) == chosen);
            auto.chosen(now.quality() < 0);
            auto.value(now.quality() < 0 ? MediaCommands.qualityName(now, now.playingQuality()) : "");
        };
    }

    private void subtitlesPage() {
        header("Subtitles");
        CgMediaPlayer player = media.playerIfOpen();
        List<Row> rows = new ArrayList<>();
        if (player != null && !player.textTracks().isEmpty()) {
            UIElement list = scrolled("media-settings-list");
            List<CgMediaTrack> text = player.textTracks();
            rows.add(choice("Off", () -> media.showSubtitles(-1)).in(list));
            for (int i = 0; i < text.size(); i++) {
                int at = i;
                rows.add(choice(MediaCommands.name(text.get(i), "Subtitles", i), () -> media.showSubtitles(at)).in(list));
            }
        }
        if (player != null && !player.textTracks().isEmpty()) {
            Row look = row("media-settings-look", "Options", () -> go("media-settings-look", this::captionLookPage));
            look.leads();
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
        };
    }

    private static final double DELAY_STEP = 0.1;
    /* Each a class the sheet has; the first is the player's own, no class */
    private static final String[][] SIZES = {{"75", "75%"}, {"", "100%"}, {"150", "150%"}, {"200", "200%"}};
    private static final String[][] COLOURS = {{"", "White"}, {"yellow", "Yellow"}, {"green", "Green"}, {"cyan", "Cyan"}};
    private static final String[][] BACKGROUNDS = {{"none", "None"}, {"", "Shaded"}, {"solid", "Solid"}};

    private void captionLookPage() {
        header("Subtitle Options");
        UIText readout = new UIText("");
        readout.addClass("media-settings-readout");
        page.append(readout);
        UIElement delay = group("media-settings-presets");
        delay.addClass("media-settings-delay");
        delay.append(pill("media-settings-preset", "Sooner", () -> delayBy(-DELAY_STEP)),
                pill("media-settings-preset", "Reset", () -> delayBy(-MediaChoice.subtitleDelay())),
                pill("media-settings-preset", "Later", () -> delayBy(DELAY_STEP)));
        Runnable sizes = choices(SIZES, MediaChoice::subtitleSize, size -> MediaChoice.subtitles(
                MediaChoice.subtitleDelay(), size, MediaChoice.subtitleColour(), MediaChoice.subtitleBackground()));
        Runnable colours = choices(COLOURS, MediaChoice::subtitleColour, colour -> MediaChoice.subtitles(
                MediaChoice.subtitleDelay(), MediaChoice.subtitleSize(), colour, MediaChoice.subtitleBackground()));
        Runnable backgrounds = choices(BACKGROUNDS, MediaChoice::subtitleBackground, background -> MediaChoice.subtitles(
                MediaChoice.subtitleDelay(), MediaChoice.subtitleSize(), MediaChoice.subtitleColour(), background));
        refresh = () -> {
            MediaBar.say(readout, String.format(Locale.ROOT, "Delay %+.1f s", MediaChoice.subtitleDelay()));
            sizes.run();
            colours.run();
            backgrounds.run();
        };
    }

    private void delayBy(double seconds) {
        double to = Math.round((MediaChoice.subtitleDelay() + seconds) / DELAY_STEP) * DELAY_STEP;
        MediaChoice.subtitles(to, MediaChoice.subtitleSize(), MediaChoice.subtitleColour(), MediaChoice.subtitleBackground());
    }

    /* A line of pills, one chosen; answers what keeps it true */
    private Runnable choices(String[][] offered, Supplier<String> chosen, Consumer<String> choose) {
        UIElement line = group("media-settings-presets");
        List<Button> pills = new ArrayList<>();
        for (String[] each : offered) {
            Button pill = pill("media-settings-preset", each[1], () -> choose.accept(each[0]));
            pills.add(pill);
            line.append(pill);
        }
        return () -> {
            for (int i = 0; i < pills.size(); i++) pills.get(i).setState("selected", chosen.get().equals(offered[i][0]));
        };
    }

    private void audioPage() {
        header("Audio Track");
        CgMediaPlayer player = media.playerIfOpen();
        if (player == null) return;
        UIElement list = scrolled("media-settings-list");
        List<CgMediaTrack> audio = player.audioTracks();
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < audio.size(); i++) {
            int at = i;
            rows.add(choice(MediaCommands.name(audio.get(i), "Audio", i), () -> media.audioTrack(at)).in(list));
        }
        refresh = () -> {
            CgMediaPlayer now = media.playerIfOpen();
            if (now == null) return;
            for (int i = 0; i < rows.size(); i++) rows.get(i).chosen(now.audioTrack() == i);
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

    private String audioName() {
        CgMediaPlayer player = media.playerIfOpen();
        if (player == null || player.audioTrack() < 0) return "";
        return MediaCommands.name(player.audioTracks().get(player.audioTrack()), "Audio", player.audioTrack());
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
        this.title = text;
    }

    private UIElement group(String cssClass) {
        UIElement group = new UIElement();
        group.addClass(cssClass);
        page.append(group);
        return group;
    }

    /* A scroll view, not a box with overflow: only one takes the wheel */
    private UIElement scrolled(String cssClass) {
        UIElement list = new ScrollerView().addClass(cssClass);
        page.append(list);
        return list;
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

        /** Moves the row into {@code list}, a part of its page. */
        Row in(UIElement list) {
            list.append(button);
            return this;
        }

        /** Says it opens a page. */
        void leads() {
            end.addClass("media-settings-leads");
        }

        /** A small mark after the name, such as HD. */
        void badge(String text) {
            UIText badge = new UIText(text);
            badge.addClass("media-settings-badge");
            badge.setHitTest(false);
            button.insertAt(2, badge);
        }

        void value(String text) {
            MediaBar.say(value, text);
        }

        void chosen(boolean on) {
            button.setState("selected", on);
        }
    }
}
