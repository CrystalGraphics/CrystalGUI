package com.crystalgui.world;

import com.crystalgraphics.input.CgInputRouter;
import com.crystalgraphics.input.CgInputSurface;
import com.crystalgraphics.input.CgPick;
import com.crystalgraphics.input.CgPointerSource;
import com.crystalgraphics.input.CgSurfaceMapping;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.viewport.InputSlot;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

/** A document on a panel in the world, showing another surface inside it, as a wall's window shows an application. */
public class DocumentPanelInputTest extends UiDocumentTestBase {

    private static final class Slot extends UIElement implements InputSlot {
        final List<String> heard = new ArrayList<>();
        private final CgInputSurface inner = new CgInputSurface() {
            @Override
            public void pick(float x, float y, CgPick out) {
                out.here();
            }

            @Override
            public void pointer(CgSystemInput.Mouse.Event event, CgPointerSource source) {
                if (event.button() >= 0) heard.add((event.state() ? "press " : "release ") + event.x() + "," + event.y());
            }
        };

        @Override
        public CgInputSurface inner() {
            return inner;
        }

        @Override
        public CgSurfaceMapping mapping(Box box) {
            float left = box.worldX(), top = box.worldY();
            return new CgSurfaceMapping() {
                @Override
                public boolean in(float x, float y, float[] out) {
                    out[0] = x - left;
                    out[1] = y - top;
                    return true;
                }

                @Override
                public boolean out(float x, float y, float[] out) {
                    out[0] = x + left;
                    out[1] = y + top;
                    return true;
                }
            };
        }
    }

    @Test
    public void aClickReachesWhatTheDocumentShows() {
        UIDocument panel = new UIDocument();
        panel.styles().setZoom(1f, 1f);
        Slot slot = new Slot();
        slot.layout(l -> l.width(100).height(80).marginLeft(30).marginTop(20));
        panel.append(slot);
        CgDocumentContent content = new CgDocumentContent(panel, 400);
        panel.update(400, 300);

        CgInputRouter router = new CgInputRouter();
        router.layer(0, content.input());
        for (boolean down : new boolean[] {true, false}) {
            router.pointer(CgPointerSource.MOUSE, new CgSystemInput.Mouse.Event(50, 40, 0, 0,
                    CgMouseCodes.LEFT_BUTTON, down, 0f, 0L));
        }
        assertEquals(List.of("press 20,20", "release 20,20"), slot.heard);
        content.close();
    }
}
