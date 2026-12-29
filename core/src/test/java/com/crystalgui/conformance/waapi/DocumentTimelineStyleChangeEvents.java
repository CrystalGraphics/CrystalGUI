package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.DocumentTimeline;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

final class DocumentTimelineStyleChangeEvents extends WaapiPage {

    DocumentTimelineStyleChangeEvents() {
        super("web-animations/interfaces/DocumentTimeline/style-change-events.html");
        test("DocumentTimeline.currentTime does NOT trigger a style change event", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".a { transition: opacity 100s } .b { opacity: 0.5 }"));
            UIElement div = createDiv();
            div.addClass("a");
            frame(0);
            div.addClass("b");
            document.timeline().currentTime();
            assertEquals(1f, (float) div.computedStyle().get(StylePropertyRegistry.OPACITY), 0f);
            assertEquals(List.of(), div.getAnimations());
        });
        test("DocumentTimeline constructor does NOT trigger a style change event", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".a { transition: opacity 100s } .b { opacity: 0.5 }"));
            UIElement div = createDiv();
            div.addClass("a");
            frame(0);
            div.addClass("b");
            new DocumentTimeline();
            assertEquals(1f, (float) div.computedStyle().get(StylePropertyRegistry.OPACITY), 0f);
            assertEquals(List.of(), div.getAnimations());
        });
    }
}
