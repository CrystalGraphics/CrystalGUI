package com.crystalgui.widget.text;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code align-items: baseline} lines up letters, not boxes. */
public class TextBaselineTest extends UiDocumentTestBase {

    @Test
    public void aSmallTextIsPushedDownToABigOnesBaseline() {
        document.styles().addStylesheet(StyleSheet.parse(".row { flex-direction: row; align-items: baseline; }"
                + " #big { font-size: 40px; } #small { font-size: 20px; }"));
        UIElement row = new UIElement().addClass("row");
        UIText big = new UIText("Aa");
        big.setId("big");
        UIText small = new UIText("ag");
        small.setId("small");
        row.append(big);
        row.append(small);
        document.append(row);
        frame();
        float shift = small.box().y() - big.box().y();
        float bigAscent = big.baseline(0f), smallAscent = small.baseline(0f);
        assertTrue("baselines meet: " + shift, Math.abs(shift - (bigAscent - smallAscent)) < 1.5f && shift > 5f);
    }
}
