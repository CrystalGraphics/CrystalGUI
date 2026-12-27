package com.crystalgui.harness.scene;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/**
 * {@code image-animation} on an animated picture: {@code normal} and {@code running} play, {@code stopped} stays on the
 * first frame, and {@code paused} holds the frame it showed when the rule started to apply (a frame in, here).
 *
 * <p>Captures {@code image-animation-a} and {@code image-animation-b}; the playing pictures differ between them and the
 * held ones do not. {@code -Dcrystalgui.harness.imageAnimation.exit=true} ends the run after them.</p>
 */
public class CgUiImageAnimationScene extends UiDocumentScene {

    private static final String STYLES = """
            * { box-sizing: border-box; }
            .row { color: #FFFFFF; display: flex; flex-direction: row; flex-wrap: wrap; align-content: flex-start; gap: 16px; padding: 16px; }
            .cell { display: flex; flex-direction: column; gap: 6px; }
            .cell text { color: #E0E0E0; }
            .pic { width: 128px; height: 128px; background-color: #202830;
                   background-image: url("crystalgui:textures/gallery/bounce.gif"); background-size: contain;
                   background-repeat: no-repeat; background-position: center; }
            .running { image-animation: running; }
            .stopped { image-animation: stopped; }
            .held { image-animation: paused; }
            """;

    private UIElement later;

    @Override
    protected void style(StyleEngine styles) {
        styles.addStylesheet(StyleSheet.DEFAULT);
        styles.addStylesheet(StyleSheet.parse(STYLES, "the image-animation scene"));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        UIElement row = new UIElement().addClass("row");
        row.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        row.append(cell("normal", new UIElement().addClass("pic")));
        row.append(cell("running", new UIElement().addClass("pic").addClass("running")));
        row.append(cell("stopped", new UIElement().addClass("pic").addClass("stopped")));
        later = new UIElement().addClass("pic");
        row.append(cell("paused after 40 frames", later));
        return row;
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
        if (n == 40) document().execute(() -> later.addClass("held"));
        if (n == 60) ctx.getArtifactService().requestCapture("image-animation-a");
        if (n == 100) ctx.getArtifactService().requestCapture("image-animation-b");
        if (n == 110 && Boolean.getBoolean("crystalgui.harness.imageAnimation.exit")) finish();
    }
}
