package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;

import org.junit.Test;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** What a border property refuses is refused under its logical name too, and colours in the web's forms only. */
public class BorderValueRefusalTest extends UiDocumentTestBase {

    private static int taken(String declaration) {
        StyleSheet sheet = StyleSheet.parse(".a { " + declaration + "; }");
        return sheet.getRules().isEmpty() ? 0 : (int) sheet.getRules().get(0).declarations().stream()
                .filter(each -> each.value().compute() != null).count();
    }

    /** The comma form of a colour takes one kind of number, and no fifth value. */
    @Test
    public void badColourFormsAreRefused() {
        for (String bad : new String[] {"border-inline-start-color: rgb(10%, 20, 30%)", "color: hsla(1,2,3,4,5)"}) {
            assertEquals(bad, 0, taken(bad));
        }
        for (String good : new String[] {"border-inline-start-color: rgb(10, 20, 30)", "color: rgb(10% 20 30%)",
                "border-block-end-width: thick", "border-block-end-width: 2em"}) {
            assertEquals(good, true, taken(good) > 0);
        }
    }

    /** The alias itself says no, as its longhand does: what the web audit and {@code @supports} ask. */
    @Test
    public void anAliasRefusesWhatItsLonghandDoes() {
        Shorthand width = Shorthands.byName("border-block-end-width");
        assertEquals(false, width.expand(new ArrayList<>(), "-3px", false));
        assertEquals(true, width.expand(new ArrayList<>(), "3px", false));
    }

    /** An alias still takes the units its longhand reads another way. */
    @Test
    public void aliasesStillTakeViewportUnits() {
        document.styles().addStylesheet(StyleSheet.parse(".a { inline-size: 50vw; height: 4px; }"));
        UIElement a = new UIElement().addClass("a");
        document.append(a);
        document.update(400, 300);
        assertEquals(200f, a.box().width(), 0.5f);
    }
}
