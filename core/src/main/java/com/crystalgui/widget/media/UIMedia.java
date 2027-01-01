package com.crystalgui.widget.media;

import com.crystalgraphics.media.CgMedia;
import com.crystalgraphics.storage.web.CgWeb;
import com.crystalgui.core.signal.Connection;
import com.crystalgraphics.media.CgMediaEvent;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.CgMediaQueue;
import com.crystalgraphics.platform.CgMediaControls;
import com.crystalgraphics.media.CgMediaTrack;
import com.crystalgraphics.media.subtitle.CgTextCue;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.widget.text.UIText;

import java.io.File;
import java.lang.ref.WeakReference;
import java.nio.file.Path;
import java.util.Collections;
import java.util.concurrent.Callable;
import java.util.List;
import java.util.ArrayList;
import java.util.Objects;
import java.util.function.Supplier;

import javax.annotation.Nullable;

/**
 * What {@link UIAudio} and {@code UIVideo} share: a source, the player it plays through, its controls and its keys.
 *
 * <p>A player is opened the first time the element is shown, and given back when the element leaves the tree. Out of
 * sight it pauses, and carries on where it was when shown again.</p>
 *
 * <ul>
 *   <li>Keys, while focused: Space or K plays, arrows go 5 seconds and change the volume, J and L go 10, M mutes,
 *       Home starts again.</li>
 *   <li>The volume and mute somebody last chose are every player's, and are kept for next time.</li>
 *   <li>The system's media controls, such as the keyboard's play key, act on the player last started with sound.</li>
 * </ul>
 */
public abstract class UIMedia extends UIElement implements DataProvider {

    public static final DataKey<UIMedia> MEDIA = DataKey.create("widget.media", UIMedia.class);
    static final String CLASS = "media";
    public static final String PLAYING_STATE = "playing";
    /** Not playing, ended and unopened included, as the web's {@code :paused}. */
    public static final String PAUSED_STATE = "paused";
    public static final String MUTED_STATE = "muted";

    /** Paused this long, a player gives its decoders back. */
    private static final float IDLE_SECONDS = 15f;
    /** A saved place this near the end starts over: this many seconds, or this share of a short file. */
    private static final double END_SECONDS = 5, END_SHARE = 0.05;

    /**
     * Who a followed player's controls ask instead of moving it: a watch party's server, say.
     *
     * <pre>{@code
     * video.follow(view.media(), new UIMedia.Remote() {
     *     public void play()              { view.play(); }
     *     public void pause()             { view.pause(); }
     *     public void seek(double at)     { view.seek(at); }
     *     public void speed(float times)  { view.speed(times); }
     * });
     * }</pre>
     */
    public interface Remote {
        void play();

        void pause();

        void seek(double seconds);

        void speed(float times);
    }

    private final PlayerBar bar;
    /* Somebody else's player, and who its controls ask: never released, paused or suspended here */
    @Nullable
    private CgMediaPlayer borrowed;
    @Nullable
    private Remote remote;
    /* The last borrowed player listened to: a player has no way to take a listener back */
    private WeakReference<CgMediaPlayer> heardFrom = new WeakReference<>(null);
    private final UIText error = new UIText("");
    @Nullable
    private Supplier<CgMediaPlayer> source;
    /* A file at an address, or, with no address, one read when first shown */
    private record Added(String address, String language, String label, @Nullable Callable<byte[]> read) {
        void giveTo(CgMediaPlayer player) {
            if (read == null) player.addTextTrack(address, language, label);
            else player.addTextTrackOnDemand(read, language, label);
        }
    }

    private final List<Added> added = new ArrayList<>();
    /** The subtitles wanted, as {@link #key}; null for none. */
    @Nullable
    private String subtitle, lastSubtitle;
    /** The audio track chosen, as {@link #key} and its place among them; null for the file's own. */
    @Nullable
    private String audio;
    private int audioAt;
    /** The height to start a stream at, until it has been picked; 0 for Auto. */
    private int wantedQuality;
    @Nullable
    private volatile CgMediaPlayer player;   // read by silence() from whichever thread ends the document
    private String src = "", title = "";
    /** What it was told it is called, and by whom; empty where the file is left to say. */
    private String named = "", by = "";
    /** The source's file on this computer; null for any other kind. */
    @Nullable
    private Path file;
    private boolean autoplay, loop, silenced;
    /* Shows the player and never writes to it: see viewOnly() */
    private boolean viewOnly;
    /* What is played one after another, where a queue was given */
    @Nullable
    private CgMediaQueue queue;
    /* What this source's place is remembered under; empty for none */
    private String key = "";
    private boolean remembers;
    private float remembered;
    private double speed = 1;
    /** Where one given back was, and whether it should be playing when it returns. */
    private double resumeAt;
    /** How long it was when given back; 0 for not known. */
    private double length;
    private boolean resume;
    /** How long it has stood paused: one long enough gives its decoders back. */
    private float idle;
    /** Silenced from outside, as a tab's speaker does: it plays on, and its own controls say what they did. */
    private boolean hushed;
    /** Heard as of the last frame. */
    private boolean heard;

    protected UIMedia(Name name) {
        super(name);
        addClass(CLASS);
        setFocusPolicy(FocusPolicy.CLICK);
        setState(PAUSED_STATE, true);
        setState(MUTED_STATE, isMuted());
        error.addClass("media-error");
        error.setDisplayed(false);
        bar = new PlayerBar(this);
        MediaCommands.register();
        // The stats have the selection's menu: none here lets the press reach it
        ContextMenu.attach(this, Commands.process(),
                on -> reads(on) ? null : ContextMenu.of(MediaCommands.MENU).styled("media-bar-menu"));
        onMouseMove.attachListener((element, event) -> bar.pointerAt(event.getPosition().x(), event.getPosition().y()), true, false);
        onMouseLeave.connect(event -> bar.rest());
        onConnected(() -> {
            UIDocument document = document();
            if (document != null) document.scheduler().every(this, this::tick);
        });
        whileConnected(() -> {
            UIDocument document = document();
            Connection ending = document == null ? Connection.DISCONNECTED : document.onEnd(this::silence);
            return () -> {
                ending.disconnect();
                letGo();
            };
        });
    }

    /**
     * A subtitle file (WebVTT, SubRip or ASS) offered beside the file's own tracks; {@code shown} turns it on once read.
     * Asked twice for one address, the first stands.
     *
     * <pre>{@code
     * video.addTrack("mymod:subtitles/intro.en.vtt", "en", "English", true);
     * }</pre>
     */
    public UIMedia addTrack(String address, String language, String label, boolean shown) {
        Objects.requireNonNull(address, "address");
        for (Added each : added) {
            if (each.address.equals(address)) return this;
        }
        Added track = new Added(address, language == null ? "" : language, label == null ? "" : label, null);
        added.add(track);
        if (shown) subtitle = track.language + "\n" + track.label;
        if (player != null) track.giveTo(player);
        return this;
    }

    /**
     * A WebVTT or SubRip track listed at once and read only if shown, for many to choose from, such as a site's
     * captions in every language. Not kept by {@link #writeViewState}. Asked twice for one language and label, the
     * first stands.
     *
     * <pre>{@code
     * video.addTrack(() -> download(address), "en", "English (auto-generated)");
     * }</pre>
     */
    public UIMedia addTrack(Callable<byte[]> file, String language, String label) {
        Objects.requireNonNull(file, "file");
        for (Added each : added) {
            if (each.read != null && each.language.equals(language) && each.label.equals(label)) return this;
        }
        Added track = new Added("", language, label, file);
        added.add(track);
        if (player != null) track.giveTo(player);
        return this;
    }

    /** Shows the {@code index}th of the player's {@code textTracks()}, or none for -1. */
    public void showSubtitles(int index) {
        CgMediaPlayer now = player();
        if (now == null) return;
        List<CgMediaTrack> tracks = now.textTracks();
        subtitle = index < 0 || index >= tracks.size() ? null : key(tracks.get(index));
        if (subtitle != null) lastSubtitle = subtitle;
        now.textTrack(subtitle == null ? -1 : index);
        cuesChanged();   // the button and the lines: switching off may bring no cue change to hear of
        bar.stir();
    }

    /** Shows the track of this name, now or once it has been read. */
    void showSubtitles(String language, String label) {
        subtitle = lastSubtitle = language + "\n" + label;
        if (player == null) return;
        player.textTrack(-1);
        cuesChanged();
        bar.stir();
    }

    /** Off where subtitles show, else the ones last shown, else the first. */
    public void toggleSubtitles() {
        CgMediaPlayer now = player();
        if (now == null || now.textTracks().isEmpty()) return;
        if (now.textTrack() >= 0) {
            showSubtitles(-1);
            return;
        }
        int at = 0;
        for (int i = 0; i < now.textTracks().size(); i++) {
            if (key(now.textTracks().get(i)).equals(lastSubtitle)) at = i;
        }
        showSubtitles(at);
    }

    /** Plays the {@code index}th of the player's {@code audioTracks()}. */
    public void audioTrack(int index) {
        CgMediaPlayer now = player();
        if (now == null) return;
        if (index < 0 || index >= now.audioTracks().size()) return;
        audio = key(now.audioTracks().get(index));
        audioAt = index;
        now.audioTrack(index);
        bar.stir();
    }

    /* The tallest stream no taller than the height last chosen, else the shortest. Once, so a choice made
     * elsewhere later leaves this player as it is. */
    private void pickQuality() {
        if (wantedQuality == 0 || player.qualities().isEmpty()) return;
        int best = -1;
        for (int index : MediaCommands.offered(this)) {
            best = index;
            if (MediaCommands.lines(player.qualities().get(index)) <= wantedQuality) break;
        }
        wantedQuality = 0;
        if (best >= 0) player.quality(best);
    }

    /** The tracks are known: the ones wanted are picked. */
    private void tracksRead() {
        if (player == null) return;
        if (viewOnly) {
            cuesChanged();
            return;
        }
        pickQuality();
        List<CgMediaTrack> heardTracks = player.audioTracks();
        if (audio != null) {
            // Two tracks can share a language and label: its old place decides between them
            int at = audioAt < heardTracks.size() && key(heardTracks.get(audioAt)).equals(audio) ? audioAt : -1;
            for (int i = 0; at < 0 && i < heardTracks.size(); i++) {
                if (key(heardTracks.get(i)).equals(audio)) at = i;
            }
            if (at >= 0) player.audioTrack(at);
        }
        bar.chapters(player.chapters(), player.duration());
        cuesChanged();
    }

    /**
     * Saves where somebody is in this file: the place, speed, loop, subtitles and audio track. The volume is every
     * player's and is kept apart; playing is never saved.
     *
     * <pre>{@code
     * video.writeViewState(state);          // on the way out
     * video.source(file);                   // later: the same file first,
     * video.readViewState(state);           // then its state, and it waits paused
     * }</pre>
     */
    public <T> void writeViewState(CgStateMap<T> out) {
        double at = player == null ? resumeAt : player.ended() ? 0 : player.currentTime();
        double whole = player == null ? length : player.duration();
        if (whole > 0 && at > whole - Math.min(END_SECONDS, whole * END_SHARE)) at = 0;
        if (at > 0) out.putDouble("media.time", at);
        if (speed != 1) out.putDouble("media.speed", speed);
        if (loop) out.putBool("media.loop", true);
        if (subtitle != null) out.putString("media.subtitle", subtitle);
        if (lastSubtitle != null) out.putString("media.lastSubtitle", lastSubtitle);
        if (audio != null) out.putString("media.audio", audio).putInt("media.audioAt", audioAt);
        List<Added> files = added.stream().filter(track -> track.read == null).toList();
        if (!files.isEmpty()) out.putList("media.tracks", files, (each, track) -> each
                .putString("address", track.address).putString("language", track.language).putString("label", track.label));
    }

    /** Puts back what {@link #writeViewState} saved, after the source is set. */
    public <T> void readViewState(CgStateMap<T> in) {
        resumeAt = Math.max(0, in.getDouble("media.time", 0));
        speed(in.getDouble("media.speed", 1));
        loop(in.getBool("media.loop", loop));
        subtitle = in.getString("media.subtitle", null);
        lastSubtitle = in.getString("media.lastSubtitle", subtitle);
        audio = in.getString("media.audio", null);
        audioAt = Math.max(0, in.getInt("media.audioAt", 0));
        for (Added track : in.getList("media.tracks", each -> new Added(each.getString("address", ""),
                each.getString("language", ""), each.getString("label", ""), null))) {
            // A subtitle file since moved or deleted is forgotten
            File local = new File(track.address);
            if (!track.address.isEmpty() && (!local.isAbsolute() || local.exists())) {
                addTrack(track.address, track.language, track.label, false);
            }
        }
        if (player != null) {
            if (resumeAt > 0) player.seek(resumeAt);
            tracksRead();
        }
    }

    private static String key(CgMediaTrack track) {
        return track.language() + "\n" + track.label();
    }

    private void cuesChanged() {
        if (viewOnly) {
            if (player != null) cues(player.activeCues());
            return;
        }
        if (player != null) bar.subtitles(player);
        if (player == null) return;
        if (subtitle != null && player.textTrack() < 0) {
            List<CgMediaTrack> tracks = player.textTracks();
            for (int i = 0; i < tracks.size(); i++) {
                if (!key(tracks.get(i)).equals(subtitle)) continue;
                lastSubtitle = subtitle;
                player.textTrack(i);
                return;
            }
        }
        cues(player.activeCues());
    }

    /**
     * Shows a player without ever writing to it: no volume, mute, tracks, quality, system media controls or saved
     * place. For a second view of a player something else looks after, as a screen in the world. Call before
     * {@link #follow}.
     *
     * <pre>{@code
     * video.viewOnly().follow(player, null);
     * }</pre>
     */
    public UIMedia viewOnly() {
        viewOnly = true;
        return this;
    }

    boolean isViewOnly() {
        return viewOnly;
    }

    /**
     * Shows a player somebody else owns and releases: its picture, bar, subtitles and menus. With a {@code remote},
     * play, pause, seek and speed ask it and the player is left to follow; with none they move the player. Null shows
     * nothing. Asked again for the same two, it does nothing, so it may be called every frame.
     *
     * <pre>{@code
     * video.follow(player, null);     // yours to release, when the video is done with it
     * video.follow(null, null);
     * }</pre>
     */
    public UIMedia follow(@Nullable CgMediaPlayer shared, @Nullable Remote remote) {
        if (shared == borrowed && remote == this.remote) return this;
        letGo();
        borrowed = shared;
        this.remote = remote;
        src = "";
        source("", shared == null ? null : () -> shared);
        return this;
    }

    @Nullable
    Remote remote() {
        return remote;
    }

    /** A file, a resource id, a {@code data:} URL or a web address. */
    public UIMedia src(String address) {
        Objects.requireNonNull(address, "address");
        if (address.equals(src) && borrowed == null) return this;
        unfollow();
        src = address;
        String name = address.startsWith("data:") ? "" : address.substring(Math.max(address.lastIndexOf('/'), address.lastIndexOf(':')) + 1);
        // Over a network nothing is fetched until it is played: autoplay plays it, and so does a press
        source(name, address.isEmpty() ? null : overNetwork(address) ? () -> CgMedia.openOnPlay(address)
                : () -> CgMedia.open(address));
        return this;
    }

    private void unfollow() {
        letGo();
        borrowed = null;
        remote = null;
    }

    private static boolean overNetwork(String address) {
        String at = address.trim();
        return CgWeb.isOfServer(at) || at.regionMatches(true, 0, "http://", 0, 7) || at.regionMatches(true, 0, "https://", 0, 8);
    }

    public String src() {
        return src;
    }

    /** What the file is called, without its extension; empty for a {@code data:} URL. */
    String baseName() {
        int dot = title.lastIndexOf('.');
        return dot > 0 ? title.substring(0, dot) : title;
    }

    /** A file already in memory, such as a project's: {@code name} is what it is called. */
    public UIMedia source(String name, byte[] bytes) {
        Objects.requireNonNull(bytes, "bytes");
        unfollow();
        src = "";
        source(name, () -> CgMedia.open(name, bytes));
        return this;
    }

    /** A file on this computer, streamed from where it is: called again, it starts over. */
    public UIMedia source(Path file) {
        unfollow();
        src = "";
        source(String.valueOf(file.getFileName()), () -> CgMedia.open(file.toString()));
        this.file = file;
        return this;
    }

    @Nullable
    Path file() {
        return file;
    }

    /**
     * Plays a queue: the next starts as the last ends, with next and previous in the menu and on Shift+N and Shift+P.
     * The queue is this element's to release.
     *
     * <pre>{@code
     * audio.queue(new CgMediaQueue(CgMedia::open).add("mymod:music/one.ogg").add("mymod:music/two.ogg"));
     * audio.play();
     * }</pre>
     */
    public UIMedia queue(CgMediaQueue next) {
        unfollow();
        source("", next::player);
        queue = next;
        next.onChange(this::changedTo);
        return this;
    }

    @Nullable
    public CgMediaQueue queue() {
        return queue;
    }

    /**
     * Picks up where somebody left this file the last time, on this computer. Nothing is kept for one watched to its
     * end, or barely started.
     */
    public UIMedia rememberPosition(boolean on) {
        remembers = on;
        return this;
    }

    /* The queue has moved on, and let the last player go */
    private void changedTo(CgMediaPlayer next) {
        if (player == null || player == next) return;
        resumeAt = 0;
        added.clear();
        length = 0;
        error.setDisplayed(false);
        bar.chapters(Collections.emptyList(), 0);
        key = queued();
        player = next;
        sourceChanged();
        setUp(next);
    }

    private String queued() {
        int at = queue == null ? -1 : queue.index();
        return at < 0 ? "" : queue.items().get(at);
    }

    /* Keeps the place, every so often and as the player goes */
    private void keepPlace() {
        if (!remembers || player == null || key.isEmpty()) return;
        double at = player.currentTime(), of = player.duration();
        MediaChoice.position(key, player.ended() || !(of > 0) || at < 10 || at > of - 10 ? 0 : at);
    }

    private void source(String name, @Nullable Supplier<CgMediaPlayer> open) {
        keepPlace();
        letGo();
        if (queue != null) queue.release();
        queue = null;
        key = name;
        file = null;
        title = name;
        source = open;
        resumeAt = 0;
        length = 0;
        resume = false;
        error.setDisplayed(false);
        bar.chapters(Collections.emptyList(), 0);
        sourceChanged();
    }

    /** Plays as soon as it can. */
    public UIMedia autoplay(boolean on) {
        autoplay = on;
        return this;
    }

    public UIMedia loop(boolean on) {
        loop = on;
        // A queue repeats the one it is on
        if (queue != null) queue.repeat(on ? CgMediaQueue.Repeat.ONE : CgMediaQueue.Repeat.NONE);
        else if (player != null && remote == null) player.loop(on);
        return this;
    }

    public boolean loops() {
        return loop;
    }

    /** How fast it plays, from 0.25 to 4, at the same pitch. */
    public UIMedia speed(double rate) {
        speed = Math.max(0.25, Math.min(4, rate));
        if (remote != null) remote.speed((float) speed);
        else if (player != null) player.playbackRate(speed);
        if (bar != null) bar.stir();
        return this;
    }

    public double speed() {
        return speed;
    }

    void toggleSettings() {
        bar.toggleSettings();
    }

    /** Plays without sound whatever the volume is, as a backdrop does, until somebody unmutes it. */
    public UIMedia silenced(boolean on) {
        silenced = on;
        setState(MUTED_STATE, isMuted());
        if (player != null) player.muted(isMuted());
        return this;
    }

    /** Shown unless turned off. */
    public UIMedia controls(boolean on) {
        bar.setDisplayed(on);
        return this;
    }

    /**
     * Says what this is called and who made it, over what the file says: for a page that knows better than a stream's
     * {@code index.m3u8}. The system's media controls show both. Either may be empty, and both outlast a new source.
     *
     * <pre>{@code
     * video.titled("Big Buck Bunny", "Blender Foundation").src(stream);
     * }</pre>
     */
    public UIMedia titled(String title, String author) {
        named = Objects.requireNonNull(title, "title");
        by = Objects.requireNonNull(author, "author");
        return this;
    }

    /** Who made it, as {@link #titled} said; empty if nobody did. */
    public String author() {
        return by;
    }

    /** The address of a picture standing for it, for the system's media controls; empty for one of its own frames. */
    String artwork() {
        CgMediaPlayer open = playerIfOpen();
        // A site's own thumbnail, where its resolver gave the player one
        return open == null ? "" : open.poster();
    }

    public String title() {
        if (!named.isEmpty()) return named;
        String own = player == null ? "" : player.title();
        return own == null || own.isEmpty() ? title : own;
    }

    /** The player, opened if it is not; null with no source. Release is this element's. */
    @Nullable
    public CgMediaPlayer player() {
        if (player == null && source != null) {
            player = source.get();
            if (player == null) return null;
            if (queue != null) key = queued();
            setUp(player);
        }
        return player;
    }

    private void setUp(CgMediaPlayer player) {
        if (player == borrowed) {
            join(player);
            return;
        }
        wantedQuality = MediaChoice.quality();
        player.startingQuality(wantedQuality);   // or it opens at another and reopens at this
        player.volume(volume()).muted(isMuted());
        if (queue == null) player.loop(loop);
        player.playbackRate(speed);
        double from = resumeAt > 0 || !remembers ? resumeAt : MediaChoice.position(key);
        if (from > 0) player.seek(from);
        UIDocument document = document();
        // Unasked, only what makes no noise plays before somebody has acted on the page
        boolean unasked = autoplay && resumeAt == 0 && (silent() || document != null && document.userActivated());
        if (resume || unasked) player.play();
        resume = false;
        player.on(CgMediaEvent.CUECHANGE, this::cuesChanged);
        player.on(CgMediaEvent.LOADEDMETADATA, this::tracksRead);
        for (Added each : added) each.giveTo(player);
        opened(player);
    }

    /* A borrowed player keeps its place, speed and loop: only this listener's volume is put on it */
    private void join(CgMediaPlayer player) {
        if (!viewOnly) player.volume(volume()).muted(isMuted());
        if (heardFrom.get() != player) {
            heardFrom = new WeakReference<>(player);
            player.on(CgMediaEvent.CUECHANGE, here(this::cuesChanged));
            player.on(CgMediaEvent.LOADEDMETADATA, here(this::tracksRead));
            opened(player);
            wantedQuality = viewOnly ? 0 : MediaChoice.quality();   // the viewer's own, picked once the qualities are read
        }
        tracksRead();
        joined();
    }

    /* A player's events come on the thread that opened it, which for a borrowed one is not this element's */
    Runnable here(Runnable work) {
        return () -> {
            UIDocument document = document();
            if (document == null || document.isCurrent()) work.run();
            else document.execute(work);
        };
    }

    /** A borrowed player is on show, whatever it had already done. */
    void joined() {
    }

    public UIMedia play() {
        if (remote != null) {
            remote.play();
            bar.stir();
            return this;
        }
        CgMediaPlayer now = player();
        if (now != null) now.play();
        bar.stir();
        return this;
    }

    public UIMedia pause() {
        if (remote != null) remote.pause();
        else if (player != null) player.pause();
        resume = false;
        bar.stir();
        return this;
    }

    public boolean playing() {
        return player != null && !player.paused() && !player.ended();
    }

    public void toggle() {
        if (playing()) pause();
        else play();
    }

    /** To {@code seconds}, kept within the file. */
    public void seek(double seconds) {
        CgMediaPlayer now = player();
        if (now == null) return;
        double length = now.duration();
        // A live stream's length is -1, and an unread one's NaN: neither bounds a seek
        double to = Math.max(0, length > 0 ? Math.min(length, seconds) : seconds);
        if (remote != null) remote.seek(to);
        else now.seek(to);
        bar.stir();
    }

    public void skip(double seconds) {
        if (player == null) return;
        seek(player.currentTime() + seconds);
        bar.skipped(seconds);
    }

    public float volume() {
        return MediaChoice.volume();
    }

    public boolean isMuted() {
        return MediaChoice.muted() || silenced;
    }

    public void volume(float level) {
        MediaChoice.choose(Math.max(0f, Math.min(1f, level)), false);
        silenced = false;
        setState(MUTED_STATE, isMuted());
        if (player != null) player.volume(volume()).muted(false);
        bar.stir();
    }

    public void mute(boolean on) {
        // Unmuting at no volume would change nothing anybody hears
        float level = on || volume() > 0f ? volume() : MediaChoice.before();
        MediaChoice.choose(level, on);
        silenced &= on;
        setState(MUTED_STATE, isMuted());
        if (player != null) player.volume(level).muted(on);
        bar.stir();
    }

    /** Muted, or turned all the way down: what the speaker button shows as muted. */
    boolean silent() {
        return isMuted() || volume() <= 0f;
    }

    /** Playing with a sound somebody could want to stop: not a muted backdrop, nor a picture with none. */
    boolean audible() {
        return !silenced && playing() && player.hasAudio();
    }

    /* Audible to somebody: not muted or turned all the way down */
    private boolean heardAloud() {
        return audible() && !silent();
    }

    /**
     * Whether a video or sound under {@code root}, its shadow trees included, is playing aloud: what keeps a panel
     * alive behind another tab, and marks it. A host's mute does not change the answer.
     *
     * <pre>{@code
     * if (UIMedia.audibleIn(pane.view())) keep(pane);
     * }</pre>
     */
    public static boolean audibleIn(UIElement root) {
        if (root instanceof UIMedia media && media.heardAloud()) return true;
        // Indexed: asked of every window every frame
        List<UIElement> children = root.composedChildren();
        for (int i = 0, count = children.size(); i < count; i++) {
            if (audibleIn(children.get(i))) return true;
        }
        return false;
    }

    /**
     * Mutes every video and sound under {@code root} without touching their own mute buttons, or lets them be heard
     * again: a tab's speaker. One still playing counts as {@link #audibleIn} while hushed.
     *
     * <pre>{@code
     * UIMedia.hush(tab.content(), true);
     * }</pre>
     */
    public static void hush(UIElement root, boolean on) {
        if (root instanceof UIMedia media) media.hushed = on;
        for (UIElement child : root.composedChildren()) hush(child, on);
    }

    /**
     * Answers the system's media keys and keeps its card true for whatever was last heard, even where that element is
     * not being framed, as in a minimised window. For a host, once a frame.
     *
     * <pre>{@code
     * desktop.everyFrame(delta -> UIMedia.answerSystemControls());
     * }</pre>
     */
    public static void answerSystemControls() {
        SystemControls.frame();
    }

    private void controlled() {
        if (player == null) return;
        boolean now = audible();
        SystemControls.tick(this, player, now && !heard);
        heard = now;
        boolean seen = player.hasVideo() && (box() != null || shownElsewhere());
        SystemControls.needs(this, !playing() ? CgMediaControls.Wake.NOT
                : seen ? CgMediaControls.Wake.DISPLAY
                : audible() ? CgMediaControls.Wake.SYSTEM : CgMediaControls.Wake.NOT);
    }

    /** Whether a press on {@code pressed} is on words of its own to select, which the video's menu stands aside for. */
    boolean reads(UIElement pressed) {
        return false;
    }

    private void tick(float seconds) {
        if (viewOnly) {
            CgMediaPlayer shown = player();
            if (shown != null) frame(shown, seconds);
            return;
        }
        // Out of sight too: the play key still reaches it
        controlled();
        idle = player == null || playing() || player.seeking() ? 0f : idle + seconds;
        // Chromium's: a player paused for a while, seen or not, gives back what it can make again
        if (idle > IDLE_SECONDS && player != borrowed) player.suspend();
        if (player != null && player.muted() != (isMuted() || hushed)) player.muted(isMuted() || hushed);
        if (box() == null && !shownElsewhere()) {
            // Out of sight, as a background tab: what can be heard plays on, the rest waits to be seen
            if (playing() && !heardAloud() && player != borrowed) {
                player.pause();
                resume = true;
            }
            return;
        }
        // Another player's button mutes every one
        setState(MUTED_STATE, isMuted());
        CgMediaPlayer now = player();
        if (now == null) return;
        if (resume) {
            now.play();
            resume = false;
        }
        // Another player's controls may have moved them
        float level = volume();
        if (now.volume() != level) now.volume(level);
        remembered += seconds;
        if (remembered >= 5) {
            remembered = 0;
            keepPlace();
        }
        MediaChoice.settle(false);
        if (now.muted() != (isMuted() || hushed)) now.muted(isMuted() || hushed);
        setState(PLAYING_STATE, playing());
        setState(PAUSED_STATE, !playing());
        String wrong = now.error() == null ? null : "This can't be played: " + now.error().message();
        error.setDisplayed(wrong != null);
        if (wrong != null && !wrong.equals(error.getText())) error.setText(wrong);
        bar.tick(now, seconds);
        frame(now, seconds);
    }

    /*
     * The document has ended with this still in it, and no tick will come: its player goes on a thread of its own until
     * it is told. Released, not let go, so that nothing opens another.
     */
    private void silence() {
        SystemControls.release(this);
        CgMediaPlayer playing = player;
        if (playing == null || playing == borrowed) return;
        keepPlace();
        MediaChoice.settle(true);
        playing.pause();
        if (queue != null) queue.unload();
        else playing.release();
    }

    private void letGo() {
        SystemControls.release(this);
        heard = false;
        if (player == null) {
            MediaChoice.settle(true);
            return;
        }
        if (player == borrowed) {
            MediaChoice.settle(true);
            player = null;
            released();
            return;
        }
        resume |= playing();
        resumeAt = player.ended() ? 0 : player.currentTime();
        length = player.duration();
        keepPlace();
        MediaChoice.settle(true);
        if (queue != null) queue.unload();
        else player.release();
        player = null;
        released();
    }

    @Nullable
    CgMediaPlayer playerIfOpen() {
        return player;
    }

    PlayerBar bar() {
        return bar;
    }

    UIText errorLine() {
        return error;
    }

    /** The subtitles to show changed. */
    void cues(List<CgTextCue> cues) {
    }

    /** Whether its picture is on screen somewhere other than in this element's own box. */
    boolean shownElsewhere() {
        return false;
    }

    /** The source was replaced. */
    void sourceChanged() {
    }

    void opened(CgMediaPlayer player) {
    }

    void released() {
    }

    /** Each frame it is shown. */
    void frame(CgMediaPlayer player, float seconds) {
    }

    @Override
    public Object getData(DataKey<?> key) {
        return key == MEDIA ? this : null;
    }

    @Override
    protected void bindKeys() {
        super.bindKeys();
        MediaCommands.bindKeys(keymap());
    }
}
