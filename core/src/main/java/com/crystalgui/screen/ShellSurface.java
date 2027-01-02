package com.crystalgui.screen;

import com.crystalgraphics.input.CgInputSurface;
import com.crystalgraphics.input.CgPick;
import com.crystalgraphics.input.CgPointerSource;
import com.crystalgraphics.input.CgSurfaceMapping;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.viewport.CgUiViewport;

import javax.annotation.Nullable;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/*
 * The desktop's document as a surface of the input router: what is at a point comes from the last frame's hit regions,
 * and an application shown in it is a surface inside it. Its backdrop is the bare desktop, a layer of its own behind
 * the world, so a panel behind an open desktop can still be reached.
 */
final class ShellSurface implements CgInputSurface {

    private static final int NOWHERE = -1_000_000;

    private final Supplier<CgUiViewport> viewport;
    private final BooleanSupplier open, front;
    private final Runnable blurred;

    /**
     * @param open    whether the desktop takes input at all
     * @param front   whether it is the screen in front, so even its bare background is its own
     * @param blurred a press went elsewhere after one here
     */
    ShellSurface(Supplier<CgUiViewport> viewport, BooleanSupplier open, BooleanSupplier front, Runnable blurred) {
        this.viewport = viewport;
        this.open = open;
        this.front = front;
        this.blurred = blurred;
    }

    @Override
    public void pick(float x, float y, CgPick out) {
        CgUiViewport shell = viewport.get();
        if (shell == null || !open.getAsBoolean()) return;
        HitRegions frozen = shell.readout(DesktopContent.HIT_REGIONS);
        if (frozen != null) frozen.pick(x, y, out);
    }

    @Override
    public void pointer(CgSystemInput.Mouse.Event event, CgPointerSource source) {
        CgUiViewport shell = viewport.get();
        if (shell != null) shell.consumeMouseEvent(event);
    }

    @Override
    public void pointerLeft(CgPointerSource source) {
        pointer(new CgSystemInput.Mouse.Event(NOWHERE, NOWHERE, 0, 0, -1, false, 0f, -1L), source);
    }

    @Override
    public void cancel(CgPointerSource source) {
        CgUiViewport shell = viewport.get();
        if (shell != null) shell.execute(() -> shell.document().input().cancelPointer());
    }

    @Override
    public void focus(boolean held) {
        if (!held) blurred.run();
    }

    /** The bare desktop: this surface's, only while it is in front and nothing further forward took the point. */
    CgInputSurface backdrop() {
        return new CgInputSurface() {
            @Override
            public void pick(float x, float y, CgPick out) {
                if (viewport.get() != null && open.getAsBoolean() && front.getAsBoolean()) {
                    out.child(ShellSurface.this, CgSurfaceMapping.SAME);
                }
            }

            @Override
            public boolean focusable() {
                return false;
            }
        };
    }
}
