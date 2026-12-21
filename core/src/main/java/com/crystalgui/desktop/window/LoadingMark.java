package com.crystalgui.desktop.window;

import java.util.List;

import com.crystalgui.desktop.DesktopKinds;

import com.crystalgui.ui.dom.Name;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;

import javax.annotation.Nullable;
import com.crystalgui.application.ApplicationKind;

/**
 * The desktop's loading view: an application's icon, shown in its window while it builds, in scale and fade alone. It
 * grows in from small as the window opens, past its size and back, and once the application's window has taken the
 * loading window's place it fades out growing over it, the backdrop fading last to show the application beneath.
 * A kind naming its own loading view shows that instead.
 *
 * <pre>{@code
 * starter.content().append(new LoadingMark(kind.icon(), kind.displayName()));   // grows in once attached
 * // the application's main window has taken the starter's place:
 * LoadingMark.leaveOver(starter, successor);                                     // before the starter is destroyed
 * }</pre>
 *
 * <ul>
 *   <li>It is drawn only after a 200 ms delay: a build that lands sooner shows its application with no mark seen.</li>
 *   <li>Played on the document's frames, as anything inside a window is: the compositor moves a window's surface, not
 *       what is drawn in it.</li>
 *   <li>{@link #leaveOver} covers nothing when the mark was never seen: a build that beat the window's open shows the
 *       application at once.</li>
 * </ul>
 */
public final class LoadingMark extends UIElement {

    public static final Name NAME = DesktopKinds.LOADING_MARK;

    /** On the mark; its icon is the {@code __window-icon__} child. */
    public static final String MARK_CLASS = "__loading-mark__";
    /** The starter's backdrop and mark laid over its successor's content while they leave. */
    public static final String COVER_CLASS = "__loading-cover__";
    /** On a cover that is a loading view of its own, over content already built: it carries the wash. */
    public static final String VIEW_CLASS = "__loading-view__";
    /** On a mark that grows in once attached, which the sheet animates. */
    public static final String GROWING_IN_CLASS = "__growing-in__";
    /** The cover's state while it and its mark leave, which the sheet animates. */
    public static final String LEAVING_STATE = "leaving";
    /** Drawn, barely, through the entry delay: its first draw (layer, icon raster) lands while nothing else changes. */
    private static final float HELD_OPACITY = 0.003f;
    private final String icon;
    private final String title;

    /** A mark that grows in once attached. */
    public LoadingMark(@Nullable String icon, @Nullable String title) {
        this(icon, title, true);
    }

    private LoadingMark(@Nullable String icon, @Nullable String title, boolean settles) {
        super(NAME);
        this.icon = icon;
        this.title = title;
        addClass(MARK_CLASS);
        append(new WindowIcon().show(icon, title));
        // Its growth is the sheet's, played each time it joins a tree
        if (settles) addClass(GROWING_IN_CLASS);
    }

    /** Its icon is its own part, made by its constructor: a description holds none. */
    @Override
    public List<UIElement> describedChildren() {
        return List.of();
    }

    /**
     * The loading view laid over a frame's content: {@code kind}'s own, else its mark, centred on the wash.
     *
     * <pre>{@code
     * UIElement cover = LoadingMark.cover(kind);
     * frame.content().append(cover);      // while its state has not arrived
     * cover.parent().remove(cover);       // once it has
     * }</pre>
     */
    public static UIElement cover(ApplicationKind kind) {
        UIElement cover = new UIElement();
        cover.addClass(COVER_CLASS);
        cover.addClass(VIEW_CLASS);
        UIElement own = kind.makeLoadingView();
        cover.append(own != null ? own : new LoadingMark(kind.icon(), kind.displayName()));
        return cover;
    }

    /**
     * Lays {@code starter}'s mark and backdrop over {@code successor}'s content and plays them out from where the mark
     * is now: the mark fading as it grows, then the backdrop. Nothing when {@code starter} shows no mark yet.
     */
    public static void leaveOver(WindowFrame starter, WindowFrame successor) {
        leave(starter, successor, false);
    }

    /**
     * {@code starter}'s mark leaves where it stands, growing as it fades, so a starter that stays on top and fades can
     * carry it. Nothing when it shows no mark yet.
     */
    public static void leaveInPlace(WindowFrame starter) {
        leave(starter, starter, true);
    }

    private static void leave(WindowFrame starter, WindowFrame host, boolean replaceMark) {
        LoadingMark mark = markOf(starter);
        if (mark == null) return;
        // Where its entry has it now; held at its first opacity through the entry delay, it shows no mark yet
        Float opacity = mark.getStyle().getComputed(StylePropertyRegistry.OPACITY);
        if (opacity == null || opacity <= HELD_OPACITY) return;
        Transform at = Transform.composed(mark.computedStyle());

        UIElement cover = new UIElement();
        cover.addClass(COVER_CLASS);
        LoadingMark leaving = new LoadingMark(mark.icon, mark.title, false);
        cover.append(leaving);
        host.content().append(cover);
        // A NEW MARK, not the old one's second flight: its entry's is spent, and a second never played
        if (replaceMark) leave(mark);
        // From where its entry has it; at rest that is no transform at all, which a scale cannot interpolate from
        cover.setVariable("--loading-mark-from", at.isIdentity() ? "scale(1, 1)" : StylePropertyRegistry.TRANSFORM.write(at));
        cover.setVariable("--loading-mark-from-opacity", String.valueOf(opacity));
        // The sheet plays both out; the cover goes when they are over, or with whatever closes the window first
        cover.playState(LEAVING_STATE, () -> leave(cover));
    }

    /** Off whatever holds it now: an application may have put other content in its window since. */
    private static void leave(UIElement cover) {
        UINode parent = cover.parent();
        if (parent != null) parent.remove(cover);
    }

    @Nullable
    private static LoadingMark markOf(WindowFrame frame) {
        for (UIElement child : frame.content().children()) {
            if (child instanceof LoadingMark mark) return mark;
        }
        return null;
    }
}
