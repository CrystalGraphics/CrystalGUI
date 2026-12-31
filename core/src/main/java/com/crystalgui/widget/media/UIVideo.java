package com.crystalgui.widget.media;

import com.crystalgraphics.api.texture.CgTexture;
import com.crystalgraphics.media.CgMediaEvent;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.subtitle.CgCueSpan;
import com.crystalgraphics.media.subtitle.CgTextCue;
import com.crystalgraphics.platform.CgFileDialog;
import com.crystalgraphics.render.graph.CgRecording;
import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.DrawableAlign;
import com.crystalgui.style.property.visual.ObjectFit;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.Fullscreen;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.TransferProvider;
import com.crystalgui.ui.service.UiFileDialog;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.display.UIImage;
import com.crystalgui.widget.text.UIText;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import com.crystalgui.style.property.visual.text.FontStyle;
import com.crystalgui.style.property.visual.text.FontWeight;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

import javax.annotation.Nullable;

/**
 * Plays a film: click to play or pause, double-click or the button at the end of its bar to fill the screen.
 *
 * <pre>{@code
 * UIVideo trailer = new UIVideo("mymod:video/trailer.webm");
 * trailer.loop(true).autoplay(true);
 * trailer.controls(false);                  // a moving backdrop
 * page.append(trailer);
 * }</pre>
 *
 * <pre>{@code
 * UIVideo clip = new UIVideo();             // a file you already hold
 * clip.source("clip.mp4", bytes);
 * clip.fullScreen(true);
 * }</pre>
 *
 * <ul>
 *   <li>The picture keeps its shape, centred, whatever size the element is given.</li>
 *   <li>It needs a size from the sheet or the caller: it does not take the film's.</li>
 *   <li>Keys as {@link UIMedia}, and F fills the screen, Esc leaves it.</li>
 * </ul>
 */
public class UIVideo extends UIMedia {

    public static final Name NAME = Name.of("video");
    public static final String FULLSCREEN_STATE = Fullscreen.STATE;

    public static final State<UIVideo, String> SRC = State.<UIVideo, String>of("src", StateTypes.STRING,
                    UIVideo::src, UIVideo::src, "").omittedWhen("")
            .describedAs("The film: a resource id, a data: URL or a web address.");

    public static final WidgetContract<UIVideo> CONTRACT = WidgetContracts.register(
            WidgetContract.of(UIVideo.class, "video").state(SRC).build());

    private static final float CLICK_HOLD = 0.25f, NOTICE_SECONDS = 3f;

    private final Screen screen = new Screen();
    private final UIImage poster = new UIImage();
    private final UIElement captions = new UIElement();
    /** What turning the subtitles on or off says, over the top of the film. */
    private final UIElement notice = new UIElement();
    private @Nullable Connection noticeUp;
    private String posterAddress = "";
    private boolean started, barUp;
    /** A single click's play or pause, held until it cannot be the first of a double click. */
    @Nullable
    private Connection click;
    /** Puts the window back as it was before full screen. */
    @Nullable

    public UIVideo() {
        super(NAME);
        screen.addClass("media-screen");
        screen.onMouseDown.connect(event -> {
            if (event.getButtonId() != 0) return;
            UIDocument document = document();
            if (document != null) document.focus().requestPointerFocus(UIVideo.this);
            pressed(event.getDetail());
        });
        ActionButton full = ActionButton.command(MediaCommands.FULL_SCREEN).context(this)
                .icon(ActionIcons.FULL_SCREEN).whenToggled(ActionIcons.EXIT_FULL_SCREEN, "Exit Full Screen");
        // Drawn in pieces in place of its icon, so the arrows can turn round
        full.addClass("media-bar-full");
        full.append(new SvgElement("crystalgui:ui/media/expand.svg").addClass("media-bar-expand").setHitTest(false));
        bar().ends(bar().named(full));
        poster.addClass("media-poster");
        poster.setHitTest(false);
        poster.setDisplayed(false);
        captions.addClass("media-captions");
        captions.setHitTest(false);
        notice.addClass("media-notice");
        notice.setHitTest(false);
        append(screen, captions, poster, notice, errorLine(), bar());
        TransferProvider.of(TransferFiles.class, "Add Subtitles", dropped -> addSubtitles(dropped.files()))
                .only(dropped -> dropped.files().stream().anyMatch(UIVideo::isSubtitles))
                .on(this);
    }

    // Every second press makes a double click of the pair before it
    private void pressed(int detail) {
        UIDocument document = document();
        if (document == null) return;
        boolean held = click != null && click.isConnected();
        if (held) click.disconnect();
        if (detail % 2 == 1) {
            click = document.scheduler().after(this, CLICK_HOLD, this::toggle);
            return;
        }
        // A second press slower than the hold finds the first already done, and undoes it
        if (!held) toggle();
        fullScreen(!isFullScreen());
    }

    public UIVideo(String src) {
        this();
        src(src);
    }

    /**
     * Offers subtitle files on this computer (ASS, SSA, SubRip or WebVTT) beside the film's own tracks, and shows the
     * first. Other files are ignored. Dropping such a file on the video does the same.
     *
     * <pre>{@code
     * video.addSubtitles(List.of(Paths.get("subs/Episode 2.ass")));
     * }</pre>
     */
    public UIVideo addSubtitles(List<Path> files) {
        boolean first = true;
        for (Path each : files) {
            if (!isSubtitles(each)) continue;
            String name = each.getFileName().toString();
            String label = name.substring(0, name.lastIndexOf('.'));
            addTrack(each.toAbsolutePath().toString(), "", label, false);
            if (first) showSubtitles("", label);
            first = false;
        }
        return this;
    }

    @Override
    public void toggleSubtitles() {
        CgMediaPlayer playing = player();
        if (playing != null && playing.textTracks().isEmpty()) announce(new UIText("No subtitles"));
        else super.toggleSubtitles();
    }

    // Every way of choosing comes through here: the button, its key and both menus
    @Override
    public void showSubtitles(int index) {
        super.showSubtitles(index);
        CgMediaPlayer playing = player();
        if (playing == null) return;
        if (index < 0 || index >= playing.textTracks().size()) {
            announce();
            return;
        }
        UIElement settings = new UIElement();
        settings.append(new UIText("Click"), new UIElement().addClass("media-notice-cog"), new UIText("for settings"));
        announce(new UIText(MediaCommands.name(playing.textTracks().get(index), "Subtitles", index)), settings);
    }

    /* The lines to say for a while; none takes down what is up */
    private void announce(UIElement... lines) {
        if (noticeUp != null) noticeUp.disconnect();
        notice.setState("shown", lines.length > 0);
        UIDocument document = document();
        if (lines.length == 0 || document == null) return;
        notice.removeAll();
        for (UIElement line : lines) notice.append(line.addClass("media-notice-line"));
        noticeUp = document.scheduler().after(this, NOTICE_SECONDS, () -> notice.setState("shown", false));
    }

    /** Asks for subtitle files with the system's dialog, starting beside the film. */
    void chooseSubtitles() {
        CgFileDialog dialog = CgFileDialog.files().title("Add Subtitles").filter("Subtitles", "*.ass;*.ssa;*.srt;*.vtt");
        Path film = file();
        if (film != null && film.getParent() != null) dialog.in(film.getParent().toString());
        UiFileDialog.show(dialog, this::addSubtitles);
    }

    private static boolean isSubtitles(Path file) {
        String name = String.valueOf(file.getFileName()).toLowerCase(Locale.ROOT);
        return name.endsWith(".ass") || name.endsWith(".ssa") || name.endsWith(".srt") || name.endsWith(".vtt");
    }

    /** A picture shown until it first plays. */
    public UIVideo poster(String address) {
        posterAddress = Objects.requireNonNull(address, "address");
        poster.src().set(address);
        poster.setDisplayed(!started && !address.isEmpty());
        return this;
    }

    @Override
    void cues(List<CgTextCue> cues) {
        captions.removeAll();
        // Never player(): this is heard as one is let go, and would open another that nothing releases
        CgMediaPlayer playing = playerIfOpen();
        int shown = playing == null ? -1 : playing.textTrack();
        String language = shown < 0 ? "" : playing.textTracks().get(shown).language();
        for (CgTextCue cue : cues) {
            UIElement line = line(cue);
            // Which face a system falls back to, for kana and ideographs alike, is the language's
            if (!language.isEmpty()) line.set(Attribute.LANG, language);
            captions.append(line);
        }
    }

    /* A cue with no tags is one text; a styled one is a block of runs, a ruby box each word with a reading */
    private static UIElement line(CgTextCue cue) {
        UIElement line;
        if (cue.markup().indexOf('<') < 0) {
            line = new UIText(cue.plain());
        } else {
            line = new UIElement().addClass("media-cue-styled");
            look(line, cue.classes());
            for (CgCueSpan span : cue.spans()) {
                UIElement run = run(span.text(), span.color(), span);
                if (span.ruby() == null) {
                    line.append(run);
                    continue;
                }
                UIElement ruby = new UIElement().addClass("media-ruby");
                if (span.classes().contains("under")) ruby.addClass("media-ruby-under");
                ruby.append(run).append(run(span.ruby(), span.rubyColor(), span).addClass("media-rt"));
                line.append(ruby);
            }
        }
        line.addClass("media-cue");
        // A cue that says where it goes is put there; the rest stack at the bottom
        float at = cue.line();
        boolean placed = !Float.isNaN(at) && (cue.percent() || at >= 0);
        line.setState("placed", placed);
        if (!placed) return line;
        line.layout(l -> l.topPercent(cue.percent() ? at : at * 6f));
        line.addClass("media-cue-line-" + cue.lineAlign().name().toLowerCase(Locale.ROOT));
        if (!Float.isNaN(cue.position())) {
            line.layout(l -> l.leftPercent(cue.position()));
            line.addClass("media-cue-at-" + cue.align().name().toLowerCase(Locale.ROOT));
        }
        return line;
    }

    /* A class that carries a value hands it to the stylesheet; the rest are the stylesheet's own */
    private static void look(UIElement element, Set<String> classes) {
        for (String each : classes) {
            if (each.startsWith("edgecolor-")) {
                element.setVariable("--cue-edge", "#" + each.substring(10));
            } else if (each.startsWith("size-")) {
                element.setVariable("--cue-scale", percent(each.substring(5)));
                element.addClass("media-cue-sized");
            } else if (each.startsWith("bg-")) {
                element.setVariable("--cue-bg", "#" + each.substring(3));
                element.addClass("media-cue-boxed");
            } else {
                element.addClass("media-cue-" + each);
            }
        }
    }

    /* "125" as the factor 1.25; a file that names no number keeps the player's size */
    private static String percent(String given) {
        try {
            return Float.toString(Math.max(25, Math.min(400, Integer.parseInt(given))) / 100f);
        } catch (NumberFormatException e) {
            return "1";
        }
    }

    private static UIElement run(String words, int color, CgCueSpan span) {
        UIText run = new UIText(words);
        run.addClass("media-run");
        look(run, span.classes());
        if (color != 0) run.generalStyle(g -> g.color(color));
        if (span.italic()) run.generalStyle(g -> g.fontStyle(FontStyle.ITALIC));
        if (span.bold()) run.generalStyle(g -> g.fontWeight(FontWeight.BOLD));
        return run;
    }

    @Override
    void sourceChanged() {
        cues(List.of());
        started = false;
        poster.setDisplayed(!posterAddress.isEmpty());
    }

    /**
     * Fills the screen, or goes back: over the whole UI, and the host's window over its monitor, as a web player's does.
     */
    public UIVideo fullScreen(boolean on) {
        UIDocument document = document();
        if (on == isFullScreen() || document == null) return this;
        if (on) document.fullscreen().request(this);
        else document.fullscreen().exit(this);
        bar().stir();
        return this;
    }

    public boolean isFullScreen() {
        UIDocument document = document();
        return document != null && document.fullscreen().is(this);
    }

    @Override
    void opened(CgMediaPlayer player) {
        // Paused, there is one picture to draw: when it arrives, and after each seek
        player.on(CgMediaEvent.LOADEDDATA, screen::repaint);
        player.on(CgMediaEvent.CANPLAY, screen::repaint);
        player.on(CgMediaEvent.SEEKED, screen::repaint);
        player.on(CgMediaEvent.CUECHANGE, screen::repaint);
    }

    @Override
    void released() {
        cues(List.of());
        screen.repaint();
    }

    @Override
    void frame(CgMediaPlayer player, float seconds) {
        if (!started && (!player.paused() || player.currentTime() > 0)) {
            started = true;
            poster.setDisplayed(false);
        }
        boolean up = !bar().isResting();
        // Paused too: the subtitles move out from under the bar, or back
        if (player.hasVideo() && (!player.paused() || up != barUp)) screen.repaint();
        barUp = up;
    }

    /** Where the film is drawn. */
    private final class Screen extends UIElement {

        @Nullable
        private CgMediaPlayer playing;
        @Nullable
        private CgTexture picture;
        /** The picture's size in device pixels this paint. */
        private int shownWidth, shownHeight;
        /** Kept, so a paint makes no lambda. A paint only records, so the picture is converted in its recording. */
        private final Consumer<CgRecording> convert =
                recording -> picture = playing.frame(recording, shownWidth, shownHeight);

        @Override
        public void paintContent(CgUiPaintContext ctx, Box box) {
            playing = playerIfOpen();
            if (playing == null) return;
            int w = playing.videoWidth(), h = playing.videoHeight();
            if (w <= 0 || h <= 0) return;
            ComputedStyle style = UIVideo.this.computedStyle();
            ObjectFit fit = style.get(StylePropertyRegistry.OBJECT_FIT);
            float contain = Math.min(box.width() / w, box.height() / h);
            float scale = switch (fit) {
                case FILL, CONTAIN -> contain;
                case COVER -> Math.max(box.width() / w, box.height() / h);
                case NONE -> 1;
                case SCALE_DOWN -> Math.min(1, contain);
            };
            float width = fit == ObjectFit.FILL ? box.width() : w * scale;
            float height = fit == ObjectFit.FILL ? box.height() : h * scale;
            DrawableAlign at = style.get(StylePropertyRegistry.OBJECT_POSITION);
            shownWidth = Math.round(width * ctx.canvas().deviceScale());
            shownHeight = Math.round(height * ctx.canvas().deviceScale());
            float top = (box.height() - height) * at.yFactor() + at.yOffset();
            playing.subtitleLift(covered(top, height));
            picture = null;
            ctx.passes(convert);
            if (picture == null) return;
            // The element clips what cover and none spill
            ctx.canvas().image(picture, (box.width() - width) * at.xFactor() + at.xOffset(), top, width, height);
        }

        /** How much of the picture's height is under the bar. */
        private float covered(float top, float height) {
            Box controls = bar().box();
            if (controls == null || bar().isResting() || height <= 0) return 0;
            Box line = bar().track().box();
            // The fade above the timeline covers nothing worth moving a line for
            return (top + height - controls.y() - (line == null ? 0 : line.y())) / height;
        }
    }
}
