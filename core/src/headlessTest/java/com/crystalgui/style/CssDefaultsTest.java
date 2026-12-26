package com.crystalgui.style;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.text.OverflowWrap;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.Attribute;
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
    public void aWidgetsSetIsForItsPartsAndNotForWhatAnAppPutsInIt() {
        UIElement widget = new UIElement() {
            @Override
            public CssDefaults widgetDefaults() {
                return CssDefaults.WEB;
            }
        };
        document.append(widget);
        UIElement part = new UIElement();
        UISlot slot = new UISlot();
        widget.attachShadow().append(part);
        part.append(slot);
        UIElement content = add(widget);
        styled("");
        assertEquals(1f, shrink(widget), 0f);
        assertEquals(1f, shrink(part), 0f);
        assertEquals(1f, shrink(slot), 0f);
        assertEquals(0f, shrink(content), 0f);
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
}
