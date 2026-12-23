package com.crystalgui.widget.svg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.crystalgraphics.mc.CgAssetReloader;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** An {@code svg} read from a file: {@code new SvgElement(path)}. */
public class SvgFileTest extends UiDocumentTestBase {

    private static final String LAMP = "cguitest:ui/lamp.svg";

    @Test
    public void aRuleReachesTheFilesShapes() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(".flame { opacity: 0.5; }"));
        SvgElement lamp = new SvgElement(LAMP);
        document.append(lamp);
        frame();
        SvgShape flame = lamp.svgDocument().children().stream().filter(n -> n.classes().contains("flame"))
                .map(SvgShape.class::cast).findFirst().orElseThrow(AssertionError::new);
        assertEquals(0.5f, lamp.element(flame).getStyle().computed().get(StylePropertyRegistry.OPACITY), 0f);
    }

    @Test
    public void eachOneIsItsOwn() {
        SvgElement first = new SvgElement(LAMP), second = new SvgElement(LAMP);
        int shapes = second.svgDocument().children().size();
        first.append(SvgShape.circle(4, 4, 2));
        assertEquals(shapes, second.svgDocument().children().size());
    }

    @Test
    public void aMissingFileIsAnEmptyDrawing() {
        SvgElement missing = new SvgElement("cguitest:ui/nothing-here.svg");
        document.append(missing);
        frame();
        assertTrue(missing.svgDocument().children().isEmpty());
    }

    @Test
    public void aSaveShowsOnThePageAndStillHearsClicks() throws IOException {
        Path file = Files.createTempFile("drawing", ".svg");
        try {
            save(file, "<svg viewBox='0 0 10 10'><rect id='a' class='tile' width='10' height='10' fill='red'/></svg>");
            document.styles().addStylesheet(StyleSheet.DEFAULT);
            document.styles().addStylesheet(StyleSheet.parse(".photo { width: 100px; } .tile { opacity: 0.5; }"));
            SvgElement drawing = new SvgElement(file.toString());
            drawing.addClass("photo");
            SvgShape mine = SvgShape.circle(1, 1, 1);
            List<String> heard = new ArrayList<>();
            drawing.append(mine).onClick("a", () -> heard.add("a"));
            document.append(drawing);
            frame();
            assertEquals(100f, drawing.box().height(), 0.01f);

            save(file, "<svg viewBox='0 0 10 20' class='tall'><g/><rect id='a' class='tile' width='10' height='20' fill='blue'/></svg>");
            SvgElement.reloadFiles();
            frame();
            frame();
            assertEquals("the new viewBox's shape", 200f, drawing.box().height(), 0.01f);
            assertTrue("the page's class stays", drawing.hasClass("photo") && drawing.hasClass("tall"));
            UIElement tile = drawing.element(drawing.find("a"));
            assertEquals(0.5f, tile.getStyle().computed().get(StylePropertyRegistry.OPACITY), 0f);
            assertEquals("in the drawing's order", 1, drawing.children().indexOf(tile));
            assertEquals(2, drawing.children().indexOf(drawing.element(mine)));
            click(drawing.box().x() + 50, drawing.box().y() + 150);
            assertEquals(List.of("a"), heard);
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    public void anotherFileTakesItsPlaceAndJavaIsToldToDressItAgain() throws IOException {
        Path one = Files.createTempFile("one", ".svg"), two = Files.createTempFile("two", ".svg");
        try {
            save(one, "<svg viewBox='0 0 10 10'><rect id='bar' width='1' height='10'/></svg>");
            save(two, "<svg viewBox='0 0 10 20'><rect id='bar' width='2' height='10'/></svg>");
            document.styles().addStylesheet(StyleSheet.DEFAULT);
            document.styles().addStylesheet(StyleSheet.parse(".photo { width: 100px; }"));
            SvgElement drawing = new SvgElement(one.toString());
            drawing.addClass("photo");
            SvgShape mine = SvgShape.circle(1, 1, 1);
            List<Float> heard = new ArrayList<>();
            drawing.append(mine).onReload(() -> heard.add(drawing.shape("bar").width()));
            document.append(drawing);
            frame();

            drawing.src(two.toString());
            frame();
            assertEquals(List.of(2f), heard);
            assertEquals(200f, drawing.box().height(), 0.01f);
            assertTrue("what Java added stays", drawing.svgDocument().children().contains(mine));

            drawing.src("cguitest:ui/nothing-here.svg");
            assertEquals("one that isn't there changes nothing", 2f, drawing.shape("bar").width(), 0f);
            save(two, "<svg viewBox='0 0 10 20'><rect id='bar' width='3' height='10'/></svg>");
            SvgElement.reloadFiles();
            frame();
            assertEquals("and the last good one is still followed", List.of(2f, 3f), heard);
        } finally {
            Files.deleteIfExists(one);
            Files.deleteIfExists(two);
        }
    }

    /** As the game's file watcher does it: by the asset's name, for a file that was not there when the page was made. */
    @Test
    public void hotReloadFindsItByName() throws Exception {
        Path file = Paths.get(getClass().getResource("/assets/cguitest/ui/lamp.svg").toURI()).resolveSibling("saved-later.svg");
        try {
            SvgElement drawing = new SvgElement("cguitest:ui/saved-later.svg");
            document.append(drawing);
            frame();
            save(file, "<svg viewBox='0 0 10 10'><circle id='a' r='4'/></svg>");
            CgAssetReloader.changed("cguitest:ui/saved-later.svg");
            CgAssetReloader.applyChanges();
            frame();
            assertNotNull(drawing.find("a"));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    private static void save(Path file, String text) throws IOException {
        Files.write(file, text.getBytes(StandardCharsets.UTF_8));
    }
}
