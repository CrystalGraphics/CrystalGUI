package com.crystalgui.widget.layout;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;
import org.junit.Test;

import com.crystalgui.testsupport.ColumnBoxes;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;

/**
 * A side rail keeps its header and footer in view and scrolls the tabs between them, so it never outgrows the view:
 * what the Game Gallery's sidebar spilled past its window at 150 % for want of.
 */
public class TabViewRailTest extends UiDocumentTestBase {

    @Test
    public void aSideRailScrollsItsTabsBetweenAPinnedHeaderAndFooter() {
        ColumnBoxes.remove(document);
        withDefaultStyles();
        TabView tabs = new TabView().setTabSide(TabView.TabSide.LEFT);
        tabs.layout(l -> l.width(300).height(200));
        tabs.strip().layout(l -> l.width(100));
        tabs.header().append(new UIElement().layout(l -> l.width(100).height(30)));
        tabs.addHeading("Group");
        for (int i = 0; i < 20; i++) tabs.addTab("Tab " + i).layout(l -> l.width(100).height(24));
        UIElement foot = new UIElement().layout(l -> l.width(100).height(30));
        tabs.footer().append(foot);
        UIElement root = new UIElement().layout(l -> l.width(300).height(200));
        root.append(tabs);
        document.append(root);
        frame();

        Box strip = tabs.strip().box(), rail = tabs.rail().box(), footer = foot.box();
        assertEquals("the rail fits the view", 200f, strip.height(), 0.5f);
        assertTrue("its tabs scroll", rail.maxScrollTop() > 0f);
        float footerBottom = footer.worldY() + footer.height();
        assertTrue("the footer is in view, ends at " + footerBottom, footerBottom <= strip.worldY() + strip.height() + 0.5f);
    }

    @Test
    public void headingsDoNotShiftWhereATabIsInserted() {
        TabView tabs = new TabView().setTabSide(TabView.TabSide.LEFT);
        Tab a = tabs.addTab("A");
        tabs.addHeading("Group");
        Tab b = tabs.addTab("B");
        Tab between = tabs.addTabAt("Between", 1);
        assertEquals(List.of(a, between, b), tabs.getTabs());
        int railA = tabs.rail().children().indexOf(a), railBetween = tabs.rail().children().indexOf(between);
        int railB = tabs.rail().children().indexOf(b);
        assertTrue("in the rail as in the list", railA < railBetween && railBetween < railB);
    }
}
