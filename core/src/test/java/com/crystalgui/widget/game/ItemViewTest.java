package com.crystalgui.widget.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Test;

import com.crystalgraphics.mc.item.CgIngredient;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.core.property.Property;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** An item view shows an ingredient's alternatives in turn, follows what it is bound to, and a slot's role is a class. */
public class ItemViewTest extends UiDocumentTestBase {

    private static final CgItemStack APPLE = CgItemStack.of("minecraft:apple", 1);
    private static final CgItemStack BREAD = CgItemStack.of("minecraft:bread", 3);
    private static final CgItemStack CAKE = CgItemStack.of("minecraft:cake", 1);

    private long now;

    @After
    public void clock() {
        ItemView.clock = System::nanoTime;
    }

    @Test
    public void alternativesCycleOnTheSheetsPeriodEveryViewInStep() {
        document.styles().addStylesheet(StyleSheet.parse("itemview { width: 16px; height: 16px; cycle-period: 2; }"));
        ItemView.clock = () -> now;
        ItemView a = new ItemView(CgIngredient.of(APPLE, BREAD, CAKE));
        ItemView b = new ItemView(CgIngredient.of(APPLE, BREAD, CAKE));
        document.append(a);
        document.append(b);
        frame();
        assertEquals(APPLE, a.shown());
        now = 2_100_000_000L;              // past one period of 2 s
        frame();
        assertEquals(BREAD, a.shown());
        assertEquals("in step", a.shown(), b.shown());
        now = 4_100_000_000L;
        frame();
        assertEquals(CAKE, a.shown());
    }

    @Test
    public void aBoundViewFollowsItsPropertyAndIsBlankWhenEmpty() {
        Property<CgItemStack> held = Property.of(CgItemStack.EMPTY);
        ItemView view = new ItemView();
        view.bind(held);
        document.append(view);
        frame();
        assertTrue(view.isBlank());
        held.set(BREAD);
        frame();
        assertEquals(BREAD, view.shown());
        assertFalse(view.isBlank());
    }

    @Test
    public void aSlotsRoleIsItsClass() {
        ItemSlot slot = new ItemSlot(APPLE);
        document.append(slot);
        frame();
        assertTrue(slot.hasClass("plain"));
        slot.role().set(SlotRole.OUTPUT);
        frame();
        assertTrue(slot.hasClass("output"));
        assertFalse(slot.hasClass("plain"));
    }

    @Test
    public void anAmountPastAStackIsAbbreviated() {
        assertEquals("999", ItemView.abbreviate(999));
        assertEquals("12.5k", ItemView.abbreviate(12_500));
        assertEquals("3M", ItemView.abbreviate(3_000_000));
        assertEquals("250k", ItemView.abbreviate(250_000));
        assertEquals("25%", ItemView.percent(0.25f));
        assertEquals("2.5%", ItemView.percent(0.025f));
    }
}
