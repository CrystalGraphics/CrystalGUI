package com.crystalgui.ui.box;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class BoxBesideFloatTest extends UiDocumentTestBase {

    @Test
    public void aBoxInALineStartsBesideAFloatAtEitherSide() {
        document.styles().addStylesheet(StyleSheet.parse(".block { display: block; width: 300px; } "
                + ".float { float: left; width: 50px; height: 40px; } .right { float: right; } "
                + ".item { display: inline-block; width: 20px; height: 10px; }"));
        UIElement block = new UIElement();
        block.addClass("block");
        UIElement floated = new UIElement();
        floated.addClass("float");
        UIElement item = new UIElement();
        item.addClass("item");
        block.append(floated);
        block.append(item);
        document.append(block);
        document.update(W, H);
        assertEquals(50f, item.box().x(), 0.5f);
        UIText text = new UIText("word");
        block.append(text);
        document.update(W, H);
        assertEquals(70f, text.box().x(), 0.5f);
        block.remove(text);

        floated.addClass("right");
        document.update(W, H);
        assertEquals(0f, item.box().x(), 0.5f);
        assertEquals(250f, floated.box().x(), 0.5f);
    }
}
