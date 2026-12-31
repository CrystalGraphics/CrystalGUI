package com.crystalgui.workbench.preview;

import com.crystalgraphics.media.image.CgImage;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgraphics.svg.SvgNode;
import com.crystalgraphics.svg.SvgPicture;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.core.data.ClipboardActions;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.ui.data.UiDataKeys;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.service.FrameScheduler;
import com.crystalgui.widget.canvas.CanvasView;
import com.crystalgui.widget.overlay.ContextMenu;
import org.joml.Vector2f;

import javax.annotation.Nullable;

/**
 * A picture on a canvas: drag to move it, turn the wheel to zoom at the pointer, right-click for the rest.
 *
 * <pre>{@code
 * PictureCanvas canvas = new PictureCanvas();
 * canvas.show(SvgPicture.draft(text, null));          // its place on the canvas stays the user's
 * canvas.show(CgImages.of("card.png", bytes));
 * canvas.fit();
 * }</pre>
 *
 * <ul>
 *   <li>It opens in the middle: a small picture enlarged, one bigger than the canvas shrunk to fit, any other at its own
 *       size. That, and {@link #fit}, follow the canvas's size until the user moves it.</li>
 *   <li>It lets go of each picture it is given once it is shown another, or {@link #clear}ed.</li>
 * </ul>
 */
public final class PictureCanvas extends CanvasView implements DataProvider {

    public static final String CLASS = "picture-canvas";
    /** While the squares that mean "nothing here" are drawn behind it. */
    public static final String TRANSPARENCY_STATE = "transparency";
    public static final DataKey<PictureCanvas> PICTURE = DataKey.create("workbench.pictureCanvas", PictureCanvas.class);

    private static final float MIN_ZOOM = 0.02f, MAX_ZOOM = 64f, STEP = 1.25f;
    /** A picture smaller than this both ways starts enlarged to about it: IntelliJ's ZoomOptions. */
    private static final float SMALL = 128f;
    private static final float MARGIN = 8f;
    private static final String ZOOM = "picture.zoom", X = "picture.x", Y = "picture.y",
            FITTED = "picture.fitted", SQUARES = "picture.transparency", LINES = "picture.grid";

    private final PictureElement picture = new PictureElement(this);
    private final Vector2f lastSize = new Vector2f(), lastPicture = new Vector2f();
    private static final float REST_SECONDS = 1f;

    /** Opens its player's settings, once it has a player. */
    @Nullable
    Runnable settings;

    private final FrameScheduler.Hook settle = this::settle;
    /** Since it last moved or zoomed. */
    private float still;
    private boolean gridShown, transparencyShown = true;
    /** The user has moved or zoomed it. */
    private boolean moved;
    /** As large as the canvas has room for, rather than as it opened. */
    private boolean fitted;
    /** While this moves it itself. */
    private boolean placing;
    /** Where a session left it, until there is a size to put it back in: zoom, then the point in the middle. */
    @Nullable
    private float[] kept;

    public PictureCanvas() {
        addClass(CLASS);
        setCullingEnabled(false);
        setZoomRange(MIN_ZOOM, MAX_ZOOM);
        setFocusPolicy(FocusPolicy.CLICK);
        setState(TRANSPARENCY_STATE, true);
        addNode(picture, 0f, 0f);
        clicks();
        onViewChanged.connect(() -> {
            if (!placing) {
                moved = true;
                fitted = false;
            }
            still = 0f;
            picture.repaint();
        });
        ContextMenu.attach(this, Commands.process(), on -> ContextMenu.of(PictureCommands.MENU).styled("media-bar-menu"));
        onConnected(() -> document().scheduler().afterLayoutIfAbsent(this, settle));
    }

    /** A click on a drawing's shape: the press and release in one place, so a drag that moved the canvas is none. */
    public final Signal.Value<SvgNode> onShapeClicked = new Signal.Value<>();

    /** How far the pointer may move in a click, in surface pixels. */
    private static final float CLICK_SLOP = 4f;
    private float pressedX, pressedY;

    private void clicks() {
        onMouseDown.attachListener((element, event) -> {
            pressedX = event.getPosition().x();
            pressedY = event.getPosition().y();
        }, true, false);
        onMouseUp.attachListener((element, event) -> {
            float x = event.getPosition().x(), y = event.getPosition().y();
            if (event.getButtonId() != CgMouseCodes.LEFT_BUTTON
                    || Math.abs(x - pressedX) > CLICK_SLOP || Math.abs(y - pressedY) > CLICK_SLOP) return;
            Vector2f at = picture.toLocal(x, y);
            SvgNode shape = picture.shapeAt(at.x, at.y);
            if (shape != null) onShapeClicked.emit(shape);
        }, true, false);
    }

    /** Marks a shape of the drawing shown: the four corners of its box in viewBox units, or null for none. */
    public void outline(@Nullable float[] corners) {
        picture.outline(corners);
    }

    // -- The picture

    public void show(SvgPicture drawing) {
        picture.show(drawing, null);
    }

    public void show(CgImage image) {
        picture.show(null, image);
    }

    public void clear() {
        picture.show(null, null);
        copy(null, null);
    }

    @Nullable
    private String copyName;
    @Nullable
    private byte[] copyBytes;

    /**
     * The file behind what is shown, which Copy Image hands over under {@code name}; null where there is none.
     *
     * <pre>{@code
     * canvas.show(CgImages.of("wolf.png", bytes));
     * canvas.copy("wolf.png", bytes);
     * }</pre>
     */
    public void copy(@Nullable String name, @Nullable byte[] file) {
        copyName = name;
        copyBytes = file;
    }

    @Nullable
    String copyName() {
        return copyName;
    }

    @Nullable
    byte[] copyBytes() {
        return copyBytes;
    }

    private final ClipboardActions clipboardActions = new ClipboardActions() {
        @Override public boolean canCut() { return false; }
        @Override public void cut() { }
        @Override public boolean canCopy() { return copyName != null; }
        @Override public void copy() { PictureCommands.copyImage(PictureCanvas.this); }
        @Override public boolean canPaste() { return false; }
        @Override public void paste() { }
    };

    /** The picture where it is one of pixels, whose playback can be stopped and moved; null for a drawing. */
    @Nullable
    public CgImage image() {
        return picture.image();
    }

    public float pictureWidth() {
        return picture.pictureWidth();
    }

    public float pictureHeight() {
        return picture.pictureHeight();
    }

    // -- The view

    /** As large as the canvas has room for, in the middle, and kept so as the canvas changes size. */
    public void fit() {
        fitted = true;
        moved = false;
        kept = null;
        place();
    }

    /** One of the picture's pixels to each of the canvas's, in the middle. */
    public void actualSize() {
        zoomTo(1f);
        if (box() != null) centerOnWorld(pictureWidth() * 0.5f, pictureHeight() * 0.5f);
        moved = true;
        fitted = false;
    }

    public void zoomIn() {
        zoomTo(getZoom() * STEP);
    }

    public void zoomOut() {
        zoomTo(getZoom() / STEP);
    }

    private void zoomTo(float zoom) {
        Box box = box();
        if (box == null) return;
        Vector2f middle = new Vector2f(viewportToWorld(box.width() * 0.5f, box.height() * 0.5f));
        setZoom(zoom);
        centerOnWorld(middle.x, middle.y);
    }

    /** Whether {@link #fit} is still in effect. */
    public boolean isFitted() {
        return fitted;
    }

    public boolean isGridShown() {
        return gridShown;
    }

    /** Lines between the picture's pixels, from the zoom they can be told apart at. */
    public void setGridShown(boolean shown) {
        gridShown = shown;
        picture.repaint();
    }

    public boolean isTransparencyShown() {
        return transparencyShown;
    }

    public void setTransparencyShown(boolean shown) {
        transparencyShown = shown;
        setState(TRANSPARENCY_STATE, shown);
    }

    private void settle(float seconds) {
        still += seconds;
        if (still > REST_SECONDS) picture.letGoOfOtherSizes();
        Box box = box();
        if (box == null || box.width() <= 0f || box.height() <= 0f || pictureWidth() <= 0f || pictureHeight() <= 0f) return;
        if (kept != null) {
            float[] at = kept;
            kept = null;
            setZoom(at[0]);
            centerOnWorld(at[1], at[2]);
            moved = true;
        } else if (!moved && (lastSize.x != box.width() || lastSize.y != box.height()
                || lastPicture.x != pictureWidth() || lastPicture.y != pictureHeight())) {
            place();
        }
        lastSize.set(box.width(), box.height());
        lastPicture.set(pictureWidth(), pictureHeight());
    }

    /** A picture smaller than {@code small} both ways enlarged to about it, in whole steps; any other at its own size. */
    static float firstZoom(float width, float height, float small) {
        return width < small && height < small ? (float) Math.ceil((small / width + small / height) * 0.5f) : 1f;
    }

    private void place() {
        Box box = box();
        float w = pictureWidth(), h = pictureHeight();
        if (box == null || box.width() <= 0f || box.height() <= 0f || w <= 0f || h <= 0f) return;
        float fits = Math.min(Math.max(1f, box.width() - MARGIN * 2f) / w, Math.max(1f, box.height() - MARGIN * 2f) / h);
        float zoom = firstZoom(w, h, SMALL);
        placing = true;
        try {
            setZoom(fitted ? fits : Math.min(zoom, fits));
            centerOnWorld(w * 0.5f, h * 0.5f);
        } finally {
            placing = false;
        }
    }

    public <T> void writeViewState(CgStateMap<T> out) {
        out.putBool(FITTED, fitted).putBool(SQUARES, transparencyShown).putBool(LINES, gridShown);
        float[] at = kept;
        Box box = box();
        if (at == null && moved && box != null) {
            Vector2f middle = viewportToWorld(box.width() * 0.5f, box.height() * 0.5f);
            at = new float[] {getZoom(), middle.x, middle.y};
        }
        if (at != null) out.putFloat(ZOOM, at[0]).putFloat(X, at[1]).putFloat(Y, at[2]);
    }

    public <T> void readViewState(CgStateMap<T> in) {
        setTransparencyShown(in.getBool(SQUARES, true));
        setGridShown(in.getBool(LINES, false));
        if (in.getBool(FITTED, false)) fit();
        float zoom = in.getFloat(ZOOM, 0f);
        if (zoom > 0f) kept = new float[] {zoom, in.getFloat(X, 0f), in.getFloat(Y, 0f)};
    }

    // -- Input

    /** Nothing on it is selected or drawn on, so the left button moves it too. */
    @Override
    protected boolean isPanTrigger(MouseEvent.Down event) {
        return event.getButtonId() == CgMouseCodes.LEFT_BUTTON || super.isPanTrigger(event);
    }

    @Override
    public Object getData(DataKey<?> key) {
        if (key == UiDataKeys.CLIPBOARD) return clipboardActions;
        return key == PICTURE ? this : null;
    }

    @Override
    protected void registerCommands(Commands registry) {
        super.registerCommands(registry);
        PictureCommands.register();
    }

    @Override
    protected void bindKeys() {
        super.bindKeys();
        PictureCommands.bindKeys(keymap());
    }
}
