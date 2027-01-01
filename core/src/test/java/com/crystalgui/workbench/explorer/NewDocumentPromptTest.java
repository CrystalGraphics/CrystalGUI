package com.crystalgui.workbench.explorer;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.document.NewDocumentKind;
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class NewDocumentPromptTest extends UiDocumentTestBase {

    /** One highlight, which travels from the chosen kind to the next. */
    @Test
    public void theSelectionSlidesBetweenKinds() {
        UiThemeManager.getInstance().installInto(document.styles());
        UIElement from = new UIElement().layout(l -> l.width(400).height(300));
        document.append(from);
        frame();
        NewDocumentKind kind = NewDocumentKind.of("test:type", "Type")
                .variant("class", "Class", null, target -> "")
                .variant("record", "Record", null, target -> "");
        NewDocumentPrompt.ask(from, kind, (name, variant) -> { });
        frame();
        frame();
        passTime(1f);
        frame();
        Box row = document.querySelector("." + NewDocumentPrompt.ROW_CLASS).box();
        float first = selection().worldY(), step = row.height();
        assertEquals("on the first kind", row.worldY(), first, 0.5f);
        assertEquals(row.width(), selection().width(), 0.5f);

        document.input().consumeKeyboardEvent(
                new CgSystemInput.Keyboard.Event((char) 0, CgKeyCodes.KEY_DOWN, true, false, 3L));
        frame();
        passTime(0.05f);
        frame();
        float between = selection().worldY();
        passTime(1f);
        frame();
        assertEquals("a row down", first + step, selection().worldY(), 0.5f);
        assertTrue("part way at " + between, between > first + 1f && between < first + step - 1f);
    }

    private Box selection() {
        return document.querySelector("." + NewDocumentPrompt.SELECTION_CLASS).box();
    }
}
