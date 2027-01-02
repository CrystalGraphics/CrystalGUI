package com.crystalgui.desktop.app;

import com.crystalgraphics.input.CgInputSurface;
import com.crystalgraphics.input.CgPick;
import com.crystalgraphics.input.CgPointerSource;
import com.crystalgraphics.input.CgSurfaceMapping;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.platform.service.CgCursorService;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/*
 * An application's document as it shows through one element of another document: a window's portal or a popup slot.
 * Events arrive in the application's pixels; the element holding it only learns that it was pressed, so its window
 * raises and menus outside close.
 */
final class PortalSurface implements CgInputSurface {

    private static final int NOWHERE = -1_000_000;

    private final AppDocument application;
    private final UIElement slot;
    /* Which client to put on top before the event: a window's, or null for popups */
    @Nullable
    private final ClientRoot client;
    @Nullable
    private volatile Placed placed;
    /* Buttons the application holds, on the host's thread */
    private int down;

    PortalSurface(AppDocument application, UIElement slot, @Nullable ClientRoot client) {
        this.application = application;
        this.slot = slot;
        this.client = client;
    }

    /**
     * Where {@code slot}'s pixels are the application's: a point of its document, local to the slot, times
     * {@code scale}, moved by ({@code x}, {@code y}). The shell's thread, after layout.
     */
    CgSurfaceMapping mapping(Box box, float scale, float x, float y) {
        return placed = new Placed(new Matrix4f(box.worldToLocal()), box.worldToLocal().invert(new Matrix4f()), scale, x, y);
    }

    private record Placed(Matrix4f toLocal, Matrix4f toShell, float scale, float x, float y) implements CgSurfaceMapping {
        @Override
        public boolean in(float atX, float atY, float[] out) {
            Vector3f at = toLocal.transformPosition(new Vector3f(atX, atY, 0f));
            out[0] = at.x * scale + x;
            out[1] = at.y * scale + y;
            return true;
        }

        @Override
        public boolean out(float atX, float atY, float[] out) {
            Vector3f at = toShell.transformPosition(new Vector3f((atX - x) / scale, (atY - y) / scale, 0f));
            out[0] = at.x;
            out[1] = at.y;
            return true;
        }
    }

    @Override
    public void pick(float x, float y, CgPick out) {
        out.here();
    }

    @Override
    public boolean focusable() {
        return false;   // the shell's focus decides which window has the keyboard; the press tells it
    }

    @Override
    public void pointer(CgSystemInput.Mouse.Event event, CgPointerSource source) {
        UIDocument shell = slot.document();
        if (shell == null) return;
        boolean button = event.button() >= 0;
        if (button && event.state()) {
            down++;
            shell.execute(() -> {
                if (slot instanceof ClientPortal portal) application.activate(portal);
                ClientPortal window = application.active();
                if (window != null && window.document() == shell) shell.input().pressedInside(window, event.button());
            });
        }
        if (down == 0) {
            deliver(client, event);
            return;
        }
        if (button && !event.state()) down--;
        // Held: a drag of the application's own may be leaving this window, for another of its windows or another's
        Placed at = placed;
        float[] there = new float[2];
        if (at == null || !at.out(event.x(), event.y(), there)) return;
        shell.execute(() -> {
            application.carry(shell, there[0], there[1], button && !event.state());
            ClientPortal under = application.portalAt(shell, there[0], there[1]);
            if (under != null && under != slot) {
                Vector2f moved = under.toApplication(there[0], there[1]);
                deliver(under.client(), new CgSystemInput.Mouse.Event(Math.round(moved.x), Math.round(moved.y),
                        event.dx(), event.dy(), event.button(), event.state(), event.wheelDelta(), event.millis()));
            } else {
                deliver(client, event);
            }
        });
    }

    private void deliver(@Nullable ClientRoot on, CgSystemInput.Mouse.Event event) {
        if (on != null) application.aim(on);
        application.mouse(event);
    }

    @Override
    public void pointerLeft(CgPointerSource source) {
        application.mouse(new CgSystemInput.Mouse.Event(NOWHERE, NOWHERE, 0, 0, -1, false, 0f,
                System.currentTimeMillis()));
    }

    @Override
    public void cancel(CgPointerSource source) {
        down = 0;
        application.execute(() -> application.document().input().cancelPointer());
    }

    @Override
    @Nullable
    public CgCursorService.Image cursor() {
        return application.cursorImage();
    }
}
