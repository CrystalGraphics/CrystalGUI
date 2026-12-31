package com.crystalgui.style.sheet;

import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.job.CgJobLoop;
import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.image.CgUiImagePainter;
import com.crystalgui.render.text.FontFamilyCache;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import dev.vfyjxf.taffy.style.FlexDirection;
import com.sun.net.httpserver.HttpServer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/** Sheets and fonts from the web: {@code @import}, {@code @font-face} and what a widget is told, against a local server. */
public class WebSheetTest {

    private final ConcurrentHashMap<String, byte[]> files = new ConcurrentHashMap<>();
    /** Addresses of one run are its own: the caches under build/ and in memory outlive a test. */
    private final String run = UUID.randomUUID().toString().substring(0, 8);
    /** Answers wait for this; null for none. */
    private volatile CountDownLatch gate;
    private HttpServer site;
    /** Every path asked of the site. */
    private final List<String> asked = new CopyOnWriteArrayList<>();

    @Before
    public void start() throws IOException {
        site = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        site.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath().substring(run.length() + 2);
            asked.add(path);
            CountDownLatch held = gate;
            if (held != null) {
                try {
                    held.await(10, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            byte[] body = files.get(path);
            if (body == null) {
                exchange.sendResponseHeaders(404, -1);
            } else {
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
            exchange.close();
        });
        site.start();
    }

    @After
    public void stop() {
        site.stop(0);
    }

    private String url(String path) {
        return "http://127.0.0.1:" + site.getAddress().getPort() + "/" + run + "/" + path;
    }

    private void css(String path, String text) {
        files.put(path, text.getBytes(StandardCharsets.UTF_8));
    }

    private static void await(String what, BooleanSupplier done) {
        // Only a failure waits this long; a loaded computer needs more than a few seconds
        long deadline = System.nanoTime() + 60_000_000_000L;
        while (!done.getAsBoolean()) {
            assertTrue("never " + what, System.nanoTime() < deadline);
            CgJob.drain();
            try {
                Thread.sleep(2);
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
        }
    }

    private static List<String> declared(StyleSheet sheet) {
        List<String> out = new ArrayList<>();
        for (StyleRule rule : sheet.getRules()) {
            for (StyleRule.Declaration d : rule.declarations()) out.add(d.property().name + " " + rule.sourceOrder());
        }
        return out;
    }

    @Test
    public void aDocumentClosingBeforeAnImportLandsLeavesItForTheNext() {
        css("shared.css", ".shared { width: 1px; }");
        gate = new CountDownLatch(1);
        CgJobLoop closing = CgJobLoop.create("closing");
        StyleSheet first;
        try (CgJobLoop.Scope ignored = closing.enter()) {
            first = StyleSheet.parse("@import url(" + url("shared.css") + ");");
        }
        closing.close();                                    // its document is gone, and so is what was posted to it
        StyleSheet second = StyleSheet.parse("@import url(" + url("shared.css") + ");");
        gate.countDown();

        await("landed", () -> second.getRules().size() == 1);
        assertEquals("the first, if another document holds it", 1, first.getRules().size());
    }

    @Test
    public void aSheetAppliesOnceItsImportsHaveLandedInOrder() {
        css("ui/main.css", "@import \"sub/colors.css\"; .main { background-image: url(icons/a.png); }");
        css("ui/sub/colors.css", ".sub { color: red; }");
        StyleSheet sheet = StyleSheet.parse("@import url(" + url("ui/main.css") + "); .own { width: 1px; }");
        assertEquals("nothing until they land", 0, sheet.getRules().size());
        int revision = sheet.revision();

        await("landed", () -> sheet.getRules().size() == 3);
        assertEquals(List.of("color 0", "background-image 1", "width 2"), declared(sheet));
        assertTrue(sheet.revision() != revision);
        CgUiImage image = (CgUiImage) sheet.getRules().get(1).declarations().get(0).value().compute();
        assertEquals(url("ui/icons/a.png"), ((CgUiImage.Picture) image).path());
        assertTrue(sheet.imports(url("ui/sub/colors.css")));

        // Known now, so a second sheet has its rules at once
        assertEquals(1, StyleSheet.parse("@import url(" + url("ui/sub/colors.css") + ");").getRules().size());
    }

    @Test
    public void aFailedImportIsLeftOutAndTheRestApplies() {
        StyleSheet sheet = StyleSheet.parse("@import url(" + url("gone.css") + "); .own { width: 1px; }");
        await("applied", () -> sheet.getRules().size() == 1);
        assertEquals(List.of("width 0"), declared(sheet));
    }

    @Test
    public void anUnnamedSheetReadAgainDeclaresItsFacesOnce() {
        css("faces.css", ".sub { color: red; }");
        String family = "once-" + run;
        StyleSheet sheet = StyleSheet.parse("@import url(" + url("faces.css") + "); @font-face { font-family: "
                + family + "; src: local(\"nothing\"); }");
        await("landed", () -> !sheet.getRules().isEmpty());
        assertEquals(1, FontFaces.family(family).size());
    }

    @Test
    public void aThemeStaysAThemeWhenItsImportLands() {
        css("theme.css", ".sub { color: red; }");
        StyleSheet theme = StyleSheet.parseTheme("@import url(" + url("theme.css") + "); :root { --gold: #fc0; }", "t");
        await("landed", () -> !theme.getRules().isEmpty());
        assertEquals("a theme's variables are no rule's", List.of("color 0"), declared(theme));
        assertEquals(1, theme.getRules().size());
    }

    @Test
    public void aWebFontIsDrawnOnceItLandsAndTextStandsInMeanwhile() throws IOException {
        try (InputStream in = CgIO.openStream("crystalgui:ui/fonts/JetBrainsMono.ttf")) {
            files.put("mono.ttf", in.readAllBytes());
        }
        files.put("broken.ttf", "not a font".getBytes(StandardCharsets.UTF_8));
        String family = "web-" + run;
        StyleSheet.parse("@font-face { font-family: " + family + "; src: url(\"" + url("broken.ttf") + "\"), url(\""
                + url("mono.ttf") + "\"); }", "t:" + run);

        String standIn = FontFamilyCache.resolve(List.of(family), 16).getPrimaryFont().getLogicalName();
        assertNotEquals(url("mono.ttf"), standIn);
        int generation = FontFamilyCache.generation();

        await("landed", () -> FontFamilyCache.resolve(List.of(family), 16).getPrimaryFont().getLogicalName()
                .equals(url("mono.ttf")));
        assertTrue(FontFamilyCache.generation() != generation);
    }

    @Test
    public void aFontFamilyEntryNeitherFetchesNorOpensAFileOnThisMachine() throws Exception {
        File local = File.createTempFile("local-" + run, ".ttf");
        local.deleteOnExit();
        try (InputStream in = CgIO.openStream("crystalgui:ui/fonts/JetBrainsMono.ttf")) {
            byte[] font = in.readAllBytes();
            Files.write(local.toPath(), font);
            files.put("named.ttf", font);
        }
        List<String> stack = List.of(url("named.ttf"), local.getAbsolutePath(), "Roboto");

        assertEquals("crystalgui:ui/fonts/Roboto.ttf",
                FontFamilyCache.resolve(stack, 16).getPrimaryFont().getLogicalName());
        FontFamilyCache.resolveGroup(stack, 16);
        Thread.sleep(300);                                  // a fetch would have arrived: the server is this machine
        assertEquals(List.of(), asked);
    }

    @Test
    public void aWebSheetsFontIsReadAgainstItsAddress() throws IOException {
        try (InputStream in = CgIO.openStream("crystalgui:ui/fonts/JetBrainsMono.ttf")) {
            files.put("ui/fonts/mono.ttf", in.readAllBytes());
        }
        String family = "beside-" + run;
        css("ui/css/fonts.css", "@font-face { font-family: " + family + "; src: url(../fonts/mono.ttf); } .a { width: 1px; }");
        StyleSheet sheet = StyleSheet.parse("@import url(" + url("ui/css/fonts.css") + ");");
        await("landed", () -> !sheet.getRules().isEmpty());

        assertEquals(url("ui/fonts/mono.ttf"), FontFaces.family(family).get(0).sources().get(0).name());
        await("loaded", () -> FontFamilyCache.resolve(List.of(family), 16).getPrimaryFont().getLogicalName()
                .equals(url("ui/fonts/mono.ttf")));
    }

    @Test
    public void textAlreadyLaidOutIsLaidOutAgainWhenItsFontLands() throws IOException {
        try (InputStream in = CgIO.openStream("crystalgui:ui/fonts/JetBrainsMono.ttf")) {
            files.put("wide.ttf", in.readAllBytes());
        }
        gate = new CountDownLatch(1);
        String family = "wide-" + run;
        StyleSheet.parse("@font-face { font-family: " + family + "; src: url(\"" + url("wide.ttf") + "\"); }", "t:" + run);
        UIDocument document = new UIDocument().markFrameThread();
        UIElement row = new UIElement();
        StyleGroup.inlinePipeline(row.getStyle().getLayoutGroup(), l -> l.display(TaffyDisplay.FLEX).flexDirection(FlexDirection.ROW));
        UIText text = new UIText("iiiiiiiiiiiiiiiiiiii");
        StyleGroup.inlinePipeline(text.getStyle().getGeneralGroup(), g -> g.fontFamily(List.of(family)));
        row.append(text);
        document.append(row);
        try {
            document.frame(0.016f, 800, 600);
            float standIn = text.box().width();
            gate.countDown();
            // A monospaced i is far wider than a proportional one
            await("laid out again", () -> {
                document.frame(0.016f, 800, 600);
                return text.box().width() > standIn * 1.5f;
            });
        } finally {
            document.removeAll();
        }
    }

    @Test
    public void aWebSvgIsLoadingThenDrawnOrFailed() {
        css("logo.svg", "<svg viewBox='0 0 30 10'><rect width='30' height='10'/></svg>");
        CgUiImage logo = CgUiImage.svg(url("logo.svg"));
        CgUiImage gone = CgUiImage.svg(url("gone.svg"));
        CgUiImagePainter painter = new CgUiImagePainter();
        assertEquals("nothing has asked for it", CgUiImagePainter.LoadState.LOADING, CgUiImagePainter.loadState(logo));
        assertEquals(-1f, painter.intrinsicWidth(logo), 0f);

        await("landed", () -> painter.intrinsicWidth(logo) == 30f);
        assertEquals(CgUiImagePainter.LoadState.READY, CgUiImagePainter.loadState(logo));
        await("failed", () -> {
            painter.intrinsicWidth(gone);
            return CgUiImagePainter.loadState(gone) == CgUiImagePainter.LoadState.FAILED;
        });
    }

    @Test
    public void aWidgetIsToldAnImageIsLoadingOrFailed() {
        CgUiImage gone = CgUiImage.Picture.of(url("gone.png"));
        assertEquals("nothing has asked for it", CgUiImagePainter.LoadState.LOADING, CgUiImagePainter.loadState(gone));
        assertEquals(CgUiImagePainter.LoadState.READY, CgUiImagePainter.loadState(CgUiImage.color(0xFF000000)));
        CgUiImagePainter painter = new CgUiImagePainter();
        painter.intrinsicWidth(gone);
        await("failed", () -> {
            painter.intrinsicWidth(gone);
            return CgUiImagePainter.loadState(gone) == CgUiImagePainter.LoadState.FAILED;
        });
        CgUiImage layers = new CgUiImage.Layers(List.of(CgUiImage.color(0xFF000000), gone));
        assertEquals(CgUiImagePainter.LoadState.FAILED, CgUiImagePainter.loadState(layers));
    }
}
