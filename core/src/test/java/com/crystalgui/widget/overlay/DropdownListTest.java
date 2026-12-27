package com.crystalgui.widget.overlay;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.testsupport.UiDocumentTestBase;

import com.crystalgui.widget.scroll.ScrollerView;

import java.util.List;
import java.util.stream.Collectors;
import org.junit.Test;

/** The list a dropdown opens: under it and as wide, on the chosen option, in groups. */
public class DropdownListTest extends UiDocumentTestBase {

    private Dropdown open(Dropdown dropdown, float width) {
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
        document.append(dropdown);
        dropdown.layout(l -> l.width(width));
        frame();
        dropdown.getMenu().showFor(dropdown, dropdown);
        for (int i = 0; i < 4; i++) frame();
        return dropdown;
    }

    @Test
    public void itIsAtLeastAsWideAsTheDropdown() {
        Dropdown dropdown = open(new Dropdown().addOptions("A", "B").select(0), 260f);
        assertEquals(260f, dropdown.getMenu().box().width(), 0.5f);
    }

    @Test
    public void aLongListIsCappedAndOpensOnTheChosenOption() {
        Dropdown dropdown = new Dropdown();
        for (int i = 0; i < 60; i++) dropdown.addOption("Option " + i);
        open(dropdown.select(50), 200f);
        Menu menu = dropdown.getMenu();
        assertTrue("capped: " + menu.box().height(), menu.box().height() <= 320f);
        MenuItem chosen = menu.getItems().get(50);
        assertSame("the arrow keys go on from it", chosen, document.focus().focused());
        assertTrue("the rows are in what scrolls, so its bar shows", scrolls(menu.itemsContainer()));
        float top = chosen.box().worldY() - menu.box().worldY();
        assertTrue("in view: " + top, top >= 0f && top + chosen.box().height() <= menu.box().height());
    }

    @Test
    public void aGroupIsNoOptionAndSurvivesItsOptionsBeingSetAgain() {
        Dropdown dropdown = new Dropdown().addOptions("Dark", "Light").addHeading("Custom").addOptions("Harbour").addSeparator().addOption("Neon");
        assertEquals(4, dropdown.getOptionCount());
        assertEquals(List.of("option", "option", "separator", "heading", "option", "separator", "option"), parts(dropdown));
        Dropdown.OPTIONS.set(dropdown, List.of("Dark", "Light", "Fjord", "Neon"));
        assertEquals(List.of("option", "option", "separator", "heading", "option", "separator", "option"), parts(dropdown));
        dropdown.clearOptions();
        assertEquals(List.of(), parts(dropdown));
    }

    private static boolean scrolls(UIElement inside) {
        for (UIElement at = inside; at != null; at = at.composedParent()) if (at instanceof ScrollerView view) return view.scrollTop() > 0f;
        return false;
    }

    private static List<String> parts(Dropdown dropdown) {
        return dropdown.getMenu().children().stream().map((UIElement e) -> e.get(Attribute.PART)).collect(Collectors.toList());
    }
}
