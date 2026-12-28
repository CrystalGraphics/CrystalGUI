package com.crystalgui.style;

import dev.vfyjxf.taffy.style.TaffyPosition;
import com.crystalgui.ui.box.Box;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.text.OverflowWrap;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.property.visual.Overflow;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UISlot;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Where an element's unsaid properties start, by which values it takes. */
public class CssDefaultsTest {

    private final UIDocument document = new UIDocument();

    private UIElement add(UIElement to, String... classes) {
        UIElement made = new UIElement();
        for (String each : classes) made.addClass(each);
        to.append(made);
        return made;
    }

    private void styled(String css) {
        document.styles().addStylesheet(StyleSheet.parse(css));
        document.update(100, 100);
    }

    private void builtIns() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
    }

    private static float shrink(UIElement element) {
        return element.getStyle().computed().get(LayoutProperties.FLEX_SHRINK);
    }

    private static FlexDirection direction(UIElement element) {
        return element.getStyle().computed().get(LayoutProperties.FLEX_DIRECTION);
    }

    @Test
    public void everythingStartsOnToday() {
        UIElement plain = add(document);
        styled("");
        assertEquals(0f, shrink(plain), 0f);
        assertEquals(FlexDirection.COLUMN, direction(plain));
    }

    @Test
    public void visibleBesideAScrollingAxisIsAutoOnTheWebAlone() {
        UIElement today = add(document, "row");
        UIElement page = add(document);
        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIElement web = add(page, "row");
        styled(".row { overflow-x: hidden; }");
        assertEquals(Overflow.VISIBLE, today.getStyle().computed().get(StylePropertyRegistry.OVERFLOW_Y));
        assertEquals(Overflow.AUTO, web.getStyle().computed().get(StylePropertyRegistry.OVERFLOW_Y));
    }

    /** Chromium's keyword sizes are of 13px where the family is {@code monospace} alone, in an app on the web's values. */
    @Test
    public void aKeywordSizeInMonospaceAloneIsOfThirteenOnTheWeb() {
        UIElement today = add(document, "code");
        UIElement page = add(document);
        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIElement unsized = add(page, "code"), serif = add(unsized, "serif"), sized = add(unsized, "sized");
        UIElement twice = add(page, "twice"), large = add(page, "large");
        styled(".code { font-family: monospace; } .serif { font-family: serif; } .sized { font-size: 16px; }"
                + ".twice { font-family: monospace, monospace; } .large { font: xx-large monospace; }");
        assertEquals(16f, size(today), 0f);
        assertEquals(13f, size(unsized), 0f);
        assertEquals(16f, size(serif), 0f);
        assertEquals(16f, size(sized), 0f);
        assertEquals(16f, size(twice), 0f);
        assertEquals(26f, size(large), 0f);
    }

    private static float size(UIElement element) {
        return element.getStyle().getGeneralGroup().fontSize();
    }

    /** A widget's parts take the web's values in every app, but text in them starts as the app's does. */
    @Test
    public void anInheritedPropertyStartsAsTheAppsDoes() {
        ScrollerView today = new ScrollerView(), web = new ScrollerView();
        document.append(today);
        UIElement page = add(document);
        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        page.append(web);
        builtIns();
        styled(".none { width: 1px; }");
        UIElement part = today.shadowChildren().get(0), webPart = web.shadowChildren().get(0);
        assertTrue(part.getStyle().webDefaults());
        assertEquals(-1, (int) part.getStyle().computed().get(StylePropertyRegistry.COLOR));
        // The built-in root rule makes text white in a web app too
        assertEquals(-1, (int) webPart.getStyle().computed().get(StylePropertyRegistry.COLOR));
    }

    @Test
    public void aSetReachesWhatIsInside() {
        UIElement page = add(document);
        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIElement inside = add(add(page));
        UIElement outside = add(document);
        styled("");
        assertEquals(1f, shrink(inside), 0f);
        assertEquals(FlexDirection.ROW, direction(inside));
        assertEquals(TaffyDisplay.BLOCK, inside.getStyle().computed().get(LayoutProperties.DISPLAY));
        assertEquals(FlexDirection.ROW, inside.getStyle().getLayoutGroup().getValueSave(LayoutProperties.FLEX_DIRECTION));
        assertEquals(FlexDirection.COLUMN, direction(outside));
    }

    @Test
    public void aWrittenInitialIsEachElementsOwn() {
        UIElement today = add(document, "same");
        UIElement page = add(document);
        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIElement web = add(page, "same");
        styled(".same { flex-shrink: initial; flex-direction: initial; }");
        assertEquals(0f, shrink(today), 0f);
        assertEquals(1f, shrink(web), 0f);
        assertEquals(FlexDirection.COLUMN, direction(today));
        assertEquals(FlexDirection.ROW, direction(web));
    }

    @Test
    public void aWrittenValueThatIsTodaysInitialStays() {
        UIElement page = add(document);
        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIElement web = add(page, "held");
        styled(".held { flex-shrink: 0; flex-direction: column; }");
        assertEquals(0f, shrink(web), 0f);
        assertEquals(FlexDirection.COLUMN, direction(web));
    }

    @Test
    public void noLonghandDroppedAtItsInitialStartsElsewhere() {
        for (StyleProperty<?> property : StylePropertyRegistry.all()) {
            if (property.isResetElided()) assertFalse(property.name, CssDefaults.differs(property));
        }
    }

    @Test
    public void todaysInitialWrittenOnAWebElementStaysForEveryPropertyThatDiffers() {
        UIElement page = add(document);
        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        List<StyleProperty<?>> differing = new ArrayList<>();
        StringBuilder css = new StringBuilder();
        for (StyleProperty<?> property : StylePropertyRegistry.all()) {
            if (!CssDefaults.differs(property)) continue;
            differing.add(property);
            css.append('.').append(property.name).append(" { ").append(property.name).append(": ")
                    .append(written(property)).append("; }\n");
        }
        List<UIElement> said = new ArrayList<>();
        for (StyleProperty<?> property : differing) said.add(add(page, property.name));
        styled(css.toString());

        assertTrue(differing.size() >= 8);
        for (int i = 0; i < differing.size(); i++) {
            StyleProperty<?> property = differing.get(i);
            assertEquals(property.name, property.initialValue, said.get(i).getStyle().computed().get(property));
        }
    }

    private static <T> String written(StyleProperty<T> property) {
        return property.write(property.initialValue);
    }

    @Test
    public void aWidgetsPartsTakeItsSetOnlyWhereTheBuiltInStylesAre() {
        ScrollerView widget = new ScrollerView();
        document.append(widget);
        styled("");
        assertFalse("nothing here writes their values", widget.verticalScroller().getStyle().webDefaults());

        builtIns();
        document.update(100, 100);
        assertTrue(widget.verticalScroller().getStyle().webDefaults());

        document.styles().removeStylesheet(StyleSheet.DEFAULT);
        document.update(100, 100);
        assertFalse(widget.verticalScroller().getStyle().webDefaults());
    }

    @Test
    public void aWidgetsSetStaysWithTheNameItsSheetIsWrittenFor() {
        builtIns();
        ScrollerView same = new ScrollerView() {};
        ScrollerView renamed = new ScrollerView(Name.of("mymod", "list")) {};
        ScrollerView nested = new ScrollerView();
        UIElement host = add(document);
        host.attachShadow().append(nested);
        document.append(same);
        document.append(renamed);
        styled("");
        assertTrue(same.verticalScroller().getStyle().webDefaults());
        assertFalse(renamed.verticalScroller().getStyle().webDefaults());
        assertFalse("only its host's ::part() reaches it", nested.verticalScroller().getStyle().webDefaults());
    }

    @Test
    public void aWidgetsSetIsForItsPartsAndNotForTheWidgetOrWhatAnAppPutsInIt() {
        builtIns();
        UIElement widget = new UIElement() {
            @Override
            public Name webDefaultsFor() {
                return name();
            }
        };
        document.append(widget);
        UIElement part = new UIElement();
        UISlot slot = new UISlot();
        widget.attachShadow().append(part);
        part.append(slot);
        UIElement content = add(widget);
        styled("");
        assertEquals("the widget is what an app put there", 0f, shrink(widget), 0f);
        assertEquals(1f, shrink(part), 0f);
        assertEquals(1f, shrink(slot), 0f);
        assertEquals(0f, shrink(content), 0f);
    }

    @Test
    public void aWidgetShrinksInAWebAppsRowAndNotInTodays() {
        builtIns();
        ScrollerView today = new ScrollerView(), web = new ScrollerView();
        today.addClass("wide");
        web.addClass("wide");
        UIElement first = add(document, "row"), second = add(document, "row");
        second.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        first.append(today);
        second.append(web);
        styled(".row { display: flex; flex-direction: row; width: 100px; } .wide { width: 200px; }");
        assertEquals(200f, today.box().width(), 0f);
        assertEquals(100f, web.box().width(), 0f);
    }

    @Test
    public void whatSomethingElseOpenedTakesItsOpenersSet() {
        UIElement page = add(document);
        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIElement button = add(page);
        UIElement popup = add(document);
        UIElement row = add(popup);
        styled("");
        assertEquals(0f, shrink(row), 0f);

        popup.setOpener(button);
        document.update(100, 100);
        assertEquals(1f, shrink(popup), 0f);
        assertEquals(1f, shrink(row), 0f);

        popup.setOpener(null);
        document.update(100, 100);
        assertEquals(0f, shrink(row), 0f);
    }

    @Test
    public void anInheritedValueNothingSetIsTheElementsOwnStart() {
        UIElement today = add(document);
        UIElement web = add(today);
        web.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        styled("");
        assertEquals(OverflowWrap.NORMAL, web.getStyle().computed().get(StylePropertyRegistry.OVERFLOW_WRAP));
        assertEquals(OverflowWrap.NORMAL, web.getStyle().getSettled(StylePropertyRegistry.OVERFLOW_WRAP));
    }

    @Test
    public void changingTheSetRestylesWhatIsInside() {
        UIElement page = add(document);
        UIElement inside = add(add(page), "same");
        styled(".same { flex-direction: initial; }");
        assertEquals(FlexDirection.COLUMN, direction(inside));

        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        document.update(100, 100);
        assertEquals(1f, shrink(inside), 0f);
        assertEquals(FlexDirection.ROW, direction(inside));

        page.set(Attribute.CSS_DEFAULTS, CssDefaults.INHERITED);
        document.update(100, 100);
        assertEquals(0f, shrink(inside), 0f);
        assertEquals(FlexDirection.COLUMN, direction(inside));
    }

    @Test
    public void aStaticBoxTakesNoInsetsAndHoldsNoAbsoluteOne() {
        UIElement page = add(document);
        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIElement held = add(page, "held");
        UIElement middle = add(held, "middle");
        UIElement pinned = add(middle, "pinned");
        styled(".held { position: relative; width: 200px; height: 200px; } .middle { margin-left: 30px; top: 9px; width: 50px; height: 50px; }"
                + ".pinned { position: absolute; left: 10px; top: 10px; width: 5px; height: 5px; }");
        document.update(400f, 400f);
        assertEquals(0f, Box.originIn(middle.box(), held.box()).y, 0.01f);
        assertEquals(10f, Box.originIn(pinned.box(), held.box()).x, 0.01f);

        middle.addClass("positioned");
        document.styles().addStylesheet(StyleSheet.parse(".positioned { position: relative; }"));
        document.update(400f, 400f);
        assertEquals(40f, Box.originIn(pinned.box(), held.box()).x, 0.01f);
        assertEquals(19f, Box.originIn(pinned.box(), held.box()).y, 0.01f);
    }

    @Test
    public void anEscapedBoxScrollsWithItsHolderAndKeepsItsOwnPlaceOnAnAutoAxis() {
        UIElement page = add(document);
        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIElement held = add(page, "held");
        add(held, "tall");
        UIElement middle = add(held, "middle");
        UIElement pinned = add(middle, "pinned");
        styled(".held { position: relative; width: 200px; height: 100px; overflow: scroll; } .tall { height: 40px; }"
                + ".middle { margin-left: 30px; height: 300px; } .pinned { position: absolute; left: 10px; width: 5px; height: 5px; }");
        document.update(400f, 400f);
        assertEquals(10f, Box.originIn(pinned.box(), held.box()).x, 0.01f);
        assertEquals(40f, Box.originIn(pinned.box(), held.box()).y, 0.01f);

        held.scrollTo(0f, 15f);
        document.update(400f, 400f);
        assertEquals(25f, Box.originIn(pinned.box(), held.box()).y, 0.01f);
    }

    @Test
    public void relativeFromJavaIsNotStatic() {
        UIElement page = add(document);
        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIElement moved = add(page, "moved");
        moved.getStyle().getLayoutGroup().positionType(TaffyPosition.RELATIVE).top(7f);
        styled(".moved { width: 10px; height: 10px; }");
        document.update(400f, 400f);
        assertEquals(7f, Box.originIn(moved.box(), page.box()).y, 0.01f);
    }

    @Test
    public void lhIsTheElementsOwnLineAndTheParentsInLineHeight() {
        UIElement page = add(document, "page");
        UIElement child = add(page, "child");
        styled(".page { font-size: 40px; line-height: 2; } .child { font-size: 10px; height: 1lh; }");
        document.update(400f, 400f);
        assertEquals(20f, child.box().height(), 0.01f);

        document.styles().addStylesheet(StyleSheet.parse(".child { line-height: 3; }"));
        document.update(400f, 400f);
        assertEquals(30f, child.box().height(), 0.01f);

        document.styles().addStylesheet(StyleSheet.parse(".child { line-height: 0.5lh; }"));
        document.update(400f, 400f);
        assertEquals(40f, child.box().height(), 0.01f);
    }

    @Test
    public void orderDoesNothingInABlockOnTheWebsSet() {
        UIElement page = add(document, "page");
        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIElement first = add(page, "first");
        UIElement second = add(page, "second");
        styled(".first { order: 2; height: 20px; } .second { height: 30px; }");
        document.update(400f, 400f);
        assertEquals(20f, Box.originIn(second.box(), page.box()).y, 0.01f);

        document.styles().addStylesheet(StyleSheet.parse(".page { display: flex; flex-direction: column; }"));
        document.update(400f, 400f);
        assertEquals(30f, Box.originIn(first.box(), page.box()).y, 0.01f);
    }

    @Test
    public void anEscapedBoxTakesItsStaticPositionFromItsParentsLayout() {
        UIElement page = add(document, "page");
        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIElement row = add(page, "row");
        UIElement pinned = add(row, "pinned");
        UIElement block = add(page, "block");
        add(block, "above");
        UIElement after = add(block, "after");
        styled(".page { position: relative; height: 300px; } .row { display: flex; justify-content: space-around; width: 200px; height: 40px; }"
                + ".pinned { position: absolute; top: 100px; width: 50px; height: 10px; }"
                + ".above { height: 25px; } .after { position: absolute; width: 5px; height: 5px; }");
        document.update(400f, 400f);
        assertEquals(75f, Box.originIn(pinned.box(), page.box()).x, 0.01f);
        assertEquals(100f, Box.originIn(pinned.box(), page.box()).y, 0.01f);
        assertEquals(65f, Box.originIn(after.box(), page.box()).y, 0.01f);

        document.styles().addStylesheet(StyleSheet.parse(".row { justify-content: flex-end; }"));
        document.update(400f, 400f);
        assertEquals(150f, Box.originIn(pinned.box(), page.box()).x, 0.01f);
    }
}
