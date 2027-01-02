package com.crystalgui.screen;

import java.util.function.Consumer;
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
    private final boolean bare;
    private final Consumer<Boolean> focused;

    /**
     * @param open    whether the desktop takes input at all
     * @param front   whether it is the screen in front, so even its bare background is its own
     * @param bare    whether its bare background is its own even with no backdrop layer, as on a wall
     * @param focused hears a press arrive here, and one go elsewhere
     */
    ShellSurface(Supplier<CgUiViewport> viewport, BooleanSupplier open, BooleanSupplier front, boolean bare,
                 Consumer<Boolean> focused) {
        this.viewport = viewport;
        this.open = open;
        this.front = front;
        this.bare = bare;
        this.focused = focused;
    }

    @Override
    public String describe() {
        return "desktop";
    }

    @Override
    public void pick(float x, float y, CgPick out) {
        CgUiViewport shell = viewport.get();
        if (shell == null || !open.getAsBoolean()) return;
        HitRegions frozen = shell.readout(DesktopContent.HIT_REGIONS);
        if (frozen != null) frozen.pick(x, y, out);
        if (bare && !out.found()) out.here();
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
        focused.accept(held);
    }

    @Override
    public boolean key(CgSystemInput.Keyboard.Event event) {
        CgUiViewport shell = viewport.get();
        return shell != null && shell.consumeKeyboardEvent(event);
    }

    @Override
    public boolean takesKeys() {
        return open.getAsBoolean() && front.getAsBoolean();
    }

    @Override
    public boolean textInputArea(float[] out) {
        CgUiViewport shell = viewport.get();
        float[] area = shell == null ? null : shell.readout(CgUiViewport.TEXT_INPUT_AREA);
        if (area == null) return false;
        System.arraycopy(area, 0, out, 0, 4);
        return true;
    }

    @Override
    public boolean composition(String text, int caret) {
        CgUiViewport shell = viewport.get();
        return shell != null && shell.consumeComposition(text, caret);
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

            @Override
            public String describe() {
                return "";
            }
        };
    }
}
