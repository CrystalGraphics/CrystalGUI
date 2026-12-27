package com.crystalgui.ui.box;

import com.crystalgui.style.sheet.StyleSheet;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

import dev.vfyjxf.taffy.style.FlexDirection;

/** Every spelling of a gap reaches the layout. */
public class GapShorthandTest extends UiDocumentTestBase {

    @Test
    public void everyGapSpellingSpacesARow() {
        assertEquals("gap", 40f, secondChildX(g -> g.gapAll(10f)), 0.01f);
        assertEquals("column-gap", 40f, secondChildX(g -> g.gapColumn(10f)), 0.01f);
    }

    /** As CSS, {@code gap} is its two longhands, so what is written later wins. */
    @Test
    public void aLaterDeclarationWins() {
        document.styles().addStylesheet(StyleSheet.parse("#later { column-gap: 2px; gap: 10px; }"
                + " #earlier { gap: 2px; column-gap: 10px; }"));
        for (String id : new String[]{"later", "earlier"}) {
            UIElement row = row(g -> { });
            row.setId(id);
            document.update(W, H);
            assertEquals(id, 40f, row.children().get(1).box().x(), 0.01f);
        }
    }

    /** A withdrawn gap is withdrawn. */
    @Test
    public void aGapIsWithdrawnWhenItStopsBeingSet() {
        UIElement row = row(g -> g.gapColumn(10f));
        document.update(W, H);
        assertEquals(40f, row.children().get(1).box().x(), 0.01f);

        row.getStyle().getLayoutGroup().gapColumn(0f);
        document.update(W, H);
        assertEquals("the gap outlived the value that set it",
                30f, row.children().get(1).box().x(), 0.01f);
    }

    private float secondChildX(java.util.function.Consumer<com.crystalgui.style.LayoutGroup> gap) {
        UIElement row = row(gap);
        document.update(W, H);
        return row.children().get(1).box().x();
    }

    private UIElement row(java.util.function.Consumer<com.crystalgui.style.LayoutGroup> gap) {
        UIElement row = new UIElement().layout(l -> {
            l.width(300).height(50).flexDirection(FlexDirection.ROW);
            gap.accept(l);
        });
        row.append(new UIElement().layout(l -> l.width(30).height(20)));
        row.append(new UIElement().layout(l -> l.width(30).height(20)));
        document.append(row);
        return row;
    }
}
