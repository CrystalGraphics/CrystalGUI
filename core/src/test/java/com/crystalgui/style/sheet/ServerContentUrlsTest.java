package com.crystalgui.style.sheet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.crystalgraphics.net.CgServerMounts;
import com.crystalgraphics.net.object.CgNetTestRig;
import com.crystalgraphics.serialization.format.CgJsonOps;
import com.crystalgui.application.page.ApplicationFiles;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.serialization.style.InlineStyleCodec;
import com.crystalgui.template.UiTemplates;
import com.crystalgui.ui.dom.UIElement;

/** What a server's files name on the web is marked as the server's, and they name no file of this machine. */
public class ServerContentUrlsTest {

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    private CgNetTestRig rig;

    @Before
    public void mount() throws IOException {
        Path folder = temp.newFolder("srvweb").toPath();
        write(folder, "ui/styles/a.css", ".a { background-image: url(https://example.com/a.png); mask: url(b.png); }");
        write(folder, "ui/p.cgui", "{ \"cgui\": 2, \"stylesheets\": [], \"root\": { \"kind\": \"element\", \"style\": "
                + "{ \"--pic\": \"url(https://example.com/v.png)\", \"background-image\": \"url(https://example.com/i.png)\" } } }");
        write(folder, "ui/styles/Capitals.css", "@import \"Sub_Sheet.css\"; .a { background-image: url(Art/Coin.png); "
                + "mask: url(srvweb:textures/Coin.png); }");
        write(folder, "ui/styles/Sub_Sheet.css", ".sub { color: red; }");
        ApplicationFiles.allowKinds();
        CgServerMounts.cacheIn(temp.newFolder("cache").toPath());
        CgServerMounts.offer("srvweb", folder);
        rig = CgNetTestRig.of(1);
        // earlier classes' offers travel first, so wait for ours rather than a number of ticks
        for (int i = 0; i < 2000 && !CgServerMounts.isMounted("srvweb"); i++) rig.tick(1);
        assertTrue("mounted", CgServerMounts.isMounted("srvweb"));
    }

    @After
    public void unmount() {
        rig.close();
        CgServerMounts.withdraw("srvweb");
    }

    private static void write(Path folder, String path, String text) throws IOException {
        Path to = folder.resolve(path);
        Files.createDirectories(to.getParent());
        Files.write(to, text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void aMountedSheetsWebAddressesAreTheServers() {
        StyleSheet sheet = StyleSheetRegistry.of("srvweb:a");
        assertEquals("server+https://example.com/a.png", path(sheet, 0));
        assertEquals("srvweb:ui/styles/b.png", path(sheet, 1));
    }

    @Test
    public void aServersFileNamesMayHaveCapitals() {
        StyleSheet sheet = StyleSheetRegistry.of("srvweb:Capitals");
        assertEquals("the @import of a capitalised file is read", 2, sheet.getRules().size());
        StyleRule own = sheet.getRules().get(1);
        assertEquals("srvweb:ui/styles/Art/Coin.png",
                ((CgUiImage.Picture) own.declarations().get(0).value().compute()).path());
        assertEquals("srvweb:textures/Coin.png",
                ((CgUiImage.Picture) own.declarations().get(1).value().compute()).path());
        for (String local : new String[] {"C:/Secret.png", "Ab:/Secret.png", "FILE:///etc/Passwd", "file:///etc/Passwd"}) {
            assertEquals(local, "", SheetUrls.against(local, "srvweb:ui/styles/a.css"));
        }
    }

    @Test
    public void aMountedDocumentsInlineStylesAreTheServers() {
        UIElement root = UiTemplates.load("srvweb:ui/p").inflate();
        String style = InlineStyleCodec.encode(CgJsonOps.INSTANCE, root).toString();
        assertTrue(style, style.contains("server+https://example.com/i.png"));
        assertTrue(style, style.contains("server+https://example.com/v.png"));
        assertEquals("every address marked", style.split("https://", -1).length, style.split("server\\+https://", -1).length);
    }

    @Test
    public void aServersImageSrcIsMarkedAndNamesNoLocalFile() {
        assertEquals("server+https://example.com/p.png",
                SheetUrls.resolvePath("https://example.com/p.png", "srvweb:ui/p"));
        assertEquals("srvweb:ui/art.png", SheetUrls.resolvePath("art.png", "srvweb:ui/p"));
        assertEquals("", SheetUrls.resolvePath("C:/secret.png", "srvweb:ui/p"));
        assertEquals("", SheetUrls.resolvePath("file:///etc/passwd", "srvweb:ui/p"));
        assertEquals("url(\"server+https://example.com/p.png\")",
                SheetUrls.resolvePath("url(https://example.com/p.png)", "srvweb:ui/p"));
    }

    @Test
    public void aServersFontFaceIsMarkedAndNamesNoLocalFile() {
        String file = "srvweb:ui/styles/fonts.css";
        StyleSheet.parse("""
                @font-face {
                    font-family: "Server Face";
                    src: url(https://example.com/a.ttf), url("C:/secret.ttf"), url(c:/secret.ttf),
                         url("file:///etc/passwd"), url(b.ttf), url("srvweb:Title.ttf"), local("Arial");
                }
                """, file);
        try {
            assertEquals(List.of(
                    new FontFaceRule.Source(false, "server+https://example.com/a.ttf"),
                    new FontFaceRule.Source(false, "srvweb:ui/styles/b.ttf"),
                    new FontFaceRule.Source(false, "srvweb:Title.ttf"),
                    new FontFaceRule.Source(true, "Arial")), FontFaces.family("Server Face").get(0).sources());
        } finally {
            StyleSheet.parse("", file);
        }
    }

    @Test
    public void aServersFileNamesNoLocalFileAndItsWebSheetsStayItsOwn() {
        String file = "srvweb:ui/a";
        assertEquals("server+https://example.com/x.png", SheetUrls.against("https://example.com/x.png", file));
        assertEquals("mymod:textures/x.png", SheetUrls.against("mymod:textures/x.png", file));
        // Marked, so it is held to a server's picture limits
        assertEquals("server+data:image/gif;base64,R0lG", SheetUrls.against("data:image/gif;base64,R0lG", file));
        assertEquals("server+data:image/svg+xml,<svg fill='rgb(0,0,0)'/>",
                SheetUrls.resolvePath("data:image/svg+xml,<svg fill='rgb(0,0,0)'/>", file));
        for (String local : new String[] {"C:/secret.png", "c:\\secret.png", "file:///etc/passwd", "D:secret.png"}) {
            assertEquals(local, "", SheetUrls.against(local, file));
        }
        String web = "server+https://example.com/ui/main.css";
        assertEquals("server+https://example.com/ui/a.png", SheetUrls.against("a.png", web));
        assertEquals("server+http://other.net/e.png", SheetUrls.against("http://other.net/e.png", web));
        assertTrue(SheetUrls.against("/etc/passwd", web).startsWith("server+https://example.com/"));
        for (String quoted : new String[] {"image(\"C:/secret.png\")", "sprite('C:/secret.png', \"0 0 1 1\")"}) {
            assertTrue(quoted, !SheetUrls.resolve(quoted, file).contains("secret"));
        }
        // A material()'s texture argument is a url() like any other
        for (String argument : new String[] {"url(C:/secret.png)", "url(\"C:/secret.png\")"}) {
            assertTrue(argument, !SheetUrls.resolve("material(mymod:a, _Mask " + argument + ")", file).contains("secret"));
        }
        assertEquals("material(mymod:a, _Mask url(\"server+https://example.com/x.png\"))",
                SheetUrls.resolve("material(mymod:a, _Mask url(https://example.com/x.png))", file));
        // This player's own files are as ever
        assertEquals("https://example.com/x.png", SheetUrls.against("https://example.com/x.png", "mymod:ui/a.css"));
    }

    private static String path(StyleSheet sheet, int declaration) {
        StyleRule.Declaration declared = sheet.getRules().get(0).declarations().get(declaration);
        return ((CgUiImage.Picture) declared.value().compute()).path();
    }
}
