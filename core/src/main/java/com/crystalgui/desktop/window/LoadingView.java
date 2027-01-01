package com.crystalgui.desktop.window;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.FaultReport;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.desktop.DesktopKinds;
import com.crystalgui.desktop.motion.WindowAnimator;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.overlay.ButtonRowKeys;
import com.crystalgui.widget.text.UIText;

import javax.annotation.Nullable;

import java.util.List;

/**
 * What an application shows until it can be used: while it builds, while its state has not arrived, and when it could
 * not start. It says more the longer it takes; an opening window shows it for a second at least, so that its icon is seen.
 *
 * <pre>{@code
 * // an opening window: how the application last looked, where that is known, and its Cancel
 * LoadingView view = new LoadingView(kind).look(looks.of(kind.id(), theme)).onCancel(frame::requestClose);
 * frame.content().append(view);
 * view.says("Opening 12 files", 0.4f);                        // Float.NaN: it does not know how far
 * view.failed(report, List.of(new Choice("Try again", retry), new Choice("Close", close)));
 * view.restart();                                              // tried again
 *
 * // over a page that waits for its state
 * LoadingView cover = LoadingView.cover(kind, frame::requestClose);
 * page.append(cover);
 * cover.leave();                                               // fades out, then goes
 * }</pre>
 *
 * <table>
 *   <caption>What it says, by how long it has shown</caption>
 *   <tr><td>at once</td><td>how the application last looked, else the theme's surface</td></tr>
 *   <tr><td>0.1 s, or 0.3 s over a page (the sheet's delays)</td><td>its icon, a light running round it, or its progress</td></tr>
 *   <tr><td>{@value #SLOW_SECONDS} s, {@link #SLOW_STATE}</td><td>what it is doing</td></tr>
 *   <tr><td>{@value #LATE_SECONDS} s, {@link #LATE_STATE}</td><td>that it takes longer than usual, and Cancel</td></tr>
 * </table>
 *
 * <ul>
 *   <li>A kind's own view ({@code ApplicationKind.Builder.loadingView}) shows in place of the icon and the words; a
 *       failure still shows here.</li>
 *   <li>The host's thread. An application says what it is doing from any: {@code AppContext.loading}.</li>
 * </ul>
 */
public final class LoadingView extends UIElement {

    public static final Name NAME = DesktopKinds.LOADING_VIEW;

    /** On one laid over a page already built. */
    public static final String COVER_CLASS = "loading-cover";
    public static final String FACE_CLASS = "loading-face";
    public static final String ICON_CLASS = "loading-icon";
    public static final String WORDS_CLASS = "loading-words";
    public static final String MESSAGE_CLASS = "loading-message";
    public static final String DETAIL_CLASS = "loading-detail";
    public static final String ACTIONS_CLASS = "loading-actions";
    /** On the button that does what is most likely wanted. */
    public static final String MAIN_CLASS = "loading-main-action";

    /** Long enough to be told what it is doing. */
    public static final String SLOW_STATE = "slow";
    /** Longer than anything should take. */
    public static final String LATE_STATE = "late";
    /** It knows how far it is: {@code --loading-progress}, 0 to 1. */
    public static final String PROGRESS_STATE = "progress";
    /** It has a picture of how the application last looked. */
    public static final String LOOK_STATE = "look";
    public static final String FAILED_STATE = "failed";
    public static final String LEAVING_STATE = "leaving";

    static final int SLOW_SECONDS = 2, LATE_SECONDS = 10;
    /** The least an opening window shows it: less, and its icon is a flicker. */
    private static final double LEAST_SECONDS = 1;

    /** One of a failure's buttons. */
    public record Choice(String label, Runnable run) {
    }

    private final String name;
    @Nullable
    private final UIElement own;
    private final UIElement face = new UIElement(), actions = new UIElement();
    /** Left and Right between what is offered, as in a dialog. */
    private final ButtonRowKeys keys = ButtonRowKeys.install(actions);
    private final UIText message = new UIText(""), detail = new UIText("");
    @Nullable
    private Runnable cancel;
    /** What it is doing, as it was last told. */
    private String doing;
    /** The document's time it began to wait at. */
    private double since;
    private Connection slow = Connection.DISCONNECTED, late = Connection.DISCONNECTED;

    public LoadingView(ApplicationKind kind) {
        this(kind.displayName(), kind.icon(), kind.makeLoadingView());
    }

    /** As a description inflates one: nobody's. */
    public LoadingView() {
        this("", null, null);
    }

    private LoadingView(String name, @Nullable String icon, @Nullable UIElement own) {
        super(NAME);
        this.name = name;
        this.own = own;
        UIElement mark = new WindowIcon().show(icon, name);
        mark.addClass(ICON_CLASS);
        UIElement words = new UIElement();
        words.addClass(WORDS_CLASS);
        message.addClass(MESSAGE_CLASS);
        detail.addClass(DETAIL_CLASS);
        actions.addClass(ACTIONS_CLASS);
        words.append(message);
        words.append(detail);
        words.append(actions);
        face.addClass(FACE_CLASS);
        face.append(mark);
        face.append(words);
        append(own != null ? own : face);
        doing = "Opening " + name;
        speak(doing, "");
        whileConnected(this::count);
    }

    /** One laid over a page of {@code kind} that waits for its state; {@code cancel} is offered once it takes long. */
    public static LoadingView cover(ApplicationKind kind, @Nullable Runnable cancel) {
        LoadingView cover = new LoadingView(kind).onCancel(cancel);
        cover.addClass(COVER_CLASS);
        return cover;
    }

    /** Its parts are its own, made by its constructor: a description holds none. */
    @Override
    public List<UIElement> describedChildren() {
        return List.of();
    }

    /** Shows {@code look} under everything else; none for null. */
    public LoadingView look(@Nullable LastLook look) {
        if (look == null) return this;
        insertAt(0, look);
        insertAt(1, look.sharp());
        setState(LOOK_STATE, true);
        return this;
    }

    /** What its Cancel does; without one it offers none. */
    public LoadingView onCancel(@Nullable Runnable cancel) {
        this.cancel = cancel;
        return this;
    }

    /** What it is doing now, and how far it is from 0 to 1, or {@link Float#NaN}. Nothing once it failed. */
    public void says(String what, float progress) {
        if (hasState(FAILED_STATE)) return;
        doing = what;
        if (!hasState(LATE_STATE)) speak(what, "");
        boolean known = !Float.isNaN(progress);
        if (known) setVariable("--loading-progress", String.valueOf(Math.max(0f, Math.min(1f, progress))));
        setState(PROGRESS_STATE, known);
    }

    /** It could not start: says why, and offers {@code choices}, the first the main one. */
    public void failed(FaultReport report, List<Choice> choices) {
        slow.disconnect();
        late.disconnect();
        if (own != null && own.parent() == this) {
            remove(own);
            append(face);
        }
        setState(SLOW_STATE, false);
        setState(LATE_STATE, false);
        setState(PROGRESS_STATE, false);
        setState(FAILED_STATE, true);
        // What went wrong, without the name of the class that says so: its details have that
        speak(report.title(), report.reason().replaceFirst("^[\\w.$]+(Exception|Error): ", ""));
        offer(choices);
    }

    /** Waits from the start again: tried once more. */
    public void restart() {
        setState(FAILED_STATE, false);
        offer(List.of());
        doing = "Opening " + name;
        speak(doing, "");
        slow.disconnect();
        late.disconnect();
        count();
    }

    /** Whether it has shown for long enough to have been seen, so that its application may take its place. */
    public boolean seen() {
        return UIDocument.timeOf(this) - since >= LEAST_SECONDS;
    }

    /** Fades out where it is, then goes; the page under it takes the pointer at once. */
    public void leave() {
        if (parent() == null) return;
        if (!WindowAnimator.isEnabled()) {
            parent().remove(this);
            return;
        }
        setHitTest(false);
        playState(LEAVING_STATE, () -> {
            UINode parent = parent();
            if (parent != null) parent.remove(this);
        });
    }

    /** Tells it, by state, how long it has been. */
    private Connection count() {
        UIDocument at = document();
        if (at == null || hasState(FAILED_STATE)) return Connection.DISCONNECTED;
        since = UIDocument.timeOf(this);
        slow = at.scheduler().after(this, SLOW_SECONDS, () -> setState(SLOW_STATE, true));
        late = at.scheduler().after(this, LATE_SECONDS, () -> {
            setState(LATE_STATE, true);
            speak("This is taking longer than usual", doing);
            if (cancel != null) offer(List.of(new Choice("Cancel", cancel)));
        });
        return () -> {
            slow.disconnect();
            late.disconnect();
        };
    }

    private void speak(String what, String more) {
        message.setText(what);
        detail.setText(more);
        detail.setDisplayed(!more.isEmpty());
    }

    private void offer(List<Choice> choices) {
        actions.removeAll();
        for (Choice each : choices) {
            Button button = new Button(each.label());
            if (actions.children().isEmpty() && choices.size() > 1) button.addClass(MAIN_CLASS);
            button.onPressed.connect(each.run()::run);
            actions.append(button);
        }
        if (!choices.isEmpty()) actions.append(keys.ring());
        actions.setDisplayed(!choices.isEmpty());
    }
}
