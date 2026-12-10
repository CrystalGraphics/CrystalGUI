package com.crystalgui.style.sheet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.render.image.CgUiImage;

/** Local {@code @import}: order, relative paths, cycles, and what is skipped. */
public class CssImportTest {

    private static final String DIR = "cguitest:ui/styles/imports/";

    private static StyleSheet read(String name) {
        return StyleSheet.parse(CgIO.loadSource(DIR + name), DIR + name);
    }

    private static List<String> declared(StyleSheet sheet) {
        List<String> out = new ArrayList<>();
        for (StyleRule rule : sheet.getRules()) {
            for (StyleRule.Declaration d : rule.declarations()) out.add(d.property().name + " " + rule.sourceOrder());
        }
        return out;
    }

    @Test
    public void importedRulesComeFirstInTheirOrder() {
        StyleSheet sheet = read("main.css");
        assertEquals(List.of("color 0", "background-image 1", "width 2", "color 3"), declared(sheet));
        assertTrue(sheet.imports(DIR + "sub/colors.css"));
        assertTrue(sheet.imports(DIR + "sizes.css"));
    }

    @Test
    public void anImportedSheetResolvesAgainstItsOwnFolder() {
        CgUiImage image = (CgUiImage) read("main.css").getRules().get(1).declarations().get(0).value().compute();
        assertEquals(DIR + "sub/dot.png", ((CgUiImage.Picture) image).path());
    }

    @Test
    public void aCycleStopsWhereItCloses() {
        assertEquals(List.of("height 0", "width 1"), declared(read("cycle-a.css")));
    }

    @Test
    public void whatIsSkipped() {
        String after = ".a { width: 1px; } @import url(" + DIR + "sub/colors.css); .b { height: 1px; }";
        assertEquals(2, StyleSheet.parse(after).getRules().size());
        for (String skipped : new String[] {
                "@import \"sub/colors.css\";",
                "@import url(" + DIR + "sub/colors.css) screen;",
                "@import url(data:text/css,.a{});",
                "@import url(" + DIR + "none.css);"}) {
            StyleSheet sheet = StyleSheet.parse(skipped + " .z { height: 1px; }");
            assertEquals(skipped, 1, sheet.getRules().size());
        }
    }

    @Test
    public void editingAnImportedFileReadsItsImporterAgain() {
        StyleSheet main = StyleSheetRegistry.of("cguitest:imports/main");
        assertEquals(4, main.getRules().size());
        assertTrue(StyleSheetRegistry.reload(DIR + "sub/colors.css"));
        assertEquals(4, main.getRules().size());
        assertFalse(StyleSheetRegistry.reload(DIR + "cycle-b.css"));
    }

    @Test
    public void aLayeredImportRanksTheWholeFile() {
        StyleSheet sheet = StyleSheet.parse("@import url(" + DIR + "sub/colors.css) layer(base); .z { height: 1px; }");
        assertEquals("base", sheet.getRules().get(0).layer());
        assertEquals(null, sheet.getRules().get(sheet.getRules().size() - 1).layer());
        assertEquals("base", sheet.layers().get(0));
    }

    @Test
    public void aSheetWithNoFileImportsByFullId() {
        StyleSheet sheet = StyleSheet.parse("@import '" + DIR + "sub/colors.css'; .z { height: 1px; }");
        assertEquals(3, sheet.getRules().size());
    }
}
