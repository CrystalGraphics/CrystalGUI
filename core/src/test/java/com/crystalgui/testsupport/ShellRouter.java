package com.crystalgui.testsupport;

import com.crystalgraphics.input.CgInputRouter;
import com.crystalgraphics.input.CgInputSurface;
import com.crystalgraphics.input.CgPick;
import com.crystalgraphics.input.CgPointerSource;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.screen.HitRegions;
import com.crystalgui.ui.dom.UIDocument;

/**
 * A document with applications shown in it, driven as the screen drives it: through an input router, picking from its
 * hit regions.
 *
 * <pre>{@code
 * private ShellRouter shell;
 * @Override protected void pointer(CgSystemInput.Mouse.Event event) {
 *     if (shell == null) shell = new ShellRouter(document);
 *     shell.pointer(event);
 * }
 * }</pre>
 */
public final class ShellRouter {

    private static final int NOWHERE = -1_000_000;

    private final CgInputRouter router = new CgInputRouter();

    public ShellRouter(UIDocument document) {
        router.layer(0, new CgInputSurface() {
            @Override
            public void pick(float x, float y, CgPick out) {
                HitRegions.capture(document, true).pick(x, y, out);
                if (!out.found()) out.here();   // its bare background is its own too
            }

            @Override
            public void pointer(CgSystemInput.Mouse.Event event, CgPointerSource source) {
                document.input().consumeMouseEvent(event);
            }

            @Override
            public void pointerLeft(CgPointerSource source) {
                document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(NOWHERE, NOWHERE, 0, 0, -1, false, 0f,
                        -1L));
            }
        });
    }

    public boolean pointer(CgSystemInput.Mouse.Event event) {
        return router.pointer(CgPointerSource.MOUSE, event);
    }

    /** Whether a surface holds a press. */
    public boolean holds() {
        return router.holds(CgPointerSource.MOUSE);
    }
}
