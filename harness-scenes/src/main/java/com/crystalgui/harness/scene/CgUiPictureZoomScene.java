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
import com.crystalgui.viewport.CgUiViewport;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import java.util.Comparator;
import java.util.logging.Logger;
import javax.imageio.ImageIO;

/**
 * A star file and the warning icon, each with a stroke and a glow, drawn at a UI scale of 5 and cropped from one frame:
 * their edges at that size.
 *
 * <p>Captures the whole frame, then writes {@code <tag>.png} ({@code -Dcrystalgui.harness.pictureZoom.tag}, {@code latest} by default) to the scene's
 * output folder, then {@code compare.png}: every tag there, oldest first, one labelled row each. Ends itself.</p>
 */
public class CgUiPictureZoomScene extends UiDocumentScene {

    private static final Logger LOGGER = Logger.getLogger(CgUiPictureZoomScene.class.getName());

    private static final float ZOOM = 5f;
    private static final int MARGIN = 16, LABEL = 28;
    private static final String SHOT = "frame";

    /** The gallery's declarations, as {@code PicturesPage} and {@code .eg-picture} set them. */
    private static final String LOOK = "stroke-color: #1A0A40; stroke-width: 2px;"
            + " picture-shadow: 0 0 6px 2px #FFB020 plus-lighter;";
    private static final String STYLES = """
            * { box-sizing: border-box; }
            .page { color: #FFFFFF; display: flex; flex-direction: row; gap: 24px; padding: 16px; width: 100%%; height: 100%%; background-color: #26282B; }
            .sample { width: 72px; height: 72px; }
            .file { overlay: image("crystalgui:textures/gallery/star.png"); image-rendering: smooth; %s }
            .icon { overlay: icon("crystalgui:status/warning"); %s }
            """.formatted(LOOK, LOOK);

    private UIElement file, icon;
    private long readyAt = -1;

    @Override
    protected float scale() {
        return ZOOM;
    }

    @Override
    protected CgUiViewport.Threading threading() {
        return CgUiViewport.Threading.INLINE;
    }

    @Override
    protected void style(StyleEngine styles) {
        styles.addStylesheet(StyleSheet.parse(STYLES, "the picture zoom scene"));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        UIElement page = new UIElement().addClass("page");
        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        file = new UIElement().addClass("sample").addClass("file");
        icon = new UIElement().addClass("sample").addClass("icon");
        page.append(file);
        page.append(icon);
        return page;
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
        // Fields are built a few frames after the kernels are ready; 180 frames leaves room for both pictures and their blurred cells. The
        // capture runs after the frame is drawn whole, so its file is read a few frames later
        if (readyAt < 0) return;
        long n = frame.getFrameNumber();
        if (n == readyAt + 180) ctx.getArtifactService().requestCapture(SHOT);
        if (n != readyAt + 186) return;
        String dir = ctx.getOutputDir();
        try {
            BufferedImage screen = ImageIO.read(new File(dir, ctx.getOutputName() + "-" + SHOT + ".png"));
            BufferedImage a = zoom(screen, file), b = zoom(screen, icon);
            int gap = 20;
            BufferedImage out = new BufferedImage(a.getWidth() + gap + b.getWidth(), a.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, out.getWidth(), out.getHeight());
            g.drawImage(a, 0, 0, null);
            g.drawImage(b, a.getWidth() + gap, 0, null);
            g.dispose();
            String tag = System.getProperty("crystalgui.harness.pictureZoom.tag", "latest");
            HarnessCapture.write(out, dir, tag + ".png");
            compare(new File(dir), ctx.getOutputName() + "-" + SHOT + ".png");
        } catch (Exception e) {
            LOGGER.warning("[picture-zoom] not written: " + e);
        }
        finish();
    }

    /** {@code e}'s box and {@link #MARGIN} around it, in window pixels, cut from {@code screen}. */
    private static BufferedImage zoom(BufferedImage screen, UIElement e) {
        float x = 0f, y = 0f;
        for (UIElement n = e; n != null && n.box() != null; n = n.parent() instanceof UIElement p ? p : null) {
            x += n.box().x();
            y += n.box().y();
        }
        Box box = e.box();
        int px = Math.round((x - MARGIN) * ZOOM), py = Math.round((y - MARGIN) * ZOOM);
        int w = Math.round((box.width() + 2 * MARGIN) * ZOOM), h = Math.round((box.height() + 2 * MARGIN) * ZOOM);
        return screen.getSubimage(px, py, Math.min(w, screen.getWidth() - px), Math.min(h, screen.getHeight() - py));
    }

    /** Every tag in {@code dir}, oldest first, each under its name: {@code compare.png}. */
    private static void compare(File dir, String shot) {
        File[] tags = dir.listFiles((d, n) -> n.endsWith(".png") && !n.equals("compare.png") && !n.equals(shot));
        if (tags == null || tags.length == 0) return;
        Arrays.sort(tags, Comparator.comparingLong(File::lastModified));
        try {
            BufferedImage[] rows = new BufferedImage[tags.length];
            int w = 0, h = 0;
            for (int i = 0; i < tags.length; i++) {
                rows[i] = ImageIO.read(tags[i]);
                w = Math.max(w, rows[i].getWidth());
                h += rows[i].getHeight() + LABEL;
            }
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, w, h);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
            int y = 0;
            for (int i = 0; i < tags.length; i++) {
                g.setColor(Color.WHITE);
                g.drawString(tags[i].getName().replace(".png", ""), 8, y + LABEL - 7);
                g.drawImage(rows[i], 0, y + LABEL, null);
                y += rows[i].getHeight() + LABEL;
            }
            g.dispose();
            HarnessCapture.write(out, dir.getPath(), "compare.png");
        } catch (Exception e) {
            LOGGER.warning("[picture-zoom] compare.png not written: " + e);
        }
    }
}
