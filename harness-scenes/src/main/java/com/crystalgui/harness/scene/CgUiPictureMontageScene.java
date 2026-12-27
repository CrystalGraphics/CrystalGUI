package com.crystalgui.harness.scene;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.capture.HarnessCapture;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgraphics.render.ui.effect.CgPictureFieldKernels;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.display.UIImage;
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
 * One montage of effect looks: a column each look, a row each shape and a last row of text, into {@code <montage>.png}.
 *
 * <pre>
 * --mode=cgui-picture-montage                                          stress.png, every effect kind
 * --mode=cgui-picture-montage -Dcrystalgui.harness.montage=blend-modes
 * </pre>
 *
 * <p>A montage is a hand-written list of {@link Look}s in {@link PictureMontages}: what the effect makes possible, not a
 * sweep of its settings. Rows are the stress shapes under {@code assets/cgui_stress} (public domain and CC0,
 * {@code SOURCES.txt}), the gallery's star and a warning icon; {@code -Dcrystalgui.harness.montage.images} replaces
 * them with resource ids separated by commas. Each row is shown alone and captured once its fields and blurred cells are
 * built. {@code -Dcrystalgui.harness.montage.tag=before} writes {@code <montage>-before.png}. Ends itself.</p>
 */
public class CgUiPictureMontageScene extends UiDocumentScene {

    private static final Logger LOGGER = Logger.getLogger(CgUiPictureMontageScene.class.getName());

    private static final float SCALE = 2f;
    private static final int SETTLE = 120;
    private static final String SHOT = "row";

    private final String montage = System.getProperty("crystalgui.harness.montage", "stress");
    private final PictureMontages.Montage looks = PictureMontages.get(montage);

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
                * { box-sizing: border-box; }
                .page { color: #FFFFFF; display: flex; flex-direction: column; padding: 12px; gap: 0; width: 100%; height: 100%; background-color: #6B7078; }
                .line { display: flex; flex-direction: row; align-items: center; }
                .hidden { display: none; }
                .name { width: 76px; color: #FFFFFF; font-size: 11px; }
                .head { width: 104px; color: #FFFFFF; font-size: 11px; padding-left: 8px; }
                .cell { display: flex; flex-direction: column; width: 104px; height: 104px; align-items: center; justify-content: center; }
                .pic { width: 72px; height: 72px; overlay-size: contain; image-rendering: smooth; }
                .txt { font-size: 40px; font-weight: bold; color: #F0C040; }
                """);
        css.append(looks.sheet()).append('\n');
        String[] images = images();
        for (int i = 0; i < images.length && !looks.content(); i++) {
            css.append(".r").append(i).append(" .pic { overlay: ").append(source(images[i])).append("; }\n");
        }
        for (int k = 0; k < looks.size(); k++) {
            css.append(".pic.k").append(k).append(" { ").append(looks.css(k, "picture-shadow")).append(" }\n");
            css.append(".txt.k").append(k).append(" { ").append(looks.css(k, "text-shadow")).append(" }\n");
        }
        styles.addStylesheet(StyleSheet.parse(css.toString(), "the picture montage " + montage));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        UIElement page = new UIElement().addClass("page");
        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        header = new UIElement().addClass("line");
        header.append(new UIText("").addClass("name"));
        for (int k = 0; k < looks.size(); k++) header.append(new UIText(looks.name(k)).addClass("head"));
        page.append(header);
        String[] images = images();
        for (int i = 0; i < images.length; i++) {
            UIElement line = new UIElement().addClass("line").addClass("hidden").addClass("r" + i);
            line.append(new UIText(label(images[i])).addClass("name"));
            for (int k = 0; k < looks.size(); k++) {
                UIElement cell = new UIElement().addClass("cell").addClass("c" + k);
                UIElement pic = looks.content() ? new UIImage(source(images[i])) : new UIElement();
                cell.append(pic.addClass("pic").addClass("k" + k));
                line.append(cell);
            }
            rows.add(line);
            page.append(line);
        }
        UIElement text = new UIElement().addClass("line").addClass("hidden");
        text.append(new UIText("text").addClass("name"));
        for (int k = 0; k < looks.size(); k++) {
            UIElement cell = new UIElement().addClass("cell").addClass("c" + k);
            cell.append(new UIText("Wolf").addClass("txt").addClass("k" + k));
            text.append(cell);
        }
        rows.add(text);
        page.append(text);
        return page;
    }

    /** The pictures, one a row. */
    private static String[] images() {
        String flag = System.getProperty("crystalgui.harness.montage.images", "");
        if (flag.isBlank()) return PictureMontages.SHAPES;
        String[] ids = flag.split(",");
        for (int i = 0; i < ids.length; i++) ids[i] = ids[i].trim();
        return ids;
    }

    /** A row's picture as a CSS image. */
    private static String source(String id) {
        return id.startsWith("icon:") ? "icon(\"" + id.substring(5) + "\")" : "image(\"" + id + "\")";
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
            LOGGER.warning("[picture-montage] row " + row + " not captured: " + e);
        }
        row++;
        rowFrom = -1;
        if (row < rows.size()) return;
        String tag = System.getProperty("crystalgui.harness.montage.tag", "");
        HarnessCapture.write(stack(shots), dir, montage + (tag.isEmpty() ? "" : "-" + tag) + ".png");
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
