package com.crystalgui.desktop.taskbar;

import com.crystalgui.desktop.DesktopKinds;

import com.crystalgui.core.signal.Signal;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.desktop.window.WindowIcon;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.ui.event.MouseEvent;

import javax.annotation.Nullable;

/**
 * The panel a taskbar entry raises on hover — Windows' thumbnail preview.
 *
 * <p>An icon, the window's title, a close button, and a live picture of the window itself. It is one
 * panel that MOVES between entries rather than one per entry, which is both what Windows does and the
 * only way the slide between two neighbouring entries can be a single continuous motion.</p>
 *
 * <h3>The title is elided and carries its own tooltip</h3>
 *
 * <p>A preview is about as wide as the picture, which is narrower than plenty of window titles — so the
 * title clips, and Windows answers that with a tooltip above the panel carrying the full text. Ours
 * hangs it off the label, which is where the engine's tooltips anchor. Retained and re-texted rather than
 * re-attached, because {@code Tooltip.attach} ADDS a listener pair: calling it again per window would
 * leave the first tooltip live with the old title on it.</p>
 *
 * <h3>What it does not do</h3>
 *
 * <p>No light dismiss and no close watcher. A preview is governed by the pointer — it appears when you
 * rest on an entry and goes when you leave both the entry and the panel — so joining the popover stack
 * would make Escape and a stray click fight the hover for control of it.</p>
 */
public class WindowPreview extends UIElement {

    /**
     * Its own kind, and every concrete node needs one.
     *
     * <p>No shipped rule names this tag — the sheet keys on the classes — but a subclass that
     * declares none INHERITS {@code UIElement.NAME}, so it would report {@code element} and match
     * every bare {@code element} rule there ever is. That is the {@code ToolWindowFrame} trap
     * from the other side, and {@code NodeKindsCoverageTest} is what makes it a compile-time
     * question rather than an unstyled widget somebody reports.</p>
     */
    public static final Name NAME = DesktopKinds.WINDOW_PREVIEW;

    public static final String PREVIEW_CLASS = "window-preview";
    public static final String HEADER_CLASS = "window-preview-header";
    public static final String TITLE_CLASS = "window-preview-title";
    public static final String CLOSE_CLASS = "window-preview-close";
    public static final String ICON_CLASS = "window-preview-icon";

    private final UIElement header = new UIElement();
    private final WindowIcon icon = new WindowIcon();
    private final UIText title = new UIText("");
    private final Button close = new Button("");
    /** One height for every window and a width that follows it, as Windows' previews. */
    private final WindowThumbnail thumbnail = new WindowThumbnail().setHeightFixed(true);
    private final Tooltip titleTooltip;

    @Nullable
    private WindowFrame frame;

    /** The panel was clicked — the taskbar activates the window. */
    public final Signal.Action onActivated = new Signal.Action();

    /** The window was closed from here, so whoever is showing this should stop. */
    public final Signal.Action onClosed = new Signal.Action();

    public WindowPreview() {
        super(NAME);
        addClass(PREVIEW_CLASS);

        icon.addClass(ICON_CLASS);
        // Unhittable, like every composite part: click-focus targets the exact element hit, so a
        // hittable icon would swallow the press that activates the window.
        icon.setHitTest(false);
        title.addClass(TITLE_CLASS);
        title.setHitTest(false);
        // SIZED BY ITS BOX, stated rather than left to the auto-detect. The title is `width: 0;
        // flex-grow: 1` and elides into whatever the header gives it -- but the detect runs on the
        // first recompute after attach, reads contentBoxWidth() while this panel is still
        // `display: none`, sees zero, and latches SELF-sizing: the title then pushes its text width at
        // IMPORTANT for good, cannot shrink, and shoves the close button out past the panel's edge.
        // Only for a title longer than the picture is wide, which is why it was reported for one
        // window and not the others. The activity bar's badge paid for the same race. @see UIText#neverSelfSizeWidth

        close.addClass(CLOSE_CLASS);
        close.attachListener(() -> {
            WindowFrame target = frame;
            if (target != null) target.requestClose();
            onClosed.emit();
        });

        header.addClass(HEADER_CLASS);
        header.append(icon);
        header.append(title);
        header.append(close);
        append(header);
        append(thumbnail);

        titleTooltip = Tooltip.attach(title, "");

        // A PRESS ANYWHERE THAT IS NOT THE CLOSE BUTTON activates the window. On the bubble phase, so a
        // press on the button itself is that button's -- the two booleans are additive, and target-only
        // would never hear a press that landed on a child at all.
        events.getGroup(MouseEvent.Down.class).attachListener((element, event) -> {
            if (isWithin(((UIElement) event.getTarget()), close)) return;
            onActivated.emit();
        }, false, true);
    }

    private static boolean isWithin(@Nullable UIElement element, UIElement ancestor) {
        for (UIElement walk = element; walk != null; walk = walk.parentElement()) {
            if (walk == ancestor) return true;
        }
        return false;
    }

    /**
     * Keeps the placeholder in step with the window and the header the width of the picture. Cheap and
     * idempotent, and called per frame while a preview is up: a window can be minimised under its own preview.
     *
     * @return whether the panel's geometry changed, so a caller about to place it measures again
     */
    public boolean syncThumbnail() {
        return thumbnail.syncSize() | matchHeaderToThumbnail();
    }

    /** Whether the picture is the icon-tile placeholder rather than the window. */
    public boolean isShowingPlaceholder() {
        return thumbnail.isShowingPlaceholder();
    }

    /**
     * How much wider the panel ends up than it is now, once the picture's width transition lands: zero at rest,
     * NaN before the picture has been sized. What a placement centres on.
     */
    float pendingWidthChange() {
        Box box = thumbnail.box();
        float target = thumbnail.targetWidth();
        return box == null || Float.isNaN(target) ? Float.NaN : target - box.width();
    }

    /** The picture's width at the sheet's size, NaN before it has been sized. @see WindowThumbnail#setSqueeze */
    float naturalThumbnailWidth() {
        return thumbnail.naturalWidth();
    }

    /** Holds the picture to a share of the sheet's size; {@link #syncThumbnail} applies it. */
    void setSqueeze(float share) {
        thumbnail.setSqueeze(share);
    }

    /** The picture's box, or {@code null} before the panel's first layout. */
    @Nullable
    Box thumbnailBox() {
        return thumbnail.box();
    }

    /** The width last written to the header, so an unchanged one writes nothing. */
    private float headerWidth = Float.NaN;

    /**
     * Makes the header exactly as wide as the picture, so it can never be what sizes the panel.
     *
     * <h4>The gap around the picture has to be the panel's PADDING and nothing else</h4>
     *
     * <p>A panel sizes to its widest child. Left to itself the header is that child — its title is a
     * word of arbitrary length — so the gap either side of the picture became a function of the WINDOW'S
     * NAME: generous around "Crystal Editor", almost none around "Geometry", with the picture centred in
     * whatever was left over. The caption above a preview is not allowed to decide the size of the frame
     * the preview is in.</p>
     *
     * <p>Two CSS attempts at this failed and are worth not repeating. {@code width: 100%} still leaves a
     * flex item contributing its own content to its parent's intrinsic width; so does
     * {@code width: 0; min-width: 100%}, which is the idiom for exactly this and which Taffy does not
     * honour the way a browser would. A DEFINITE width is counted and nothing else is, so the header is
     * given one.</p>
     *
     * <p>Measured rather than computed, which is the whole reason this is reliable: the thumbnail's own
     * width is subject to the sheet's {@code min-width} and {@code max-width}, so the number it asked for
     * and the number it got are not always the same, and it is the one it GOT that the panel is built
     * from.</p>
     *
     * @return whether the width changed, so the caller knows a measurement it holds is stale
     */
    private boolean matchHeaderToThumbnail() {
        // A NULL BOX IS THE SAME STATEMENT AS A ZERO ONE, and the guard below only ever said one of
        // them. A thumbnail that has not been laid out has no box at all -- which is every frame
        // between a minimise starting and the preview's first layout, so minimising a window threw
        // here rather than showing a preview.
        Box box = thumbnail.box();
        float width = box == null ? 0f : box.width();
        if (width <= 0f || Math.abs(width - headerWidth) < 0.5f) return false;
        headerWidth = width;
        StyleGroup.inlinePipeline(header.getStyle().getLayoutGroup(), l -> l.width(width));
        return true;
    }

    /** The window shown, or null. */
    @Nullable
    public WindowFrame frame() {
        return frame;
    }

    public WindowPreview setFrame(@Nullable WindowFrame frame) {
        return setFrame(frame, 0L);
    }

    /** Points the preview at a window, cross-fading the picture from the last one over {@code fadeSeconds}. */
    public WindowPreview setFrame(@Nullable WindowFrame frame, double fadeSeconds) {
        this.frame = frame;
        thumbnail.setFrame(frame, fadeSeconds);
        String text = frame == null ? "" : frame.getTitle();
        title.setText(text);
        titleTooltip.setText(text);
        // THE SAME TILE THE ENTRY BENEATH THIS DRAWS -- one WindowIcon for the strip, the preview and the
        // switcher, so a window's icon is one picture wherever it is shown. @see WindowIcon
        icon.show(frame == null ? null : frame.iconName(), frame == null ? text : frame.iconTitle());
        syncThumbnail();
        return this;
    }
}
