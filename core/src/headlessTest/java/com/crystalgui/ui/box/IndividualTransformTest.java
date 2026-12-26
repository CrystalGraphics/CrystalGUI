package com.crystalgui.ui.box;

import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code translate}, {@code rotate} and {@code scale} move what is drawn and hit, composed with {@code transform}. */
public class IndividualTransformTest {

    @Test
    public void theyMoveTheBoxAndWhatIsHit() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".c { width: 20px; height: 20px; translate: 100px 0px; scale: 2; }"));
        UIElement card = new UIElement().addClass("c");
        document.append(card);
        document.update(300f, 300f);
        // scaled about its centre (10,10), then moved: it covers x 90..130
        assertSame(card.box(), document.boxes().hitTest(95f, 10f));
        assertSame(card.box(), document.boxes().hitTest(128f, 10f));
        assertNotSame(card.box(), document.boxes().hitTest(10f, 10f));
    }
}
