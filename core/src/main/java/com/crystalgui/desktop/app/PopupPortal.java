package com.crystalgui.desktop.app;

import com.crystalgui.desktop.window.WindowFrame;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import org.joml.Vector2f;

import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.core.cursor.Cursor;
import com.crystalgraphics.platform.service.CgCursorService;
import com.crystalgui.core.data.ReadOnlyVec2f;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.Surface;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.DragEvent;
import com.crystalgui.ui.service.ForeignDrag;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.ui.service.FrameScheduler;
import com.crystalgui.ui.service.CursorSource;

import dev.vfyjxf.taffy.style.TaffyPosition;

/**
 * Where the shell shows an application's popups: in its top layer, above every window, exactly where the application
 * laid them out relative to the window it last took input in. Drawn and hit-tested where the application has them, so
 * nothing here moves them. It also tells the application how far they may go ({@link UIDocument#setPopupBounds}): past its
 * window, to the edges of the work area, or of the screen where there is no desktop.
 *
 * <pre>{@code
 * appDocument.showPopupsIn(shell);    // by AppWindows, with the application's first window
 * }</pre>
 *
 * <ul>
 *   <li>A popup's {@code backdrop-filter} is drawn here, under the picture: over the window it opened on.</li>
 *   <li>The portal draws the picture and takes no pointer itself; one small child per popup does, so the space between
 *       two popups stays the shell's. A press anywhere else in the shell closes the popups.</li>
 *   <li>Pointer events over a popup go to the application's document in its own pixels. Keys reach it through the
 *       focused window, as any key does.</li>
 *   <li>A press on a popup leaves the focus where it was, on the application's window.</li>
 *   <li>A file or picture dragged over a popup from another program is handed to the application, which answers
 *       whether it takes it.</li>
 * </ul>
 */
final class PopupPortal extends UIElement {

    /** What the sheets address it by. */
    static final Name NAME = Name.of("popupportal");

    private final AppDocument appDocument;
    private final PopupLayer layer;
    private float left = Float.NaN, top, width = -1f, height = -1f;
    /** Where the popups' corner is, in the application's document: what a pointer over this is relative to. */
    private float originX, originY;
    /** The application's units in one of the shell's: its document keeps a zoom of its own. */
    private float units = 1f;
    /** One per popup shown, in the order of {@link PopupLayer#rectangles()}. */
    private final List<Slot> slots = new ArrayList<>();
    /** One per popup with glass, under the picture. */
    private final List<Pane> panes = new ArrayList<>();
    private final Picture picture = new Picture();

    PopupPortal(AppDocument appDocument, PopupLayer layer) {
        super(NAME);
        this.appDocument = appDocument;
        this.layer = layer;
        layout(l -> l.width(0f).height(0f));
        setFocusPolicy(FocusPolicy.NONE);
        set(Attribute.HIT_TRANSPARENT, true);
        picture.setHitTest(false);
        picture.layout(l -> l.positionType(TaffyPosition.ABSOLUTE).left(0f).top(0f).widthPercent(100f).heightPercent(100f));
        append(picture);
        layer.onChanged(() -> {
            UIDocument shell = document();
            if (shell != null) shell.execute(picture::repaint);
        });
        onConnected(() -> document().scheduler().everyIfAbsent(this, place));
        whileConnected(() -> document().onMouseDown.subscribe((element, event) -> {
            if (layer.rectangles().length > 0 && !within(event.getTarget() instanceof UIElement hit ? hit : null)) appDocument.dismissPopups();
        }, true, false));
    }

    /** Over one popup, in the portal's own pixels. */
    private static class Over extends UIElement {
        private float left = Float.NaN, top, width, height;

        void place(float x, float y, float w, float h) {
            if (x == left && y == top && w == width && h == height) return;
            left = x;
            top = y;
            width = w;
            height = h;
            layout(l -> l.positionType(TaffyPosition.ABSOLUTE).left(x).top(y).width(w).height(h));
        }
    }

    /** The glass under one popup. */
    private static final class Pane extends Over {
        @Nullable
        private PopupLayer.Glass shown;

        Pane() {
            setHitTest(false);
        }

        void show(PopupLayer.Glass glass, float units) {
            if (glass.equals(shown)) return;
            shown = glass;
            StyleGroup.inlinePipeline(getStyle().getGeneralGroup(),
                    g -> g.backdropFilter(glass.filter()).borderRadius(glass.radius() / units).opacity(glass.opacity()));
        }
    }

    /** What takes the pointer over one popup. */
    private final class Slot extends Over implements CursorSource {
        Slot() {
            // A press here is a press in the application: the shell must not clear the focus its window holds.
            setFocusPolicy(FocusPolicy.NONE);
            setRetainsFocus(true);
            onMouseMove.connect(event -> pointer(event.getPosition(), -1, false, 0f));
            onMouseDown.connect(event -> {
                pointer(event.getPosition(), event.getButtonId(), true, 0f);
                UIDocument shell = document();
                if (shell == null) return;
                // Keys follow the window the popups belong to, wherever the shell's focus was.
                ClientPortal window = appDocument.active();
                if (window != null) shell.focus().requestPointerFocus(window);
                shell.input().setPointerCapture(this);
            });
            onMouseUp.connect(event -> {
                pointer(event.getPosition(), event.getButtonId(), false, 0f);
                UIDocument shell = document();
                if (shell != null && shell.input().pointerCaptureTarget() == this) shell.input().releasePointerCapture();
            });
            onMouseScroll.connect(event -> pointer(event.getPosition(), -1, false, event.getScroll()));
            forwardOutsideDrags();
        }

        private void forwardOutsideDrags() {
            events.getGroup(DragEvent.Over.class).connect(event -> {
                if (!ClientPortal.outside(event)) return;
                Vector2f there = toApplication(event.getPosition().x(), event.getPosition().y());
                if (there != null && appDocument.dragOver(event.getPayload(), there.x, there.y)) event.preventDefault();
            });
            events.getGroup(DragEvent.Drop.class).connect(event -> {
                if (!ClientPortal.outside(event)) return;
                Vector2f there = toApplication(event.getPosition().x(), event.getPosition().y());
                if (there != null) appDocument.dragDrop(there.x, there.y);
            });
            events.getGroup(DragEvent.Leave.class).connect(event -> {
                if (event.getTarget() == this && event.getSource() == ForeignDrag.SOURCE) appDocument.dragLeave();
            });
        }

        @Override
        public Cursor cursorAt(float x, float y) {
            return appDocument.cursor();
        }

        @Override
        public CgCursorService.Image cursorImageAt(float x, float y) {
            return appDocument.cursorImage();
        }
    }

    /** Whether a press on {@code target} is on these popups, or on a window of the application they belong to. */
    private boolean within(@Nullable UIElement target) {
        for (UIElement node = target; node != null; node = node.parentElement()) {
            if (node == this) return true;
            if (node instanceof ClientPortal portal && portal.application() == appDocument) return true;
        }
        return false;
    }

    private final FrameScheduler.Hook place =   delta -> {
        placeNow();
    };

    /** Puts the portal over the popups: at their place relative to the active window's page. */
    private void placeNow() {
        float[] occupied = layer.occupied();
        ClientPortal window = appDocument.activePage();
        Box windowBox = window == null ? null : window.box();
        UIDocument shell = document();
        // Only the shell the window is in can say where it is
        if (windowBox != null && shell != null && window.document() == shell) boundPopups(window, windowBox, shell);
        if (occupied == null || windowBox == null || shell == null) {
            setPlace(left, top, 0f, 0f);
            slotsFor(new float[0][]);
            panesFor(List.of());
            return;
        }
        float scale = shell.styles().layoutZoom();
        units = scale / appDocument.scale();
        // A box's world position is in surface pixels and a style's left and top are logical: the window's is converted.
        // The popups' rectangles are the application's, in its units
        originX = occupied[0] / units;
        originY = occupied[1] / units;
        setPlace(windowBox.worldX() / scale + originX, windowBox.worldY() / scale + originY, occupied[2] / units - originX,
                occupied[3] / units - originY);
        slotsFor(layer.rectangles());
        panesFor(layer.glass());
        // The application draws its picture after it says it changed, and this one's drawing is kept: looked at again
        if (!paintedIs(layer.picture())) picture.repaint();
    }

    /** What the last paint drew of the popups: their picture, null for none, and where its corner and edges were. */
    @Nullable
    private Surface painted;
    private float paintedLeft, paintedTop, paintedWidth, paintedHeight;

    private boolean paintedIs(@Nullable Surface now) {
        if (now != painted || now == null) return now == painted;
        return now.pictureLeft() == paintedLeft && now.pictureTop() == paintedTop
                && now.pictureDeviceWidth() == paintedWidth && now.pictureDeviceHeight() == paintedHeight;
    }

    /**
     * Tells the application how far its popups may go: the work area its window is in, or the whole shell where there is
     * none (a game screen), from the window's corner. Every frame, open popups or not, so the first placement has it.
     */
    private void boundPopups(UIElement window, Box windowBox, UIDocument shell) {
        UIElement frame = window;
        while (frame != null && !(frame instanceof WindowFrame)) frame = frame.parentElement();
        UIElement area = frame == null ? null : frame.parentElement();
        Box within = area != null && area.box() != null ? area.box() : shell.box();
        if (within == null) return;
        appDocument.popupArea(within.worldX() - windowBox.worldX(), within.worldY() - windowBox.worldY(),
                within.width() * within.zoom(), within.height() * within.zoom());
    }

    private void setPlace(float x, float y, float w, float h) {
        if (Float.isNaN(x)) return;
        if (x == left && y == top && w == width && h == height) return;
        left = x;
        top = y;
        width = w;
        height = h;
        layout(l -> l.left(x).top(y).width(w).height(h));
    }

    private void panesFor(List<PopupLayer.Glass> glass) {
        while (panes.size() > glass.size()) remove(panes.remove(panes.size() - 1));
        while (panes.size() < glass.size()) {
            Pane pane = new Pane();
            insertAt(panes.size(), pane);
            panes.add(pane);
        }
        for (int i = 0; i < glass.size(); i++) {
            PopupLayer.Glass each = glass.get(i);
            panes.get(i).place(each.x0() / units - originX, each.y0() / units - originY, (each.x1() - each.x0()) / units,
                    (each.y1() - each.y0()) / units);
            panes.get(i).show(each, units);
        }
    }

    /** One slot per popup, over it, in the portal's own pixels. */
    private void slotsFor(float[][] rects) {
        while (slots.size() > rects.length) remove(slots.remove(slots.size() - 1));
        while (slots.size() < rects.length) {
            Slot slot = new Slot();
            slots.add(slot);
            append(slot);
        }
        for (int i = 0; i < rects.length; i++) {
            float[] r = rects[i];
            slots.get(i).place(r[0] / units - originX, r[1] / units - originY, (r[2] - r[0]) / units, (r[3] - r[1]) / units);
        }
    }

    /** What the application drew, between the glass and what takes the pointer. */
    private final class Picture extends UIElement {
        @Override
        public void paintContent(CgUiPaintContext ctx, Box box) {
            Surface drawn = PopupPortal.this.width > 0f ? layer.picture() : null;
            painted = drawn;
            if (drawn == null) return;
            paintedLeft = drawn.pictureLeft();
            paintedTop = drawn.pictureTop();
            paintedWidth = drawn.pictureDeviceWidth();
            paintedHeight = drawn.pictureDeviceHeight();
            // The whole picture, shifted so the popups' corner is this box's: what is not a popup in it is transparent.
            float s = units * appDocument.scale();   // the shell's scale
            drawn.drawPicture(ctx, drawn.pictureLeft() / s - originX, drawn.pictureTop() / s - originY,
                    drawn.pictureDeviceWidth() / s, drawn.pictureDeviceHeight() / s);
        }
    }

    private void pointer(ReadOnlyVec2f at, int button, boolean pressed, float wheel) {
        Vector2f there = toApplication(at.x(), at.y());
        if (there == null) return;
        appDocument.mouse(new CgSystemInput.Mouse.Event(Math.round(there.x), Math.round(there.y), 0, 0, button, pressed,
                wheel, System.currentTimeMillis()));
    }

    /** A point of the shell's document in the device pixels of the application's, or null out of a document. */
    @Nullable
    private Vector2f toApplication(float x, float y) {
        if (document() == null) return null;
        return toLocal(x, y).add(originX, originY).mul(AppDocument.zoomOf(this));
    }
}
