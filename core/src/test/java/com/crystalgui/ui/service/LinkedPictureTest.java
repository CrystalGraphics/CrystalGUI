package com.crystalgui.ui.service;

import com.crystalgraphics.media.image.codec.png.CgPngEncoder;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.progress.CgProgressState;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.image.ImageRules;
import com.crystalgui.testsupport.TestPlatformService;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.event.PasteEvent;
import com.crystalgui.widget.image.ImagePicker;
import com.sun.net.httpserver.HttpServer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.*;

/** A picture pasted as its address: downloaded as the file it is, with its progress, and refused by name. */
public class LinkedPictureTest {

    private HttpServer server;
    private final CountDownLatch rest = new CountDownLatch(1);
    private byte[] picture;

    @Before
    public void start() throws IOException {
        TestPlatformService.install();
        UiClipboard.process().clear();
        // Noise, so it stays larger than one report's worth of bytes
        byte[] pixels = new byte[128 * 128 * 4];
        new Random(7).nextBytes(pixels);
        picture = CgPngEncoder.encode(pixels, 128, 128);
        server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        server.createContext("/slow", exchange -> {
            exchange.getResponseHeaders().add("Cache-Control", "no-store");
            exchange.sendResponseHeaders(200, picture.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(picture, 0, picture.length / 2);
                out.flush();
                rest.await(10, TimeUnit.SECONDS);
                out.write(picture, picture.length / 2, picture.length - picture.length / 2);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        server.createContext("/page", exchange -> {
            byte[] page = "<!DOCTYPE html><html><svg></svg></html>".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Cache-Control", "no-store");
            exchange.sendResponseHeaders(200, page.length);
            exchange.getResponseBody().write(page);
            exchange.close();
        });
        server.createContext("/share", exchange -> {
            byte[] page = ("<!DOCTYPE html><html><head><meta name=\"twitter:image\" content=\"/page\">"
                    + "<meta property=\"og:image\" content=\"/cat.png\"></head></html>").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Cache-Control", "no-store");
            exchange.sendResponseHeaders(200, page.length);
            exchange.getResponseBody().write(page);
            exchange.close();
        });
        server.createContext("/cat.png", exchange -> {
            exchange.getResponseHeaders().add("Cache-Control", "no-store");
            exchange.sendResponseHeaders(200, picture.length);
            exchange.getResponseBody().write(picture);
            exchange.close();
        });
        server.start();
    }

    @After
    public void stop() {
        rest.countDown();
        server.stop(0);
        UiClipboard.process().clear();
    }

    private String at(String path) {
        return "http://127.0.0.1:" + server.getAddress().getPort() + path;
    }

    @Test
    public void onlyOneAddressIsALink() {
        assertTrue(LinkedPicture.is(" https://example.com/a?b=c&s "));
        assertTrue(LinkedPicture.is("data:image/png;base64,AAAA"));
        assertFalse(LinkedPicture.is("see https://example.com/a.png"));
        assertFalse(LinkedPicture.is("file:///c:/a.png"));
        assertFalse(LinkedPicture.is("data:text/plain,hi"));
        assertFalse(LinkedPicture.is(null));
    }

    @Test
    public void aDownloadSaysHowFarItIsAndKeepsTheFileAsSent() throws InterruptedException {
        List<LinkedPicture> got = new ArrayList<>();
        List<String> refused = new ArrayList<>();
        LinkedPicture.Download job = LinkedPicture.fetch(CgJobKey.of(this, "slow"), at("/slow/cat.txt"), got::add, refused::add);

        until(() -> job.progress().done() > 0);
        CgProgressState half = job.progress();
        assertEquals(picture.length, half.total());
        assertTrue("part way", half.done() < picture.length);
        assertEquals("Downloading cat", half.what());

        rest.countDown();
        until(() -> !got.isEmpty() || !refused.isEmpty());
        assertEquals(List.of(), refused);
        assertEquals("named by the address, typed by the bytes", "cat.png", got.get(0).fileName());
        assertArrayEquals(picture, got.get(0).file());
    }

    @Test
    public void aShareLinkGivesThePictureItsPageNames() throws InterruptedException {
        List<LinkedPicture> got = new ArrayList<>();
        LinkedPicture.fetch(CgJobKey.of(this, "share"), at("/share/angry.gif"), got::add, why -> fail(why));
        until(() -> !got.isEmpty());
        assertEquals("cat.png", got.get(0).fileName());
        assertArrayEquals(picture, got.get(0).file());
    }

    @Test
    public void aPageIsRefused() throws InterruptedException {
        List<String> refused = new ArrayList<>();
        LinkedPicture.fetch(CgJobKey.of(this, "page"), at("/page"), ignored -> fail("a page"), refused::add);
        until(() -> !refused.isEmpty());
        assertEquals("That link is a web page, not a picture.", refused.get(0));
    }

    @Test
    public void theDropPadTakesAPastedAddress() throws InterruptedException {
        UIDocument document = new UIDocument();
        ImagePicker picker = new ImagePicker(ImageRules.ICON);
        document.append(picker);
        byte[] small = CgPngEncoder.encode(new byte[32 * 32 * 4], 32, 32);
        UiClipboard.process().setText("data:image/png;base64," + Base64.getEncoder().encodeToString(small));

        picker.paste();

        assertTrue(picker.hasState(ImagePicker.FETCHING_STATE));
        until(() -> picker.hasState(ImagePicker.CHOSEN_STATE));
        assertFalse(picker.hasState(ImagePicker.FETCHING_STATE));
    }

    @Test
    public void aWayOfTakingALinkIsListedOnlyForOne() {
        UIDocument document = new UIDocument();
        ImagePicker field = new ImagePicker(ImageRules.ICON);
        document.append(field);
        field.events.getGroup(PasteEvent.class).connect(event -> event.offerForPictureLink("Download", link -> { }));

        List<String> chosen = new ArrayList<>();
        UiClipboard.process().setText("hello");
        UiClipboard.process().offers(field, (ways, links) -> links.forEach(each -> chosen.add(each.label())));
        assertEquals(List.of(), chosen);

        UiClipboard.process().setText("https://example.com/cat.gif");
        UiClipboard.process().offers(field, (ways, links) -> links.forEach(each -> chosen.add(each.label())));
        assertEquals(List.of("Download"), chosen);
    }

    private static void until(BooleanSupplier done) throws InterruptedException {
        long deadline = System.nanoTime() + 10_000_000_000L;
        while (!done.getAsBoolean()) {
            assertTrue("never happened", System.nanoTime() < deadline);
            Thread.sleep(5);
            JobScheduler.shared().drain();
        }
    }
}
