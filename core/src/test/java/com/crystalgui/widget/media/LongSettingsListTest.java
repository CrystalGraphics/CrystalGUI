package com.crystalgui.widget.media;

import static org.junit.Assert.assertTrue;

import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.scroll.ScrollerView;
import org.junit.Test;

public class LongSettingsListTest extends UiDocumentTestBase {

    /* A video's languages: more rows than the menu shows, scrolled with the wheel */
    @Test
    public void theWheelScrollsIt() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        ScrollerView list = new ScrollerView();
        list.addClass("media-settings-list");
        for (int i = 0; i < 20; i++) {
            UIElement row = new UIElement();
            row.layout(l -> l.width(200).height(30).flexShrink(0));
            list.append(row);
        }
        document.append(list);
        for (int i = 0; i < 2; i++) document.frame(0.02f, 800, 600);

        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(50, 50, 0, 0, -1, false, 1f, -1L));
        document.frame(0.02f, 800, 600);

        // Where it is gliding to: the glide itself runs on the wall clock
        assertTrue("height " + list.box().height() + ", aiming at " + list.getTargetScrollTop(), list.getTargetScrollTop() > 0);
    }
}
