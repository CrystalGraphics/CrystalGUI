package com.crystalgui.harness.scene;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgraphics.mc.CgAssetReloader;
import com.crystalgraphics.mc.CgReloadListener;
import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

/**
 * Every kind of file an editor project can hold, drawn from one by its name ({@code @files:...}), then again once each
 * was saved anew: a stylesheet and one it imports, pictures by whole and relative names, an SVG, an icon, a sprite, a mask, a font, the
 * engine's shader and the project's own through a material, and a file the scene reads itself.
 *
 * <p>Captures {@code project-files-a}, all gold; {@code project-files-b}, once everything but the stylesheets was saved
 * in blue; and {@code project-files-c}, all blue. A cell still gold wasn't told of its save. The font is the one that stays, as fonts are read once.
 * {@code -Dcrystalgui.harness.projectFiles.exit=true} ends the run after them.</p>
 */
public class CgUiProjectFilesScene extends UiDocumentScene {

    private static final String PROJECT = CgIO.projectNamespace("files");
    private static final String GOLD = "#e0a93f", BLUE = "#3f7fe0";

    private Path resources;
    private UIText read;

    /** What a mod does for a file of its own format. */
    private final CgReloadListener own = new CgReloadListener() {
        @Override
        public void onReload() {
        }

        @Override
        public void onChanged(String id) {
            if (id.equals(PROJECT + ":data/words.txt")) document().execute(CgUiProjectFilesScene.this::readWords);
        }
    };

    @Override
    protected void style(StyleEngine styles) {
        try {
            resources = Files.createTempDirectory("cg-project-files");
            write("ui/fonts/Words.ttf", bytes("crystalgui:ui/fonts/JetBrainsMono-Italic.ttf"));
            saveOthers(GOLD);
            saveSheets(GOLD);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        CgIO.mount(PROJECT, resources);
        CgAssetReloader.addListener(own);
        styles.addStylesheet(StyleSheet.DEFAULT);
        styles.addStylesheet(StyleSheetRegistry.of(PROJECT + ":all"));
    }

    /** The two stylesheets, in {@code color}. */
    private void saveSheets(String color) throws IOException {
        write("ui/styles/colors.css", ":root { --main: " + color + "; }");
        write("ui/styles/all.css", """
                @import "colors.css";
                @font-face { font-family: Words; src: url("../fonts/Words.ttf"); }
                * { box-sizing: border-box; }
                .row { display: flex; color: #FFFFFF; flex-direction: row; flex-wrap: wrap; align-content: flex-start; gap: 16px; padding: 16px; }
                .cell { display: flex; flex-direction: column; gap: 6px; }
                .cell text { color: #e0e0e0; }
                .pic { width: 150px; height: 100px; background-color: #202830; background-size: 100% 100%; }
                .sheet { background-color: COLOR; }
                .imported { background-color: var(--main); }
                .whole { background-image: url("@files:textures/disc.png"); }
                .relative { background-image: url("../../textures/disc.png"); }
                .svg { background-image: url("@files:textures/disc.svg"); }
                .icon { overlay: icon("@files:disc"); }
                .sprite { background-image: sprite("@files:textures/disc.png", "0 0 64 64", "8 8 8 8"); }
                .mask { background-color: var(--main); mask: url("@files:textures/disc.png"); }
                .bare { background-image: material(@files:plain); }
                .quoted { background-image: material("@files:own"); }
                .cell .font { font-family: Words; font-size: 28px; color: var(--main); }
                .cell .read { font-size: 28px; color: var(--main); }
                """.replace("COLOR", color));
    }

    /** Every file but the stylesheets, in {@code color}. */
    private void saveOthers(String color) throws IOException {
        Color c = Color.decode(color);
        BufferedImage picture = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = picture.createGraphics();
        g.setColor(c);
        g.fillOval(4, 4, 56, 56);
        g.dispose();
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(picture, "png", png);
        write("textures/disc.png", png.toByteArray());
        String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 16 16\"><circle cx=\"8\" cy=\"8\" r=\"6\" fill=\""
                + color + "\"/></svg>";
        write("textures/disc.svg", svg);
        write("ui/icons/disc.svg", svg);
        String rgb = c.getRed() / 255f + ", " + c.getGreen() / 255f + ", " + c.getBlue() / 255f;
        write("materials/plain.yaml", "_v: 1\nshader: crystalgraphics:shaders/reference/ui.shader\nvalues: { _Top: ["
                + rgb + ", 1.0], _Bottom: [" + rgb + ", 1.0] }\n");
        write("materials/own.yaml", "_v: 1\nshader: '@files:shaders/ui/own.shader'\n");
        write("shaders/ui/own.shader", """
                #domain ui
                Material { Primitive Element }

                void surface(in CgUiInput i, inout CgUiSurface s) {
                    float stripe = step(0.5, fract(i.param.x * 6.0));
                    s.color = vec4(vec3(RGB) * mix(0.5, 1.0, stripe), 1.0);
                }
                """.replace("RGB", rgb));
        write("data/words.txt", color.equals(GOLD) ? "gold" : "blue");
    }

    private void write(String path, String text) throws IOException {
        write(path, text.getBytes(StandardCharsets.UTF_8));
    }

    private void write(String path, byte[] bytes) throws IOException {
        Path file = resources.resolve(path);
        Files.createDirectories(file.getParent());
        Files.write(file, bytes);
    }

    private static byte[] bytes(String asset) throws IOException {
        try (InputStream in = CgIO.openStream(asset)) {
            return in.readAllBytes();
        }
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        UIElement row = new UIElement().addClass("row");
        row.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        for (String kind : new String[] {"sheet", "imported", "whole", "relative", "svg", "icon", "sprite", "mask", "bare", "quoted"}) {
            row.append(cell(kind, new UIElement().addClass("pic").addClass(kind)));
        }
        row.append(cell("font", new UIText("Orrery 0123").addClass("font")));
        read = new UIText("");
        readWords();
        row.append(cell("read by hand", read.addClass("read")));
        return row;
    }

    private void readWords() {
        read.setText(CgIO.loadSource(PROJECT + ":data/words.txt"));
    }

    private static UIElement cell(String title, UIElement picture) {
        UIElement cell = new UIElement().addClass("cell");
        cell.append(new UIText(title));
        cell.append(picture);
        return cell;
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        long n = frame.getFrameNumber();
        if (n == 200) ctx.getArtifactService().requestCapture("project-files-a");
        try {
            if (n == 210) saveOthers(BLUE);
            if (n == 370) saveSheets(BLUE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        // The sheets come last: a restyle paints everything again, and would hide a picture that missed its save
        if (n == 360) ctx.getArtifactService().requestCapture("project-files-b");
        if (n == 500) ctx.getArtifactService().requestCapture("project-files-c");
        if (n == 510) {
            CgAssetReloader.removeListener(own);
            CgIO.unmount(PROJECT);
        }
        if (n == 520 && Boolean.getBoolean("crystalgui.harness.projectFiles.exit")) finish();
    }
}
