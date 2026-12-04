package com.crystalgui.harness.scene;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.capture.HarnessCapture;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgraphics.render.ui.effect.CgPictureFieldKernels;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.viewport.CgUiViewport;
import com.crystalgui.widget.text.UIText;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import javax.imageio.ImageIO;

/**
 * Every effect kind on many shapes, one row a picture and a last row of text, a column each kind: plain, a stroke
 * outside, centred and inside, an outer glow, a blurred drop shadow, a hard spread shadow, an inner shadow, an inner
 * glow, and all of them. A stress test of the silhouette fields and the blurred cells, read row by row for what goes
 * wrong on which shape.
 *
 * <p>Pictures from {@code -Dcrystalgui.harness.stress.images}, resource ids separated by commas (a folder of them is
 * added with {@code -Pharness.assetRoots}); the gallery's star and warning icon without it. Each row is shown alone,
 * captured once its fields and blurs are built, and the rows are stacked under the column names into
 * {@code stress-<tag>.png} in the scene's output folder ({@code -Dcrystalgui.harness.stress.tag}, {@code latest}).
 * Ends itself.</p>
 */
public class CgUiPictureStressScene extends UiDocumentScene {

    private static final Logger LOGGER = Logger.getLogger(CgUiPictureStressScene.class.getName());

    private static final float SCALE = 2f;
    private static final int SETTLE = 120;
    private static final String SHOT = "row";

    /** Each column: its name, and its declarations with {@code %s} where the shadow property goes. */
    private static final String[][] KINDS = {
            {"Plain", ""},
            {"Stroke out", "stroke-color: #140A30; stroke-width: 3px; stroke-align: outset;"},
            {"Stroke centre", "stroke-color: #140A30; stroke-width: 3px; stroke-align: center;"},
            {"Stroke in", "stroke-color: #140A30; stroke-width: 3px; stroke-align: inset;"},
            {"Outer glow", "%s: 0 0 8px 2px #FFB020 plus-lighter;"},
            {"Drop shadow", "%s: 6px 7px 6px #000000C0;"},
            {"Hard spread", "%s: 4px 4px 0 3px #E01E3C;"},
            {"Inner shadow", "%s: inset 4px 4px 4px #000000C0;"},
            {"Inner glow", "%s: inset 0 0 6px 1px #FFFFFF;"},
            {"All", "stroke-color: #FFFFFF; stroke-width: 2px; %s: 0 0 10px 2px #FF60C0 plus-lighter,"
                    + " 5px 6px 4px #00000099, inset -3px -3px 2px #FFFFFF90;"},
    };
    private static final String[] DEFAULT_IMAGES = {"crystalgui:textures/gallery/star.png", "icon:crystalgui:general/warningDialog"};

    private final List<UIElement> rows = new ArrayList<>();
    private UIElement header;
    private final List<BufferedImage> shots = new ArrayList<>();
    private long readyAt = -1, rowFrom = -1;
    private int row;

    @Override
    protected float scale() {
        return SCALE;
    }

    @Override
    protected CgUiViewport.Threading threading() {
        return CgUiViewport.Threading.INLINE;
    }

    @Override
    protected void style(StyleEngine styles) {
        StringBuilder css = new StringBuilder("""
                .page { padding: 12px; gap: 0; width: 100%; height: 100%; background-color: #6B7078; }
                .line { flex-direction: row; align-items: center; }
                .hidden { display: none; }
                .name { width: 76px; color: #FFFFFF; font-size: 11px; }
                .head { width: 104px; color: #FFFFFF; font-size: 11px; padding-left: 8px; }
                .cell { width: 104px; height: 104px; align-items: center; justify-content: center; }
                .pic { width: 72px; height: 72px; overlay-size: contain; image-rendering: smooth; }
                .txt { font-size: 40px; font-weight: bold; color: #F0C040; }
                """);
        String[] images = images();
        for (int i = 0; i < images.length; i++) {
            String id = images[i];
            String overlay = id.startsWith("icon:") ? "icon(\"" + id.substring(5) + "\")" : "image(\"" + id + "\")";
            css.append(".r").append(i).append(" .pic { overlay: ").append(overlay).append("; }\n");
        }
        for (int k = 0; k < KINDS.length; k++) {
            css.append(".pic.k").append(k).append(" { ").append(KINDS[k][1].replace("%s", "picture-shadow")).append(" }\n");
            css.append(".txt.k").append(k).append(" { ").append(KINDS[k][1].replace("%s", "text-shadow")).append(" }\n");
        }
        styles.addStylesheet(StyleSheet.parse(css.toString(), "the picture stress scene"));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        UIElement page = new UIElement().addClass("page");
        header = new UIElement().addClass("line");
        header.append(new UIText("").addClass("name"));
        for (String[] k : KINDS) header.append(new UIText(k[0]).addClass("head"));
        page.append(header);
        String[] images = images();
        for (int i = 0; i < images.length; i++) {
            UIElement line = new UIElement().addClass("line").addClass("hidden").addClass("r" + i);
            line.append(new UIText(label(images[i])).addClass("name"));
            for (int k = 0; k < KINDS.length; k++) {
                UIElement cell = new UIElement().addClass("cell");
                cell.append(new UIElement().addClass("pic").addClass("k" + k));
                line.append(cell);
            }
            rows.add(line);
            page.append(line);
        }
        UIElement text = new UIElement().addClass("line").addClass("hidden");
        text.append(new UIText("text").addClass("name"));
        for (int k = 0; k < KINDS.length; k++) {
            UIElement cell = new UIElement().addClass("cell");
            cell.append(new UIText("Wolf").addClass("txt").addClass("k" + k));
            text.append(cell);
        }
        rows.add(text);
        page.append(text);
        return page;
    }

    /** The pictures, one a row: the flag's ids, trimmed, or the gallery's star and icon. */
    private static String[] images() {
        String flag = System.getProperty("crystalgui.harness.stress.images", "");
        if (flag.isBlank()) return DEFAULT_IMAGES;
        String[] ids = flag.split(",");
        for (int i = 0; i < ids.length; i++) ids[i] = ids[i].trim();
        return ids;
    }

    /** A picture's name for its row: its file's name, or an icon's. */
    private static String label(String id) {
        String s = id.substring(id.lastIndexOf('/') + 1);
        int dot = s.lastIndexOf('.');
        return dot > 0 ? s.substring(0, dot) : s;
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        if (readyAt < 0) {
            if (!CgPictureFieldKernels.ready()) CgPictureFieldKernels.precache();
            else readyAt = frame.getFrameNumber();
        }
    }

    @Override
    protected void afterFrame(HarnessContext ctx, FrameInfo frame) {
        if (readyAt < 0) return;
        long n = frame.getFrameNumber();
        if (rowFrom < 0) {
            // One row at a time: each picture's fields and blurred cells are built while it shows
            for (int i = 0; i < rows.size(); i++) {
                if (i == row) rows.get(i).removeClass("hidden");
                else rows.get(i).addClass("hidden");
            }
            rowFrom = n;
            return;
        }
        if (n == rowFrom + SETTLE) ctx.getArtifactService().requestCapture(SHOT);
        if (n != rowFrom + SETTLE + 6) return;
        String dir = ctx.getOutputDir();
        try {
            BufferedImage screen = ImageIO.read(new File(dir, ctx.getOutputName() + "-" + SHOT + ".png"));
            if (row == 0) shots.add(crop(screen, header));
            shots.add(crop(screen, rows.get(row)));
        } catch (Exception e) {
            LOGGER.warning("[picture-stress] row " + row + " not captured: " + e);
        }
        row++;
        rowFrom = -1;
        if (row < rows.size()) return;
        String tag = System.getProperty("crystalgui.harness.stress.tag", "latest");
        HarnessCapture.write(stack(shots), dir, "stress-" + tag + ".png");
        finish();
    }

    /** {@code e}'s box, in window pixels, from {@code screen}. */
    private static BufferedImage crop(BufferedImage screen, UIElement e) {
        float x = 0f, y = 0f;
        for (UIElement n = e; n != null && n.box() != null; n = n.parent() instanceof UIElement p ? p : null) {
            x += n.box().x();
            y += n.box().y();
        }
        Box box = e.box();
        int px = Math.round(x * SCALE), py = Math.round(y * SCALE);
        int w = Math.min(Math.round(box.width() * SCALE), screen.getWidth() - px);
        int h = Math.min(Math.round(box.height() * SCALE), screen.getHeight() - py);
        return screen.getSubimage(px, py, w, h);
    }

    /** The rows one under another. */
    private static BufferedImage stack(List<BufferedImage> parts) {
        int w = 0, h = 0;
        for (BufferedImage p : parts) {
            w = Math.max(w, p.getWidth());
            h += p.getHeight();
        }
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(0x6B7078));
        g.fillRect(0, 0, w, h);
        int y = 0;
        for (BufferedImage p : parts) {
            g.drawImage(p, 0, y, null);
            y += p.getHeight();
        }
        g.dispose();
        return out;
    }
}
