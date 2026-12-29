package com.crystalgui.conformance.waapi;

import com.crystalgui.style.property.StylePropertyRegistry;
import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/all-interpolates-same-as-explicit-property.html}. */
final class CssAllLikeNamed extends CssPage {

    CssAllLikeNamed() {
        super("css/css-transitions/all-interpolates-same-as-explicit-property.html",
                "");
        css("transition:all interpolates the same as transition:the-actual-property", () -> {
            UIElement one = addDiv("transition", "width 100s -50s linear allow-discrete", "width", "100px");
            styleOf(one, "width");
            style(one, "width", "200px");
            assertStyle(one, "width", "150px");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "width", "100px");
            styleOf(both, "width");
            style(both, "width", "200px");
            assertStyle(both, "width", "150px");
        });
        css("transition:all interpolates the same as transition:the-actual-property 1", () -> {
            UIElement one = addDiv("transition", "height 100s -50s linear allow-discrete", "height", "100px");
            styleOf(one, "height");
            style(one, "height", "200px");
            assertStyle(one, "height", "150px");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "height", "100px");
            styleOf(both, "height");
            style(both, "height", "200px");
            assertStyle(both, "height", "150px");
        });
        css("transition:all interpolates the same as transition:the-actual-property 2", () -> {
            UIElement one = addDiv("transition", "z-index 100s -50s linear allow-discrete", "z-index", "100");
            styleOf(one, "z-index");
            style(one, "z-index", "200");
            assertStyle(one, "z-index", "150");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "z-index", "100");
            styleOf(both, "z-index");
            style(both, "z-index", "200");
            assertStyle(both, "z-index", "150");
        });
        css("transition:all interpolates the same as transition:the-actual-property 3", () -> {
            UIElement one = addDiv("transition", "display 100s -50s linear allow-discrete", "display", "none");
            styleOf(one, "display");
            style(one, "display", "block");
            assertStyle(one, "display", "block");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "display", "none");
            styleOf(both, "display");
            style(both, "display", "block");
            assertStyle(both, "display", "block");
        });
        css("transition:all interpolates the same as transition:the-actual-property 4", () -> {
            UIElement one = addDiv("transition", "margin-left 100s -50s linear allow-discrete", "margin-left", "100px");
            styleOf(one, "margin-left");
            style(one, "margin-left", "200px");
            assertStyle(one, "margin-left", "150px");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "margin-left", "100px");
            styleOf(both, "margin-left");
            style(both, "margin-left", "200px");
            assertStyle(both, "margin-left", "150px");
        });
        css("transition:all interpolates the same as transition:the-actual-property 5", () -> {
            UIElement one = addDiv("transition", "font-kerning 100s -50s linear allow-discrete", "font-kerning", "normal");
            styleOf(one, "font-kerning");
            style(one, "font-kerning", "none");
            assertStyle(one, "font-kerning", "none");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "font-kerning", "normal");
            styleOf(both, "font-kerning");
            style(both, "font-kerning", "none");
            assertStyle(both, "font-kerning", "none");
        });
        css("transition:all interpolates the same as transition:the-actual-property 6", () -> {
            UIElement one = addDiv("transition", "font-optical-sizing 100s -50s linear allow-discrete", "font-optical-sizing", "none");
            styleOf(one, "font-optical-sizing");
            style(one, "font-optical-sizing", "auto");
            assertStyle(one, "font-optical-sizing", "auto");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "font-optical-sizing", "none");
            styleOf(both, "font-optical-sizing");
            style(both, "font-optical-sizing", "auto");
            assertStyle(both, "font-optical-sizing", "auto");
        });
        css("transition:all interpolates the same as transition:the-actual-property 7", () -> {
            UIElement one = addDiv("transition", "font-size 100s -50s linear allow-discrete", "font-size", "10px");
            styleOf(one, "font-size");
            style(one, "font-size", "12px");
            assertStyle(one, "font-size", "11px");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "font-size", "10px");
            styleOf(both, "font-size");
            style(both, "font-size", "12px");
            assertStyle(both, "font-size", "11px");
        });
        css("transition:all interpolates the same as transition:the-actual-property 8", () -> {
            UIElement one = addDiv("transition", "font-stretch 100s -50s linear allow-discrete", "font-stretch", "100%");
            styleOf(one, "font-stretch");
            style(one, "font-stretch", "150%");
            assertStyle(one, "font-stretch", "125%");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "font-stretch", "100%");
            styleOf(both, "font-stretch");
            style(both, "font-stretch", "150%");
            assertStyle(both, "font-stretch", "125%");
        });
        css("transition:all interpolates the same as transition:the-actual-property 9", () -> {
            UIElement one = addDiv("transition", "font-style 100s -50s linear allow-discrete", "font-style", "normal");
            styleOf(one, "font-style");
            style(one, "font-style", "oblique 10deg");
            assertStyle(one, "font-style", "oblique 5deg");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "font-style", "normal");
            styleOf(both, "font-style");
            style(both, "font-style", "oblique 10deg");
            assertStyle(both, "font-style", "oblique 5deg");
        });
        css("transition:all interpolates the same as transition:the-actual-property 10", () -> {
            UIElement one = addDiv("transition", "font-variant-ligatures 100s -50s linear allow-discrete", "font-variant-ligatures", "common-ligatures");
            styleOf(one, "font-variant-ligatures");
            style(one, "font-variant-ligatures", "none");
            assertStyle(one, "font-variant-ligatures", "none");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "font-variant-ligatures", "common-ligatures");
            styleOf(both, "font-variant-ligatures");
            style(both, "font-variant-ligatures", "none");
            assertStyle(both, "font-variant-ligatures", "none");
        });
        css("transition:all interpolates the same as transition:the-actual-property 11", () -> {
            UIElement one = addDiv("transition", "font-variant-caps 100s -50s linear allow-discrete", "font-variant-caps", "normal");
            styleOf(one, "font-variant-caps");
            style(one, "font-variant-caps", "small-caps");
            assertStyle(one, "font-variant-caps", "small-caps");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "font-variant-caps", "normal");
            styleOf(both, "font-variant-caps");
            style(both, "font-variant-caps", "small-caps");
            assertStyle(both, "font-variant-caps", "small-caps");
        });
        css("transition:all interpolates the same as transition:the-actual-property 12", () -> {
            UIElement one = addDiv("transition", "font-variant-east-asian 100s -50s linear allow-discrete", "font-variant-east-asian", "normal");
            styleOf(one, "font-variant-east-asian");
            style(one, "font-variant-east-asian", "ruby");
            assertStyle(one, "font-variant-east-asian", "ruby");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "font-variant-east-asian", "normal");
            styleOf(both, "font-variant-east-asian");
            style(both, "font-variant-east-asian", "ruby");
            assertStyle(both, "font-variant-east-asian", "ruby");
        });
        css("transition:all interpolates the same as transition:the-actual-property 13", () -> {
            UIElement one = addDiv("transition", "font-variant-numeric 100s -50s linear allow-discrete", "font-variant-numeric", "normal");
            styleOf(one, "font-variant-numeric");
            style(one, "font-variant-numeric", "slashed-zero");
            assertStyle(one, "font-variant-numeric", "slashed-zero");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "font-variant-numeric", "normal");
            styleOf(both, "font-variant-numeric");
            style(both, "font-variant-numeric", "slashed-zero");
            assertStyle(both, "font-variant-numeric", "slashed-zero");
        });
        css("transition:all interpolates the same as transition:the-actual-property 14", () -> {
            UIElement one = addDiv("transition", "font-weight 100s -50s linear allow-discrete", "font-weight", "400");
            styleOf(one, "font-weight");
            style(one, "font-weight", "600");
            assertStyle(one, "font-weight", "500");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "font-weight", "400");
            styleOf(both, "font-weight");
            style(both, "font-weight", "600");
            assertStyle(both, "font-weight", "500");
        });
        css("transition:all interpolates the same as transition:the-actual-property 15", () -> {
            UIElement one = addDiv("transition", "text-rendering 100s -50s linear allow-discrete", "text-rendering", "none");
            styleOf(one, "text-rendering");
            style(one, "text-rendering", "optimizespeed");
            assertStyle(one, "text-rendering", "optimizespeed");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "text-rendering", "none");
            styleOf(both, "text-rendering");
            style(both, "text-rendering", "optimizespeed");
            assertStyle(both, "text-rendering", "optimizespeed");
        });
        css("transition:all interpolates the same as transition:the-actual-property 16", () -> {
            UIElement one = addDiv("transition", "background-attachment 100s -50s linear allow-discrete", "background-attachment", "scroll");
            styleOf(one, "background-attachment");
            style(one, "background-attachment", "local");
            assertStyle(one, "background-attachment", "local");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "background-attachment", "scroll");
            styleOf(both, "background-attachment");
            style(both, "background-attachment", "local");
            assertStyle(both, "background-attachment", "local");
        });
        css("transition:all interpolates the same as transition:the-actual-property 17", () -> {
            UIElement one = addDiv("transition", "background-clip 100s -50s linear allow-discrete", "background-clip", "border-box");
            styleOf(one, "background-clip");
            style(one, "background-clip", "text");
            assertStyle(one, "background-clip", "text");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "background-clip", "border-box");
            styleOf(both, "background-clip");
            style(both, "background-clip", "text");
            assertStyle(both, "background-clip", "text");
        });
        css("transition:all interpolates the same as transition:the-actual-property 18", () -> {
            UIElement one = addDiv("transition", "background-image 100s -50s linear allow-discrete", "background-image", "auto");
            styleOf(one, "background-image");
            style(one, "background-image", "none");
            assertStyle(one, "background-image", "none");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "background-image", "auto");
            styleOf(both, "background-image");
            style(both, "background-image", "none");
            assertStyle(both, "background-image", "none");
        });
        css("transition:all interpolates the same as transition:the-actual-property 19", () -> {
            UIElement one = addDiv("transition", "background-origin 100s -50s linear allow-discrete", "background-origin", "border-box");
            styleOf(one, "background-origin");
            style(one, "background-origin", "padding-box");
            assertStyle(one, "background-origin", "padding-box");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "background-origin", "border-box");
            styleOf(both, "background-origin");
            style(both, "background-origin", "padding-box");
            assertStyle(both, "background-origin", "padding-box");
        });
        css("transition:all interpolates the same as transition:the-actual-property 20", () -> {
            UIElement one = addDiv("transition", "background-position-x 100s -50s linear allow-discrete", "background-position-x", "100px");
            styleOf(one, "background-position-x");
            style(one, "background-position-x", "200px");
            assertStyle(one, "background-position-x", "150px");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "background-position-x", "100px");
            styleOf(both, "background-position-x");
            style(both, "background-position-x", "200px");
            assertStyle(both, "background-position-x", "150px");
        });
        css("transition:all interpolates the same as transition:the-actual-property 21", () -> {
            UIElement one = addDiv("transition", "background-position-y 100s -50s linear allow-discrete", "background-position-y", "100px");
            styleOf(one, "background-position-y");
            style(one, "background-position-y", "200px");
            assertStyle(one, "background-position-y", "150px");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "background-position-y", "100px");
            styleOf(both, "background-position-y");
            style(both, "background-position-y", "200px");
            assertStyle(both, "background-position-y", "150px");
        });
        css("transition:all interpolates the same as transition:the-actual-property 22", () -> {
            UIElement one = addDiv("transition", "background-repeat 100s -50s linear allow-discrete", "background-repeat", "repeat-x");
            styleOf(one, "background-repeat");
            style(one, "background-repeat", "repeat-y");
            assertStyle(one, "background-repeat", "repeat-y");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "background-repeat", "repeat-x");
            styleOf(both, "background-repeat");
            style(both, "background-repeat", "repeat-y");
            assertStyle(both, "background-repeat", "repeat-y");
        });
        css("transition:all interpolates the same as transition:the-actual-property 23", () -> {
            UIElement one = addDiv("transition", "background-size 100s -50s linear allow-discrete", "background-size", "auto");
            styleOf(one, "background-size");
            style(one, "background-size", "cover");
            assertStyle(one, "background-size", "cover");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "background-size", "auto");
            styleOf(both, "background-size");
            style(both, "background-size", "cover");
            assertStyle(both, "background-size", "cover");
        });
        css("transition:all interpolates the same as transition:the-actual-property 24", () -> {
            UIElement one = addDiv("transition", "border-image-outset 100s -50s linear allow-discrete", "border-image-outset", "10px");
            styleOf(one, "border-image-outset");
            style(one, "border-image-outset", "20px");
            assertStyle(one, "border-image-outset", "15px");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "border-image-outset", "10px");
            styleOf(both, "border-image-outset");
            style(both, "border-image-outset", "20px");
            assertStyle(both, "border-image-outset", "15px");
        });
        css("transition:all interpolates the same as transition:the-actual-property 25", () -> {
            UIElement one = addDiv("transition", "border-image-repeat 100s -50s linear allow-discrete", "border-image-repeat", "stretch");
            styleOf(one, "border-image-repeat");
            style(one, "border-image-repeat", "repeat");
            assertStyle(one, "border-image-repeat", "repeat");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "border-image-repeat", "stretch");
            styleOf(both, "border-image-repeat");
            style(both, "border-image-repeat", "repeat");
            assertStyle(both, "border-image-repeat", "repeat");
        });
        css("transition:all interpolates the same as transition:the-actual-property 26", () -> {
            UIElement one = addDiv("transition", "border-image-slice 100s -50s linear allow-discrete", "border-image-slice", "100");
            styleOf(one, "border-image-slice");
            style(one, "border-image-slice", "200");
            assertStyle(one, "border-image-slice", "150");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "border-image-slice", "100");
            styleOf(both, "border-image-slice");
            style(both, "border-image-slice", "200");
            assertStyle(both, "border-image-slice", "150");
        });
        css("transition:all interpolates the same as transition:the-actual-property 27", () -> {
            UIElement one = addDiv("transition", "border-image-width 100s -50s linear allow-discrete", "border-image-width", "100px");
            styleOf(one, "border-image-width");
            style(one, "border-image-width", "200px");
            assertStyle(one, "border-image-width", "150px");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "border-image-width", "100px");
            styleOf(both, "border-image-width");
            style(both, "border-image-width", "200px");
            assertStyle(both, "border-image-width", "150px");
        });
        css("transition:all interpolates the same as transition:the-actual-property 28", () -> {
            UIElement one = addDiv("transition", "border-left-color 100s -50s linear allow-discrete", "border-left-color", "black");
            styleOf(one, "border-left-color");
            style(one, "border-left-color", "white");
            styleOf(one, "border-left-color");
            assertEquals(0xFF808080, one.getStyle().computed().argb(StylePropertyRegistry.BORDER_LEFT_COLOR));
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "border-left-color", "black");
            styleOf(both, "border-left-color");
            style(both, "border-left-color", "white");
            styleOf(both, "border-left-color");
            assertEquals(0xFF808080, both.getStyle().computed().argb(StylePropertyRegistry.BORDER_LEFT_COLOR));
        });
        css("transition:all interpolates the same as transition:the-actual-property 29", () -> {
            UIElement one = addDiv("transition", "counter-increment 100s -50s linear allow-discrete", "counter-increment", "example-counter 10");
            styleOf(one, "counter-increment");
            style(one, "counter-increment", "example-counter 20");
            assertStyle(one, "counter-increment", "example-counter 20");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "counter-increment", "example-counter 10");
            styleOf(both, "counter-increment");
            style(both, "counter-increment", "example-counter 20");
            assertStyle(both, "counter-increment", "example-counter 20");
        });
        css("transition:all interpolates the same as transition:the-actual-property 30", () -> {
            UIElement one = addDiv("transition", "vertical-align 100s -50s linear allow-discrete", "vertical-align", "10px");
            styleOf(one, "vertical-align");
            style(one, "vertical-align", "20px");
            assertStyle(one, "vertical-align", "15px");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "vertical-align", "10px");
            styleOf(both, "vertical-align");
            style(both, "vertical-align", "20px");
            assertStyle(both, "vertical-align", "15px");
        });
        css("transition:all interpolates the same as transition:the-actual-property 31", () -> {
            UIElement one = addDiv("transition", "vertical-align 100s -50s linear allow-discrete", "vertical-align", "baseline");
            styleOf(one, "vertical-align");
            style(one, "vertical-align", "super");
            assertStyle(one, "vertical-align", "super");
            UIElement both = addDiv("transition", "all 100s -50s linear allow-discrete", "vertical-align", "baseline");
            styleOf(both, "vertical-align");
            style(both, "vertical-align", "super");
            assertStyle(both, "vertical-align", "super");
        });
    }
}
