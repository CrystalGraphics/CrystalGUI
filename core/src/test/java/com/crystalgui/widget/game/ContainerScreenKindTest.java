package com.crystalgui.widget.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.serialization.format.CgJsonOps;
import com.crystalgui.screen.ContainerView;
import com.crystalgui.template.UiTemplate;
import com.crystalgui.template.UiTemplates;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.net.mirror.UIElementMirror;
import com.google.gson.JsonElement;

/**
 * A container screen built in the UI Builder: its document survives its own encoding, names every slot of its menu,
 * and over a preview of that menu each slot shows the slot it names.
 */
public class ContainerScreenKindTest extends UiDocumentTestBase {

    private static final String FURNACE = "crystalgui:screens/furnace";

    @Test
    public void theFurnaceDocumentRoundTrips() {
        UIElementMirror<JsonElement> mirror = new UIElementMirror<>(CgJsonOps.INSTANCE, UIElementMirror.Keys.DOCUMENT);
        JsonElement once = mirror.describe(UiTemplates.load(FURNACE).inflate());
        JsonElement twice = mirror.describe(mirror.decode(once));
        assertEquals(once.toString(), twice.toString());
    }

    @Test
    public void itNamesEveryFurnaceSlotOnce() {
        List<Integer> named = new ArrayList<>();
        for (ItemSlot s : slots(UiTemplates.load(FURNACE).inflate())) named.add(s.slot().get());
        List<Integer> expected = new ArrayList<>();
        for (int i = 0; i < 39; i++) expected.add(i);   // input, fuel, result, then the player's 27 and 9
        assertEquals(expected, named);
    }

    @Test
    public void overAPreviewEachSlotShowsTheSlotItNames() {
        UiTemplate template = UiTemplates.load(FURNACE);
        UIElement panel = template.inflate();
        document.append(panel);
        ContainerSlots.of(ContainerView.preview("minecraft:furnace")).panel(panel).bind(panel);
        frame();
        List<ItemSlot> slots = slots(panel);
        assertEquals(CgItemStack.of("minecraft:raw_iron", 8), slots.get(0).shown());
        assertEquals(CgItemStack.of("minecraft:coal", 16), slots.get(1).shown());
        assertEquals(CgItemStack.of("minecraft:iron_ingot", 3), slots.get(2).shown());
        assertEquals(CgItemStack.of("minecraft:cobblestone", 64), slots.get(3).shown());
        assertTrue("an empty sample slot shows nothing", slots.get(4).isBlank());
    }

    private static List<ItemSlot> slots(UIElement root) {
        List<ItemSlot> out = new ArrayList<>();
        for (UIElement e : root.querySelectorAll("*")) {
            if (e instanceof ItemSlot s) out.add(s);
        }
        out.sort((a, b) -> Integer.compare(a.slot().get(), b.slot().get()));
        return out;
    }
}
