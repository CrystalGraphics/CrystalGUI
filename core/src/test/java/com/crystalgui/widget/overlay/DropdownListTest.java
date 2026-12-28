package com.crystalgui.widget.overlay;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.box.Box;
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

    /**
     * Following its dropdown out of the view that scrolled would leave it over whatever is there, so it closes. The second
     * round opens it while the first's scroll still glides, which closes nothing.
     */
    @Test
    public void itClosesWhenItsDropdownIsScrolledAway() {
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
        ScrollerView page = new ScrollerView();
        page.layout(l -> l.width(300).height(200));
        Dropdown dropdown = new Dropdown().addOptions("A", "B").select(0);
        page.append(new UIElement().layout(l -> l.width(100).height(60)));
        page.append(dropdown);
        page.append(new UIElement().layout(l -> l.width(100).height(900)));
        document.append(page);
        frame();
        for (int round = 0; round < 2; round++) {
            dropdown.getMenu().showFor(dropdown, dropdown);
            for (int i = 0; i < 4; i++) frame();
            assertTrue("it did not open, round " + round, dropdown.getMenu().isOpen());
            float before = page.getTargetScrollTop();
            Box list = dropdown.getMenu().box();
            wheel((list.worldX() + 10f), (list.worldY() + 10f), 1f);
            for (int i = 0; i < 6; i++) frame();
            assertEquals("the wheel over the list scrolled what is behind it", before, page.getTargetScrollTop(), 0f);
            assertTrue("the wheel over the list closed it", dropdown.getMenu().isOpen());
            page.setScroll(0f, 30f + round * 10f);
            for (int i = 0; i < 6; i++) frame();
            assertFalse("it stayed open, round " + round, dropdown.getMenu().isOpen());
        }
    }

    private static boolean scrolls(UIElement inside) {
        for (UIElement at = inside; at != null; at = at.composedParent()) if (at instanceof ScrollerView view) return view.scrollTop() > 0f;
        return false;
    }

    private static List<String> parts(Dropdown dropdown) {
        return dropdown.getMenu().children().stream().map((UIElement e) -> e.get(Attribute.PART)).collect(Collectors.toList());
    }
}
