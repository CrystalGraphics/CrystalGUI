package com.crystalgui.app.inspector;

import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UIElementRegistry;

/** The inspector laid out in a window's client box: its tree takes the space, so its rows are drawn. */
public class InspectorLayoutTest {

    @Test
    public void itsTreeFillsTheWindow() {
        UIElementRegistry.bootstrap();
        UIDocument document = new UIDocument();
        UIElement client = new UIElement().layout(l -> l.width(500).height(380));
        InspectorView view = new InspectorView(null);
        client.append(view);
        document.append(client);
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
        view.show(List.of());
        document.update(800, 600);
        document.update(800, 600);

        assertTrue("the tree has the window's height: " + view.tree.box().height(), view.tree.box().height() > 300);
        assertTrue("its row is drawn", !view.tree.visibleRows().isEmpty());
    }
}
