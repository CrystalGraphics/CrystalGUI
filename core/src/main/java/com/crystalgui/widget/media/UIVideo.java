package com.crystalgui.widget.media;

import com.crystalgraphics.world.placement.CgPlacement;
import com.crystalgraphics.media.CgMediaScreen;
import com.crystalgraphics.api.texture.CgTexture;
import com.crystalgraphics.media.CgMediaEvent;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.CgMediaQuality;
import com.crystalgraphics.media.CgMediaTrack;
import com.crystalgraphics.media.subtitle.CgCueSpan;
import com.crystalgraphics.media.subtitle.CgTextCue;
import com.crystalgraphics.platform.CgFileDialog;
import com.crystalgraphics.platform.rhi.CgRHI;
import com.crystalgraphics.render.graph.CgRecording;
import com.crystalgui.core.command.CommandContext;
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
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.ui.service.Fullscreen;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.TransferProvider;
import com.crystalgui.ui.service.UiFileDialog;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.display.UIImage;
import com.crystalgui.widget.text.UIText;

import java.nio.file.Path;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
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
 *   <li>Keys as {@link UIMedia}, and F fills the screen, Esc leaves it; T is theater mode inside a
 *       {@link TheaterHost}.</li>
 *   <li>{@link #stats} lays what is playing over the film, as its menu's Stats for Nerds does.</li>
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

    /** While there is no picture to show yet. */
    private static final String LOADING_STATE = "loading";

    /** From its first play until its source changes. */
    public static final String STARTED_STATE = "started";

    private static final float CLICK_HOLD = 0.25f, NOTICE_SECONDS = 3f, BEZEL_SECONDS = 1f;
    private static final String[] STATS = {"Video", "Viewport / Frames", "Current / Best", "Connection Speed", "Volume",
            "Codecs", "Color", "Buffer", "Decoder"};

    public static final String POPPED_STATE = "pip";
    private static final float PIP_WIDTH = 320;
    /* Whose picture is out in a window: one at a time */
    private static WeakReference<UIVideo> inWindow = new WeakReference<>(null);

    private final Screen screen = new Screen(true);
    private final UIImage poster = new UIImage();
    private final UIElement captions = new UIElement();
    /* Its window while the picture is out in one, and the screen in it */
    @Nullable
    private WindowFrame popped;
    @Nullable
    private Screen poppedScreen;
    /* The subtitle preferences last taken, and the classes they put on the captions */
    private int subtitleLook = -1;
    private final List<String> looks = new ArrayList<>(3);
    /** What turning the subtitles on or off says, over the top of the film. */
    private final UIElement notice = new UIElement();
    private @Nullable Connection noticeUp;
    /** The mark flashed over the middle as it plays or pauses: one for each flash, so each animates from its start. */
    private @Nullable UIElement bezel;
    /** Stats for nerds, and the value of each of its rows. */
    private final UIElement stats = new UIElement();
    private final UIText[] said = new UIText[STATS.length];
    private boolean statsUp;
    private String posterAddress = "";
    private boolean started, barUp;
    /** Whether a picture of the film has been drawn: the poster stays until one has, or a press shows black first. */
    private boolean drawn;
    /** The player's picture number last asked to be drawn, and how long ago. */
    private long drawnPicture;
    private float sinceDrawn;
    /* Places the player's sound while the document stands in the world */
    @Nullable
    private CgMediaScreen voice;
    @Nullable
    private CgMediaPlayer voiced;

    /** The style the picture was last fitted by. */
    @Nullable
    private ComputedStyle fittedBy;
    /** A single click's play or pause, held until it cannot be the first of a double click. */
    @Nullable
    private Connection click;
    /** Puts the window back as it was before full screen. */
    @Nullable

    private final ActionButton theater;
    @Nullable
    private TheaterHost theaterHost;

    public UIVideo() {
        super(NAME);
        screen.addClass("media-screen");
        whileConnected(() -> this::bringBack);
        whileConnected(() -> this::hushPanel);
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
        theater = ActionButton.command(MediaCommands.THEATER).context(this);
        theater.addClass("media-bar-theater");
        theater.append(new SvgElement("crystalgui:ui/media/theater.svg").addClass("media-bar-theater-icon").setHitTest(false));
        theater.setDisplayed(false);
        // Only where something around this video offers it
        whileConnected(() -> {
            theaterHost = CommandContext.of(this).data().get(TheaterHost.KEY);
            theater.setDisplayed(theaterHost != null);
            return () -> theaterHost = null;
        });
        bar().ends(bar().named(theater));
        bar().ends(bar().named(full));
        poster.addClass("media-poster");
        poster.setHitTest(false);
        poster.setDisplayed(false);
        captions.addClass("media-captions");
        captions.setHitTest(false);
        notice.addClass("media-notice");
        notice.setHitTest(false);
        UIElement loading = new UIElement().addClass("media-loading");
        loading.setHitTest(false);
        stats.addClass("media-stats");
        append(screen, captions, poster, loading, stats, notice, errorLine(), bar());
        TransferProvider.of(TransferFiles.class, "Add Subtitles", dropped -> addSubtitles(dropped.files()))
                .only(dropped -> dropped.files().stream().anyMatch(UIVideo::isSubtitles))
                .on(this);
    }

    private static boolean warmed;

    /**
     * Readies Java for a player's first press: builds one, once, half a second from now, and drops it. For whatever
     * shows a video that is not a player until pressed.
     *
     * <pre>{@code
     * whileConnected(() -> { UIVideo.warmUp(this); return () -> { }; });
     * }</pre>
     *
     * <p>The first one built costs several times what the next does. Nothing happens while {@code shown} is in no
     * document.</p>
     */
    public static void warmUp(UIElement shown) {
        UIDocument document = shown.document();
        if (warmed || document == null) return;
        document.scheduler().after(shown, 0.5f, () -> {
            if (warmed) return;
            warmed = true;
            new UIVideo();
        });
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
    public void toggle() {
        super.toggle();
        flash(playing() ? "crystalgui:ui/media/bezel-play.svg" : "crystalgui:ui/media/bezel-pause.svg");
    }

    private void flash(String icon) {
        UIDocument document = document();
        if (document == null) return;
        if (bezel != null) remove(bezel);
        UIElement mark = new UIElement().addClass("media-bezel");
        mark.setHitTest(false);
        UIElement circle = new UIElement().addClass("media-bezel-circle");
        circle.setHitTest(false);
        circle.append(new SvgElement(icon).addClass("media-bezel-icon").setHitTest(false));
        mark.append(circle);
        bezel = mark;
        append(mark);
        document.scheduler().after(mark, BEZEL_SECONDS, () -> {
            if (bezel == mark) {
                remove(mark);
                bezel = null;
            }
        });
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

    /**
     * Shows what is playing over the top of the film: its size and frame rate, the size it is drawn at and the frames
     * dropped, the stream and the best offered, the volume, codecs, colours, how much has come ahead and the decoder.
     *
     * <pre>{@code
     * video.stats(true);
     * }</pre>
     */
    public UIVideo stats(boolean shown) {
        statsUp = shown;
        // Built when first asked for: a third of a player's elements, and a page of players is built as it scrolls
        if (shown && stats.children().isEmpty()) fillStats(STATS);
        stats.setState("shown", shown);
        CgMediaPlayer playing = player();
        if (shown && playing != null) tell(playing);
        return this;
    }

    public boolean showsStats() {
        return statsUp;
    }

    @Override
    boolean reads(UIElement pressed) {
        for (UIElement at = pressed; at != null && at != this; at = at.parentElement()) {
            if (at == stats) return true;
        }
        return false;
    }

    private void fillStats(String[] names) {
        for (int i = 0; i < names.length; i++) {
            UIElement row = new UIElement().addClass("media-stats-row");
            said[i] = new UIText("");
            row.append(new UIText(names[i]).addClass("media-stats-name"), said[i]);
            stats.append(row);
        }
        // A plain button: the command's own would be named "Stats for Nerds" by its tooltip
        Button close = new Button("");
        close.addClass("media-stats-close");
        close.setFocusPolicy(FocusPolicy.NONE);
        close.onPressed.connect(() -> stats(false));
        stats.append(close);
    }

    private void tell(CgMediaPlayer playing) {
        double rate = playing.hasVideo() ? playing.frameRate() : 0;
        String picture = playing.videoWidth() > 0 ? playing.videoWidth() + " × " + playing.videoHeight() : "";
        if (rate > 0) picture += " @ " + number(rate) + " fps";
        Box box = box();
        String viewport = box == null ? "" : Math.round(box.width()) + " × " + Math.round(box.height());
        List<CgMediaTrack> heard = playing.audioTracks();
        String codecs = playing.videoTracks().isEmpty() ? "" : codec(playing.videoTracks().get(0).codec());
        if (!heard.isEmpty()) {
            codecs += (codecs.isEmpty() ? "" : " / ") + codec(heard.get(Math.max(0, playing.audioTrack())).codec());
        }
        List<CgMediaQuality> offered = playing.qualities();
        int current = playing.playingQuality(), best = -1;
        for (int i = 0; i < offered.size(); i++) {
            if (best < 0 || MediaCommands.lines(offered.get(i)) > MediaCommands.lines(offered.get(best))) best = i;
        }
        String streams = best < 0 || current < 0 || current >= offered.size() ? ""
                : MediaCommands.lines(offered.get(current)) + "p / " + MediaCommands.lines(offered.get(best)) + "p";
        String frames = viewport + "   " + playing.droppedFrames() + " dropped";
        String sound = Math.round(volume() * 100) + "%" + (isMuted() ? " (muted)" : "");
        String decoder = playing.videoTracks().isEmpty() ? ""
                : decoder(playing.videoTracks().get(0).codec(), playing.hardwareDecoding());
        double ahead = playing.buffered() - playing.currentTime();
        long arriving = playing.connectionSpeed();
        String speed = arriving > 0 ? number(arriving / 1_000_000.0) + " Mbps" : "";
        String[] now = {picture, frames, streams, speed, sound, codecs, playing.colourSpace(),
                ahead > 0 ? number(ahead) + " s" : "", decoder};
        for (int i = 0; i < now.length; i++) {
            said[i].parentElement().setDisplayed(!now[i].isEmpty());
            // Held still while selected, so a value that moves does not move the selection
            UIDocument document = document();
            if (document != null && document.selection().isIn(said[i])) continue;
            if (!now[i].equals(said[i].getText())) said[i].setText(now[i]);
        }
    }

    private static String number(double value) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(value);
    }

    /* What decodes the picture. NVIDIA's decoder is named; another vendor's card is just the GPU. */
    private static String decoder(String codec, boolean hardware) {
        // libdav1d is the software AV1 decoder; FFmpeg's own decode the rest
        if (!hardware) return codec(codec) + (codec.equals("av1") ? " (dav1d)" : " (FFmpeg)");
        CgRHI.Globals gpu = CgRHI.get().globals();
        boolean nvidia = (gpu.vendor() + gpu.name()).toUpperCase(Locale.ROOT).contains("NVIDIA");
        String card = nvidia ? gpu.name().replaceFirst("^NVIDIA ", "") : gpu.name();
        return (nvidia ? "NVIDIA NVDEC " : "GPU ") + codec(codec) + " (" + card + ", driver " + gpu.driver() + ")";
    }

    /* A codec's name as people write it */
    private static String codec(String name) {
        return switch (name) {
            case "h264" -> "H.264";
            case "hevc" -> "H.265";
            default -> name.toUpperCase(Locale.ROOT);
        };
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
    @Override
    String artwork() {
        return posterAddress.isEmpty() ? super.artwork() : posterAddress;
    }

    public UIVideo poster(String address) {
        posterAddress = Objects.requireNonNull(address, "address");
        poster.src().set(address);
        poster.setDisplayed(!drawn && !address.isEmpty());
        return this;
    }

    /* How subtitles look and when they come is chosen once, for every player */
    private void followSubtitleLook(CgMediaPlayer playing) {
        int look = MediaChoice.subtitleLook();
        playing.subtitleDelay(MediaChoice.subtitleDelay());
        if (look == subtitleLook) return;
        subtitleLook = look;
        for (String each : looks) captions.removeClass(each);
        looks.clear();
        wear("size-", MediaChoice.subtitleSize());
        wear("colour-", MediaChoice.subtitleColour());
        wear("background-", MediaChoice.subtitleBackground());
    }

    private void wear(String kind, String choice) {
        if (choice.isEmpty()) return;
        String each = "media-captions-" + kind + choice;
        looks.add(each);
        captions.addClass(each);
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
        drawn = false;
        setState(STARTED_STATE, false);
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

    /**
     * Another view of what this one plays, to show somewhere else: the same player, so the same place, sound and
     * subtitles, and its controls do what this one's do.
     *
     * <pre>{@code
     * UIVideo there = here.mirror();
     * other.append(there);
     * there.keepUpWith(here);          // each frame, if {@code here} may move to another video
     * }</pre>
     */
    public UIVideo mirror() {
        UIVideo other = new UIVideo();
        other.titled(title(), author());
        other.keepUpWith(this);
        return other;
    }

    /** Shows what {@code source} shows now. Cheap where nothing changed. */
    public UIVideo keepUpWith(UIVideo source) {
        CgMediaPlayer playing = source.playerIfOpen();
        if (playing != null) follow(playing, source.remote());
        return this;
    }

    /**
     * Moves the picture into a small window of its own that stays over the others, or brings it back, as a browser's
     * picture-in-picture does: closing that window pauses the video, {@code false} does not. One video has it at a
     * time. Nothing happens where there is no desktop to hold a window.
     *
     * <pre>{@code
     * video.pictureInPicture(true);
     * }</pre>
     */
    public UIVideo pictureInPicture(boolean on) {
        if (on == isInPictureInPicture()) return this;
        if (!on) {
            bringBack();
            return this;
        }
        Desktop desktop = Desktop.ifPresent(document());
        if (desktop == null) return this;
        UIVideo other = inWindow.get();
        if (other != null) other.bringBack();
        CgMediaPlayer playing = player();
        int w = playing == null ? 0 : playing.videoWidth(), h = playing == null ? 0 : playing.videoHeight();
        float tall = w > 0 && h > 0 ? PIP_WIDTH * h / w : PIP_WIDTH * 9 / 16;

        WindowFrame window = new WindowFrame(title());
        window.addClass("media-pip-window");
        UIElement view = new UIElement().addClass("media-pip");
        Screen picture = new Screen(false);
        picture.addClass("media-screen");
        Button play = button("media-pip-play", "Play or pause", this::toggle);
        Button back = button("media-pip-back", "Back to the page", () -> pictureInPicture(false));
        view.append(picture, play, back);
        window.content().append(view);
        desktop.addWindow(window);
        window.resizeTo(PIP_WIDTH, tall).setPinned(true);
        window.onDestroyed.connect(() -> {
            if (popped != window) return;
            forgetWindow();
            pause();
        });
        popped = window;
        poppedScreen = picture;
        inWindow = new WeakReference<>(this);
        setState(POPPED_STATE, true);
        screen.repaint();
        return this;
    }

    public boolean isInPictureInPicture() {
        return popped != null;
    }

    private static Button button(String cssClass, String name, Runnable press) {
        Button button = new Button();
        button.addClass(cssClass);
        Tooltip.attach(button, name);
        button.onPressed.connect(press);
        return button;
    }

    private void bringBack() {
        WindowFrame window = popped;
        if (window == null) return;
        forgetWindow();
        window.requestClose();
        screen.repaint();
    }

    private void forgetWindow() {
        popped = null;
        poppedScreen = null;
        if (inWindow.get() == this) inWindow.clear();
        setState(POPPED_STATE, false);
    }

    @Override
    boolean shownElsewhere() {
        return popped != null;
    }

    @Override
    void opened(CgMediaPlayer player) {
        // Paused, there is one picture to draw: when it arrives, and after each seek
        player.on(CgMediaEvent.LOADEDDATA, here(this::repaintPicture));
        player.on(CgMediaEvent.CANPLAY, here(this::repaintPicture));
        player.on(CgMediaEvent.SEEKED, here(this::repaintPicture));
        player.on(CgMediaEvent.CUECHANGE, here(this::repaintPicture));
    }

    @Override
    void joined() {
        repaintPicture();
    }

    @Override
    void released() {
        setState(LOADING_STATE, false);
        cues(List.of());
        screen.repaint();
    }

    @Override
    void frame(CgMediaPlayer player, float seconds) {
        if (!started && (!player.paused() || player.currentTime() > 0)) {
            started = true;
            setState(STARTED_STATE, true);
        }
        if (started && drawn) poster.setDisplayed(false);
        speakFromPanel(player);
        if (theaterHost != null) theater.setState("on", theaterHost.isTheater());
        setState(LOADING_STATE, player.error() == null && !player.deferred() && player.readyState().compareTo(CgMediaPlayer.ReadyState.HAVE_CURRENT_DATA) < 0);
        if (statsUp) tell(player);
        followSubtitleLook(player);
        boolean up = !bar().isResting();
        // Paused too: the subtitles move out from under the bar, or back. And object-fit is this element's style
        ComputedStyle style = computedStyle();
        long picture = player.hasVideo() ? player.updatePicture() : 0;
        sinceDrawn += seconds;
        // Also a few times a second while playing: a view drawn again after being out of sight must not wait on a number
        if (player.hasVideo() && (picture != drawnPicture || up != barUp || style != fittedBy
                || !player.paused() && sinceDrawn >= 0.25f)) {
            drawnPicture = picture;
            sinceDrawn = 0;
            repaintPicture();
        }
        barUp = up;
        fittedBy = style;
    }

    /* On a panel in the world the film sounds from the panel, as the widgets' own sounds do */
    private void speakFromPanel(CgMediaPlayer player) {
        UIDocument document = document();
        CgPlacement at = document == null ? null : document.soundsAt();
        if (at == null || voiced != player) hushPanel();
        if (at == null) return;
        if (voice == null) voice = CgMediaScreen.of(voiced = player).soundOnly();
        voice.speakerAt(at.x(), at.y(), at.z());
    }

    private void hushPanel() {
        if (voice != null) voice.close();
        voice = null;
        voiced = null;
    }

    /** Where the film is drawn. */
    private void repaintPicture() {
        if (poppedScreen != null) poppedScreen.repaint();
        else screen.repaint();
    }

    private final class Screen extends UIElement {

        /* The one in the element itself, which draws nothing while the picture is out in a window */
        private final boolean own;

        private Screen(boolean own) {
            this.own = own;
        }


        @Nullable
        private CgMediaPlayer playing;
        @Nullable
        private CgTexture picture;
        /** The picture's size in device pixels this paint. */
        private int shownWidth, shownHeight;
        /** Told of each new picture: by the player's events, and every frame it plays. */
        @Override
        public boolean paintsDynamically() {
            return false;
        }

        /** Kept, so a paint makes no lambda. A paint only records, so the picture is converted in its recording. */
        private final Consumer<CgRecording> convert =
                recording -> picture = playing.frame(recording, shownWidth, shownHeight);

        @Override
        public void paintContent(CgUiPaintContext ctx, Box box) {
            playing = playerIfOpen();
            if (playing == null || own && popped != null) return;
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
            // ASS is drawn into the player's own picture, which the other views of it share
            if (!isViewOnly()) playing.subtitleLift(own ? covered(top, height) : 0);
            picture = null;
            ctx.passes(convert);
            if (picture == null) return;
            drawn = true;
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
