package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.OverscrollBehavior;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import dev.vfyjxf.taffy.style.AlignContent;
import dev.vfyjxf.taffy.style.AlignItems;
import dev.vfyjxf.taffy.style.FlexWrap;
import dev.vfyjxf.taffy.style.TaffyDisplay;

/** The other ways CSS writes small values, each reaching the computed style or the layout. */
public class SmallValueFormsTest extends UiDocumentTestBase {

    private UIElement shown;
    private StyleSheet sheet;

    private UIElement styled(String css) {
        if (shown != null) {
            document.remove(shown);
            document.styles().removeStylesheet(sheet);
        }
        sheet = StyleSheet.parse(".a { " + css + " }");
        document.styles().addStylesheet(sheet);
        shown = new UIElement().addClass("a");
        document.append(shown);
        document.update(400, 300);
        return shown;
    }

    private <T> void computes(String css, StyleProperty<T> property, T expected) {
        assertEquals(css, expected, styled(css).computedStyle().get(property));
    }

    @Test
    public void alignmentWords() {
        computes("align-items: self-end;", LayoutProperties.ALIGN_ITEMS, AlignItems.SELF_END);
        computes("justify-self: self-start;", LayoutProperties.JUSTIFY_SELF, AlignItems.SELF_START);
        computes("align-self: safe center;", LayoutProperties.ALIGN_SELF, AlignItems.SAFE_CENTER);
        computes("align-items: last baseline;", LayoutProperties.ALIGN_ITEMS, AlignItems.LAST_BASELINE);
        computes("flex-wrap: balance wrap-reverse;", LayoutProperties.FLEX_WRAP, FlexWrap.WRAP_REVERSE_BALANCE);
        computes("flex-flow: row wrap balance;", LayoutProperties.FLEX_WRAP, FlexWrap.BALANCE);
        computes("flex-line-count: 0;", LayoutProperties.FLEX_LINE_COUNT, 1);
        computes("justify-content: right;", LayoutProperties.JUSTIFY_CONTENT, AlignContent.RIGHT);
        computes("justify-content: flow-end;", LayoutProperties.JUSTIFY_CONTENT, AlignContent.FLEX_END);
        computes("place-content: last baseline unsafe center;", LayoutProperties.ALIGN_CONTENT, AlignContent.END);
        computes("place-content: last baseline unsafe center;", LayoutProperties.JUSTIFY_CONTENT, AlignContent.CENTER);
    }

    @Test
    public void numbers() {
        computes("opacity: 40%;", StylePropertyRegistry.OPACITY, 0.4f);
        computes("opacity: 0.5; opacity: 10px;", StylePropertyRegistry.OPACITY, 0.5f);
        computes("zoom: 150%;", StylePropertyRegistry.ZOOM, 1.5f);
        assertEquals(50f, styled("width: 100px; aspect-ratio: 16 / 8;").box().height(), 0.5f);
        assertEquals(50f, styled("width: 100px; aspect-ratio: auto 2;").box().height(), 0.5f);
    }

    @Test
    public void lineHeightAsALengthOrAPercentage() {
        // A height in pixels is kept negative, so a multiplier stays apart from it
        computes("font-size: 20px; line-height: 30px;", StylePropertyRegistry.LINE_HEIGHT, -30f);
        computes("font-size: 40px; line-height: 30px;", StylePropertyRegistry.LINE_HEIGHT, -30f);
        computes("font-size: 20px; line-height: 150%;", StylePropertyRegistry.LINE_HEIGHT, -30f);
        computes("font-size: 20px; line-height: 2em;", StylePropertyRegistry.LINE_HEIGHT, -40f);
        computes("line-height: 2; line-height: -1;", StylePropertyRegistry.LINE_HEIGHT, 2f);
    }

    @Test
    public void flexInEitherOrder() {
        computes("flex: 40px 3 2;", LayoutProperties.FLEX_GROW, 3f);
        computes("flex: 40px 3 2;", LayoutProperties.FLEX_SHRINK, 2f);
        computes("flex: auto 4;", LayoutProperties.FLEX_GROW, 4f);
    }

    /** What CSS refuses is refused whole, leaving the declaration before it. */
    @Test
    public void whatCssRefuses() {
        computes("align-items: center; align-items: left;", LayoutProperties.ALIGN_ITEMS, AlignItems.CENTER);
        computes("justify-content: center; justify-content: baseline;", LayoutProperties.JUSTIFY_CONTENT, AlignContent.CENTER);
        computes("align-self: center; align-self: safe auto;", LayoutProperties.ALIGN_SELF, AlignItems.CENTER);
        computes("justify-items: legacy right;", LayoutProperties.JUSTIFY_ITEMS, AlignItems.LEGACY_RIGHT);
        computes("align-content: center; place-content: left start;", LayoutProperties.ALIGN_CONTENT, AlignContent.CENTER);
        assertEquals(0f, styled("position: relative; left: min-content; width: 10px; height: 10px;").box().x(), 0.5f);
        computes("flex: 1 2 0;", LayoutProperties.FLEX_SHRINK, 2f);
    }

    @Test
    public void gridRowsAreStringsAndTracksTakeEm() {
        computes("grid-auto-rows: 2em; font-size: 10px;", LayoutProperties.GRID_AUTO_ROWS,
                styled("grid-auto-rows: 20px;").computedStyle().get(LayoutProperties.GRID_AUTO_ROWS));
        computes("grid-auto-rows: 20px; grid-auto-rows: -4px;", LayoutProperties.GRID_AUTO_ROWS,
                styled("grid-auto-rows: 20px;").computedStyle().get(LayoutProperties.GRID_AUTO_ROWS));
        computes("grid-template-areas: \"a\"; grid-template-areas: none \"b\";", LayoutProperties.GRID_TEMPLATE_AREAS,
                styled("grid-template-areas: \"a\";").computedStyle().get(LayoutProperties.GRID_TEMPLATE_AREAS));
    }

    @Test
    public void lineNamesBesideAreaRows() {
        String shorthand = "grid-template: [top] \"a\" 10px [mid] [low] \"b\" [end] / [] 20px;";
        computes(shorthand, LayoutProperties.GRID_TEMPLATE_ROWS,
                styled("grid-template-rows: [top] 10px [mid low] auto [end];").computedStyle().get(LayoutProperties.GRID_TEMPLATE_ROWS));
        computes(shorthand, LayoutProperties.GRID_TEMPLATE_COLUMNS,
                styled("grid-template-columns: 20px;").computedStyle().get(LayoutProperties.GRID_TEMPLATE_COLUMNS));
        computes("grid-template-areas: \"z\"; grid-template: \"a\" 10px 10px;", LayoutProperties.GRID_TEMPLATE_AREAS,
                styled("grid-template-areas: \"z\";").computedStyle().get(LayoutProperties.GRID_TEMPLATE_AREAS));
    }

    @Test
    public void theRestOfThePlaceShorthands() {
        computes("place-content: baseline;", LayoutProperties.JUSTIFY_CONTENT, AlignContent.START);
        computes("place-items: stretch legacy left;", LayoutProperties.JUSTIFY_ITEMS, AlignItems.LEGACY_LEFT);
        computes("align-items: safe normal;", LayoutProperties.ALIGN_ITEMS, AlignItems.STRETCH);
    }

    @Test
    public void partsInTheWrongPlace() {
        computes("transform-origin: 3px 4px; transform-origin: top 1px;", StylePropertyRegistry.TRANSFORM_ORIGIN_X,
                styled("transform-origin: 3px 4px;").computedStyle().get(StylePropertyRegistry.TRANSFORM_ORIGIN_X));
        computes("border-image-slice: 5; border-image-slice: 1 fill 2;", StylePropertyRegistry.BORDER_IMAGE_SLICE,
                styled("border-image-slice: 5;").computedStyle().get(StylePropertyRegistry.BORDER_IMAGE_SLICE));
        computes("gap: 4px; gap: 1px 2px 3px;", LayoutProperties.ROW_GAP,
                styled("gap: 4px;").computedStyle().get(LayoutProperties.ROW_GAP));
        computes("grid-row: 2; grid-row: 2 span first / last;", LayoutProperties.GRID_ROW,
                styled("grid-row: 2;").computedStyle().get(LayoutProperties.GRID_ROW));
    }

    @Test
    public void flowRootAndTheZAxis() {
        computes("display: flow-root;", LayoutProperties.DISPLAY, TaffyDisplay.BLOCK);
        computes("rotate: z 90deg;", StylePropertyRegistry.ROTATE,
                styled("rotate: 90deg;").computedStyle().get(StylePropertyRegistry.ROTATE));
    }

    @Test
    public void trackListsAsCssWritesThem() {
        computes("grid-template-columns: [] 150px [] 1fr [];", LayoutProperties.GRID_TEMPLATE_COLUMNS,
                styled("grid-template-columns: 150px 1fr;").computedStyle().get(LayoutProperties.GRID_TEMPLATE_COLUMNS));
        computes("grid-template-columns: 20px; grid-template-columns: -10px;", LayoutProperties.GRID_TEMPLATE_COLUMNS,
                styled("grid-template-columns: 20px;").computedStyle().get(LayoutProperties.GRID_TEMPLATE_COLUMNS));
    }

    @Test
    public void eachDirectionOfOverscroll() {
        computes("overscroll-behavior: contain chain;", StylePropertyRegistry.OVERSCROLL_BEHAVIOR_X, OverscrollBehavior.CONTAIN);
        computes("overscroll-behavior: contain chain;", StylePropertyRegistry.OVERSCROLL_BEHAVIOR_Y, OverscrollBehavior.AUTO);
        computes("overscroll-behavior-block: none;", StylePropertyRegistry.OVERSCROLL_BEHAVIOR_Y, OverscrollBehavior.NONE);
    }
}
