package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.ScrollControls;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** {@code ::scroll-marker}, {@code ::scroll-button()} and {@code scroll-target-group}. */
public class CarouselTest extends UiDocumentTestBase {

    private UIElement view;

    /** Three 100px slides across a 100px view. */
    private void build(String css) {
        document.styles().addStylesheet(StyleSheet.parse(".view { width: 100px; height: 40px; flex-direction: row;"
                + " overflow: hidden; scroll-behavior: auto; scroll-marker-group: after; }"
                + " .slide { width: 100px; height: 40px; } .slide::scroll-marker { content: \"o\"; width: 10px; height: 10px; }"
                + " .slide::scroll-marker:target-current { width: 20px; }"
                + " .view::scroll-button(right) { content: \">\"; width: 10px; height: 10px; }"
                + " .view::scroll-button(left) { content: \"<\"; width: 10px; height: 10px; }"
                + " .view::scroll-button(*):disabled { width: 4px; } .view::scroll-marker-group { display: flex; } " + css));
        view = new UIElement().addClass("view");
        for (int i = 0; i < 3; i++) view.append(new UIElement().addClass("slide"));
        document.append(view);
        for (int i = 0; i < 3; i++) frame();
    }

    private List<UIElement> markers() {
        return view.scrollControls().after().get(0).composedChildren();
    }

    private UIElement button(int index) {
        return view.scrollControls().before().get(index);
    }

    private void key(int code) {
        for (boolean down : new boolean[] {true, false}) {
            document.input().consumeKeyboardEvent(
                    new CgSystemInput.Keyboard.Event('\0', code, down, false, System.currentTimeMillis()));
        }
        frame();
    }

    private void press(UIElement element) {
        Box box = element.box();
        float x = box.worldX() + 2f, y = box.worldY() + 2f;
        press(x, y);
        release(x, y);
        for (int i = 0; i < 3; i++) frame();
    }

    @Test
    public void aMarkerForEachSlideBesideTheView() {
        build("");
        assertEquals(3, markers().size());
        assertEquals(40f, view.scrollControls().after().get(0).box().worldY() - view.box().worldY(), 0.5f);
        assertEquals(20f, markers().get(0).box().width(), 0.5f);
        assertEquals(10f, markers().get(1).box().width(), 0.5f);
    }

    @Test
    public void markersCanBeNumbered() {
        build(".view { counter-reset: slide; } .slide { counter-increment: slide; }"
                + " .slide::scroll-marker { content: counter(slide); }");
        assertEquals("2", ((UIText) markers().get(1)).getText());
    }

    @Test
    public void pressingAMarkerScrollsToItsSlide() {
        build("");
        press(markers().get(2));
        assertEquals(200f, view.scrollLeft(), 0.5f);
        assertTrue(markers().get(2).isTargetCurrent());
        assertTrue(markers().get(0).isTargetBefore());
        assertEquals(20f, markers().get(2).box().width(), 0.5f);
        assertEquals(10f, markers().get(0).box().width(), 0.5f);
    }

    @Test
    public void aButtonPagesAndIsDisabledAtTheEnd() {
        build("");
        UIElement left = button(0), right = button(1);
        assertFalse(left.isEnabled());
        assertEquals(4f, left.box().width(), 0.5f);
        press(right);
        assertEquals(85f, view.scrollLeft(), 0.5f);
        assertTrue(left.isEnabled());
    }

    @Test
    public void tabReachesTheControlsAndSpacePresses() {
        build("");
        view.scrollTo(100f, 0f);
        for (int i = 0; i < 3; i++) frame();
        document.focus().requestFocus(button(1));
        key(CgKeyCodes.KEY_TAB);
        assertEquals(markers().get(1), document.focus().focused());      // the group's one stop: the current marker
        key(CgKeyCodes.KEY_LEFT);
        assertEquals(markers().get(0), document.focus().focused());
        key(CgKeyCodes.KEY_SPACE);
        for (int i = 0; i < 3; i++) frame();
        assertEquals(0f, view.scrollLeft(), 0.5f);
    }

    @Test
    public void theArrowsMoveThroughTheMarkers() {
        build("");
        document.focus().requestFocus(markers().get(0));
        key(CgKeyCodes.KEY_END);
        assertEquals(200f, view.scrollLeft(), 0.5f);
        assertTrue(markers().get(2).isTargetCurrent());
        key(CgKeyCodes.KEY_RIGHT);
        assertEquals(markers().get(0), document.focus().focused());
        assertEquals(0f, view.scrollLeft(), 0.5f);
    }

    @Test
    public void prevAndNextAreTheWaysTheContentRuns() {
        build(".view::scroll-button(up) { content: \"^\"; width: 10px; height: 10px; }"
                + " .view::scroll-button(next) { height: 30px; } .view::scroll-button(prev) { height: 25px; }");
        UIElement up = button(0), left = button(1), right = button(2);
        assertEquals(10f, up.box().height(), 0.5f);
        assertEquals(25f, left.box().height(), 0.5f);
        assertEquals(30f, right.box().height(), 0.5f);
    }

    @Test
    public void aLaterNoneForEveryButtonRemovesThem() {
        build(".view::scroll-button(*) { content: none; }");
        assertTrue(view.scrollControls().before().isEmpty());
    }

    @Test
    public void aLaterNoneForOneSideRemovesThatButton() {
        build(".view::scroll-button(*) { content: \"x\"; width: 10px; height: 10px; }"
                + " .view::scroll-button(left) { content: none; }");
        List<UIElement> buttons = view.scrollControls().before();
        assertEquals(3, buttons.size());
    }

    @Test
    public void takingTheStyleAwayTakesTheControls() {
        build("");
        view.addClass("plain");
        document.styles().addStylesheet(StyleSheet.parse(".plain { scroll-marker-group: none; }"
                + " .plain::scroll-button(right) { content: none; } .plain::scroll-button(left) { content: none; }"));
        for (int i = 0; i < 3; i++) frame();
        assertEquals(null, view.scrollControls());
    }

    @Test
    public void linksFollowTheSection() {
        document.styles().addStylesheet(StyleSheet.parse(".contents { scroll-target-group: auto; width: 100px; }"
                + " .view { width: 100px; height: 40px; overflow: hidden; scroll-behavior: auto; flex-direction: column; }"
                + " .section { width: 100px; height: 40px; } .link { width: 40px; height: 10px; }"));
        UIElement contents = new UIElement().addClass("contents");
        view = new UIElement().addClass("view");
        for (int i = 0; i < 3; i++) {
            UIElement link = new UIElement().addClass("link");
            link.set(Attribute.HREF, "#s" + i);
            contents.append(link);
            UIElement section = new UIElement().addClass("section");
            section.setId("s" + i);
            view.append(section);
        }
        document.append(contents);
        document.append(view);
        for (int i = 0; i < 3; i++) frame();
        view.scrollTo(0f, 40f);
        for (int i = 0; i < 3; i++) frame();
        assertTrue(contents.composedChildren().get(1).isTargetCurrent());
        press(contents.composedChildren().get(2));
        assertEquals(80f, view.scrollTop(), 0.5f);
    }
}
