package com.crystalgui.ui.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** A {@link TransferProvider} takes what is dropped on it as it takes what is pasted. */
public class TransferProviderDropTest extends UiDocumentTestBase {

    private final List<String> taken = new ArrayList<>();

    private UIElement box(float width) {
        return new UIElement().layout(l -> l.width(width).height(100));
    }

    @Test
    public void theInnermostProviderOfTheTypeTakesTheDropAndShowsItWhileOver() {
        UIElement outer = box(200);
        UIElement inner = box(100);
        outer.append(inner);
        document.append(outer);
        TransferProvider.of(String.class, "Outer", text -> taken.add("outer " + text)).on(outer);
        TransferProvider.of(String.class, "Inner", text -> taken.add("inner " + text)).on(inner);
        frame();

        ForeignDrag in = document.input().foreignDrag();
        in.move(TransferData.values("wolf"), 20, 20);
        assertTrue(inner.hasState(TransferProvider.DROP_STATE));
        assertTrue(in.drop(20, 20));
        assertEquals(List.of("inner wolf"), taken);
        assertFalse(inner.hasState(TransferProvider.DROP_STATE));
    }

    @Test
    public void aTypeItCannotTakeIsRefused() {
        UIElement field = box(100);
        document.append(field);
        TransferProvider.of(Integer.class, "Count", n -> taken.add("" + n)).on(field);
        frame();

        ForeignDrag in = document.input().foreignDrag();
        in.move(TransferData.values("wolf"), 20, 20);
        assertFalse(field.hasState(TransferProvider.DROP_STATE));
        assertFalse(in.drop(20, 20));
        assertTrue(taken.isEmpty());
    }

    @Test
    public void leavingClearsTheState() {
        UIElement field = box(100);
        document.append(field);
        TransferProvider.of(String.class, "Text", taken::add).on(field);
        frame();

        ForeignDrag in = document.input().foreignDrag();
        in.move(TransferData.values("wolf"), 20, 20);
        in.leave();
        assertFalse(field.hasState(TransferProvider.DROP_STATE));
    }
}
