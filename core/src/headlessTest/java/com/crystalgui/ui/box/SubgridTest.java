package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.headless.ColumnBoxes;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** What a recorded page can't show of a subgrid: changes to it, and when it stops being one. LayoutConformanceTest has the pages. */
public class SubgridTest {

    private static final String SHOP = """
            * { display: flex; flex-shrink: 0; border-width: 0; padding: 0; }
            .shop { display: grid; width: 200px; grid-template-columns: 100px 100px; grid-template-rows: auto auto; }
            .offer { display: grid; grid-row: span 2; grid-template-rows: subgrid; }
            .name { height: 10px; }
            .tall { height: 30px; }
            .price { height: 8px; }
            """;

    private final UIDocument document = new UIDocument();

    {
        ColumnBoxes.install(document);
    }
    private final UIElement shop = element("shop");
    private final UIElement first = element("offer"), second = element("offer");

    private static UIElement element(String type) {
        UIElement element = new UIElement();
        element.addClass(type);
        return element;
    }

    private void open(String css) {
        document.styles().addStylesheet(StyleSheet.parse(SHOP + css));
        for (UIElement offer : new UIElement[]{first, second}) {
            offer.append(element("name"));
            offer.append(element("price"));
            shop.append(offer);
        }
        document.append(shop);
        document.update(400f, 400f);
    }

    private static float priceY(UIElement offer) {
        return offer.children().get(1).box().y();
    }

    private void prices(float a, float b) {
        document.update(400f, 400f);
        assertEquals("the first price", a, priceY(first), 0f);
        assertEquals("the second price", b, priceY(second), 0f);
    }

    @Test
    public void oneOffersNameMovesTheOthersPrice() {
        open("");
        prices(10, 10);
        UIElement name = first.children().get(0);
        name.addClass("tall");
        prices(30, 30);
        name.removeClass("tall");
        prices(10, 10);
        second.remove(second.children().get(0));
        document.update(400f, 400f);
        assertEquals("the price alone takes the first row", 0f, second.children().get(0).box().y(), 0f);
    }

    @Test
    public void theParentsTracksAndGapReachIt() {
        open(".wide { grid-template-rows: 50px auto; } .gap { row-gap: 6px; }");
        shop.addClass("wide");
        prices(50, 50);
        shop.addClass("gap");
        prices(56, 56);
        shop.removeClass("wide");
        prices(16, 16);
    }

    @Test
    public void leavingTheGridGivesItItsOwnRows() {
        open(".out { position: absolute; } .contained { container-type: inline-size; } .plain { grid-template-rows: none; }");
        first.children().get(0).addClass("tall");
        prices(30, 30);
        second.addClass("out");
        prices(30, 10);
        second.removeClass("out");
        prices(30, 30);
        // 38 pixels of height for rows of 10 and 8: each stretches by 10
        for (String how : new String[]{"contained", "plain"}) {
            second.addClass(how);
            prices(30, 20);
            second.removeClass(how);
            prices(30, 30);
        }
    }

    @Test
    public void aSubgridInASubgridSharesTheSameRows() {
        open(".inner { display: grid; grid-area: 1 / 2 / span 2; grid-template-rows: subgrid; }");
        UIElement inner = element("inner"), name = element("name"), price = element("price");
        name.addClass("tall");
        inner.append(name);
        inner.append(price);
        first.append(inner);
        prices(30, 30);
        assertEquals(30f, price.box().y(), 0f);
    }
}
