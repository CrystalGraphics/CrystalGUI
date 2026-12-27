package com.crystalgui.style.sheet;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.property.StylePropertyRegistry;

/** A sheet's relative {@code url()}s are read from the sheet's own file. */
public class SheetUrlsTest {

    private static final String FILE = "mymod:ui/styles/menus/panel.css";

    @Test
    public void relativePathsResolveAgainstTheFolder() {
        assertEquals("mymod:ui/styles/menus/a.png", SheetUrls.against("a.png", FILE));
        assertEquals("mymod:ui/styles/menus/icons/a.png", SheetUrls.against("./icons/a.png", FILE));
        assertEquals("mymod:textures/a.png", SheetUrls.against("../../../textures/a.png", FILE));
        assertEquals("mymod:a.png", SheetUrls.against("../../../../../../a.png", FILE));
        assertEquals("mymod:textures/a.png", SheetUrls.against("/textures/a.png", FILE));
        for (String own : new String[] {"other:a.png", "data:image/gif;base64,R0lG", "C:/a.png", "#glow", ""}) {
            assertEquals(own, SheetUrls.against(own, FILE));
        }
    }

    @Test
    public void aSheetFromTheWebResolvesAgainstItsAddressAndNamesNoLocalFile() {
        String sheet = "https://example.com/ui/main.css";
        assertEquals("https://example.com/ui/a.png", SheetUrls.against("a.png", sheet));
        assertEquals("https://example.com/b.png", SheetUrls.against("../b.png", sheet));
        assertEquals("https://example.com/c.png", SheetUrls.against("/c.png", sheet));
        assertEquals("https://cdn.example.com/d.png", SheetUrls.against("//cdn.example.com/d.png", sheet));
        assertEquals("http://other.net/e.png", SheetUrls.against("http://other.net/e.png", sheet));
        assertEquals("mymod:textures/f.png", SheetUrls.against("mymod:textures/f.png", sheet));
        assertEquals("server+data:image/gif;base64,R0lG", SheetUrls.against("data:image/gif;base64,R0lG", sheet));
        for (String local : new String[] {"C:/secret.png", "c:\secret.png", "file:///etc/passwd", "D:secret.png"}) {
            String resolved = SheetUrls.against(local, sheet);
            assertEquals(local, true, resolved.isEmpty() || resolved.startsWith("https://"));
        }
        assertEquals("https://example.com/tmp/x.png", SheetUrls.against("/tmp/x.png", sheet));
    }

    @Test
    public void aProjectsSheetReadsFromTheProjectAndNoOthersCan() {
        String sheet = "@orrery:ui/styles/orrery.css";
        assertEquals("@orrery:ui/styles/sun.svg", SheetUrls.against("sun.svg", sheet));
        assertEquals("@orrery:textures/sun.png", SheetUrls.against("/textures/sun.png", sheet));
        assertEquals("@orrery:a.png", SheetUrls.against("../../../a.png", sheet));
        assertEquals("a mod may use one, on the computer it is on", "@orrery:a.png", SheetUrls.against("@orrery:a.png", FILE));
        // An address on its own server, as any other relative one
        assertEquals("server+https://example.com/ui/@orrery:a.png",
                SheetUrls.against("@orrery:a.png", "server+https://example.com/ui/main.css"));
        assertEquals("https://example.com/ui/@orrery:a.png",
                SheetUrls.against("@orrery:a.png", "https://example.com/ui/main.css"));
    }

    @Test
    public void onlyUrlsAreRewritten() {
        assertEquals("url(\"mymod:ui/styles/menus/a.png\")", SheetUrls.resolve("url(a.png)", FILE));
        assertEquals("url( \"mymod:ui/styles/menus/a b.png\" )", SheetUrls.resolve("url( 'a b.png' )", FILE));
        assertEquals("image(\"mymod:ui/styles/menus/a.png\", \"0 0 8 8\"), url(\"mymod:ui/styles/menus/b.png\")",
                SheetUrls.resolve("image('a.png', \"0 0 8 8\"), url(b.png)", FILE));
        assertEquals("sprite(\"mymod:ui/styles/menus/p.png\", \"0 0 16 16\", \"4 4 4 4\")",
                SheetUrls.resolve("sprite(\"p.png\", \"0 0 16 16\", \"4 4 4 4\")", FILE));
        assertEquals("image(url(\"mymod:ui/styles/menus/a.png\"), \"0 0 8 8\")",
                SheetUrls.resolve("image(url(a.png), \"0 0 8 8\")", FILE));
        assertEquals("asset(\"panel\", \"title\")", SheetUrls.resolve("asset(\"panel\", \"title\")", FILE));
        assertEquals("\"url(a.png)\"", SheetUrls.resolve("\"url(a.png)\"", FILE));
        assertEquals("url(a.png)", SheetUrls.resolve("url(a.png)", null));
        String data = "url(data:image/gif;base64,R0lGODlhAQAB;x=1)";
        assertEquals(data, SheetUrls.resolve(data, FILE));
    }

    @Test
    public void aSheetNamedByItsFileResolvesItsDeclarations() {
        StyleSheet sheet = StyleSheet.parse(".a { background-image: url(icons/a.png); mask: url(\"m.png\"); }", FILE);
        assertEquals("mymod:ui/styles/menus/icons/a.png", path(sheet, 0));
        assertEquals("mymod:ui/styles/menus/m.png", path(sheet, 1));
        // A sheet with no file of its own keeps what it wrote
        assertEquals("icons/a.png", path(StyleSheet.parse(".a { background-image: url(icons/a.png); }"), 0));
    }

    @Test
    public void aDataUrlSurvivesTheSheet() {
        String data = "data:image/gif;base64,R0lGODlhAQABAAAAACw=";
        StyleSheet sheet = StyleSheet.parse(".a { background-image: url(" + data + "); color: red; }", FILE);
        assertEquals(data, path(sheet, 0));
        assertEquals(2, sheet.getRules().get(0).declarations().size());
    }

    private static String path(StyleSheet sheet, int declaration) {
        StyleRule.Declaration declared = sheet.getRules().get(0).declarations().get(declaration);
        return ((CgUiImage.Picture) declared.value().compute()).path();
    }
}
