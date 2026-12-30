package com.crystalgui.widget.media;

import com.crystalgraphics.media.CgMedia;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.widget.text.UIText;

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
 * </ul>
 */
public abstract class UIMedia extends UIElement implements DataProvider {

    public static final DataKey<UIMedia> MEDIA = DataKey.create("widget.media", UIMedia.class);
    static final String CLASS = "media";
    public static final String PLAYING_STATE = "playing";

    /** Out of sight this long, the decoders are given back. */
    private static final float AWAY_SECONDS = 20f;


    private final PlayerBar bar;
    private final UIText error = new UIText("");
    @Nullable
    private Supplier<CgMediaPlayer> source;
    @Nullable
    private CgMediaPlayer player;
    private String src = "", title = "";
    private boolean autoplay, loop, silenced;
    private double speed = 1;
    /** Where one given back was, and whether it should be playing when it returns. */
    private double resumeAt;
    private boolean resume;
    private float away;

    protected UIMedia(Name name) {
        super(name);
        addClass(CLASS);
        setFocusPolicy(FocusPolicy.CLICK);
        error.addClass("media-error");
        error.setDisplayed(false);
        bar = new PlayerBar(this);
        MediaCommands.register();
        ContextMenu.attach(this, Commands.process(), on -> ContextMenu.of(MediaCommands.MENU));
        onMouseMove.attachListener((element, event) -> bar.pointerAt(event.getPosition().x(), event.getPosition().y()), true, false);
        onMouseLeave.connect(event -> bar.rest());
        onConnected(() -> {
            UIDocument document = document();
            if (document != null) document.scheduler().every(this, this::tick);
        });
        whileConnected(() -> this::letGo);
    }

    /** A file, a resource id, a {@code data:} URL or a web address. */
    public UIMedia src(String address) {
        Objects.requireNonNull(address, "address");
        if (address.equals(src)) return this;
        src = address;
        String name = address.startsWith("data:") ? "" : address.substring(Math.max(address.lastIndexOf('/'), address.lastIndexOf(':')) + 1);
        source(name, address.isEmpty() ? null : () -> CgMedia.open(address));
        return this;
    }

    public String src() {
        return src;
    }

    /** A file already in memory, such as a project's: {@code name} is what it is called. */
    public UIMedia source(String name, byte[] bytes) {
        Objects.requireNonNull(bytes, "bytes");
        src = "";
        source(name, () -> CgMedia.open(name, bytes));
        return this;
    }

    private void source(String name, @Nullable Supplier<CgMediaPlayer> open) {
        letGo();
        title = name;
        source = open;
        resumeAt = 0;
        resume = false;
        error.setDisplayed(false);
        sourceChanged();
    }

    /** Plays as soon as it can. */
    public UIMedia autoplay(boolean on) {
        autoplay = on;
        return this;
    }

    public UIMedia loop(boolean on) {
        loop = on;
        if (player != null) player.loop(on);
        return this;
    }

    public boolean loops() {
        return loop;
    }

    /** How fast it plays, from 0.25 to 4, at the same pitch. */
    public UIMedia speed(double rate) {
        speed = Math.max(0.25, Math.min(4, rate));
        if (player != null) player.playbackRate(speed);
        if (bar != null) bar.stir();
        return this;
    }

    public double speed() {
        return speed;
    }

    /** Plays without sound whatever the volume is, as a backdrop does, until somebody unmutes it. */
    public UIMedia silenced(boolean on) {
        silenced = on;
        if (player != null) player.muted(isMuted());
        return this;
    }

    /** Shown unless turned off. */
    public UIMedia controls(boolean on) {
        bar.setDisplayed(on);
        return this;
    }

    public String title() {
        String own = player == null ? "" : player.title();
        return own == null || own.isEmpty() ? title : own;
    }

    /** The player, opened if it is not; null with no source. Release is this element's. */
    @Nullable
    public CgMediaPlayer player() {
        if (player == null && source != null) {
            player = source.get();
            player.loop(loop).volume(volume()).muted(isMuted());
            player.playbackRate(speed);
            if (resumeAt > 0) player.seek(resumeAt);
            if (resume || autoplay && resumeAt == 0) player.play();
            resume = false;
            opened(player);
        }
        return player;
    }

    public UIMedia play() {
        CgMediaPlayer now = player();
        if (now != null) now.play();
        bar.stir();
        return this;
    }

    public UIMedia pause() {
        if (player != null) player.pause();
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
        now.seek(Math.max(0, Double.isNaN(length) ? seconds : Math.min(length, seconds)));
        bar.stir();
    }

    public void skip(double seconds) {
        if (player != null) seek(player.currentTime() + seconds);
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
        if (player != null) player.volume(volume()).muted(false);
        bar.stir();
    }

    public void mute(boolean on) {
        MediaChoice.choose(volume(), on);
        silenced &= on;
        if (player != null) player.muted(on);
        bar.stir();
    }

    private void tick(float seconds) {
        if (box() == null) {
            away += seconds;
            if (playing()) {
                player.pause();
                resume = true;
            }
            if (away > AWAY_SECONDS) letGo();
            return;
        }
        away = 0f;
        CgMediaPlayer now = player();
        if (now == null) return;
        if (resume) {
            now.play();
            resume = false;
        }
        // Another player's controls may have moved them
        float level = volume();
        if (now.volume() != level) now.volume(level);
        MediaChoice.settle(false);
        if (now.muted() != isMuted()) now.muted(isMuted());
        setState(PLAYING_STATE, playing());
        String wrong = now.error() == null ? null : "This can't be played: " + now.error().message();
        error.setDisplayed(wrong != null);
        if (wrong != null && !wrong.equals(error.getText())) error.setText(wrong);
        bar.tick(now, seconds);
        frame(now, seconds);
    }

    private void letGo() {
        MediaChoice.settle(true);
        if (player == null) return;
        resume |= playing();
        resumeAt = player.ended() ? 0 : player.currentTime();
        player.release();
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
