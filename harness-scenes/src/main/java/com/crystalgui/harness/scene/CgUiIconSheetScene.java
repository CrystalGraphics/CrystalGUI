package com.crystalgui.harness.scene;

import com.crystalgraphics.api.paint.brush.CgBrush;
import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.InteractiveSceneLifecycle;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.render.stage.CgRenderStage;
import com.crystalgraphics.render.stage.CgStageFrame;
import com.crystalgraphics.svg.SvgPicture;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.CgUiRenderer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * SVG files compared side by side, from any folder, on the backgrounds they are used on.
 *
 * <pre>{@code
 * -Dcrystalgui.iconsheet=sheet.txt      # what to draw
 * -Dcrystalgui.iconsheet.name=before    # the capture's name
 * }</pre>
 *
 * <p>The list's lines, with tabs between the fields. A file that is {@code -} leaves its space empty:</p>
 * <pre>{@code
 * text   <x> <y> <size> <argb> <words>
 * fill   <x> <y> <width> <height> <argb>
 * icon   <x> <y> <size> <argb> <file.svg>
 * }</pre>
 */
public class CgUiIconSheetScene implements InteractiveSceneLifecycle {

    private record Item(String kind, float x, float y, float w, float h, int argb, String words, SvgPicture picture) {
    }

    private final List<Item> items = new ArrayList<>();
    private final CgUiRenderer.View view = CgUiRenderer.openView();
    private CgRenderStage.Registration screen;
    private boolean running = true;

    @Override
    public void init(HarnessContext ctx) {
        try {
            for (String line : Files.readAllLines(Path.of(System.getProperty("crystalgui.iconsheet")))) {
                String[] f = line.split("\t");
                if (f.length < 5) continue;
                float x = Float.parseFloat(f[1]), y = Float.parseFloat(f[2]), size = Float.parseFloat(f[3]);
                switch (f[0]) {
                    case "text" -> items.add(new Item("text", x, y, size, size, argb(f[4]), f[5], null));
                    case "fill" -> items.add(new Item("fill", x, y, size, Float.parseFloat(f[4]), argb(f[5]), null, null));
                    case "icon" -> {
                        String svg = Files.readString(Path.of(f[5]));
                        items.add(new Item("icon", x, y, size, size, argb(f[4]), null, SvgPicture.parse(svg)));
                    }
                    default -> throw new IllegalArgumentException(line);
                }
            }
        } catch (java.io.IOException unreadable) {
            throw new java.io.UncheckedIOException(unreadable);
        }
        screen = CgRenderStage.SCREEN.register(CgRenderStage.SCREEN_WIDGETS, this::paint);
    }

    private static int argb(String hex) {
        return (int) Long.parseLong(hex, 16);
    }

    private void paint(CgStageFrame stage) {
        CgUiPaintContext paint = view.paintContext();
        paint.recordFrame(stage.width(), stage.height());
        for (Item item : items) if (item.kind.equals("fill")) paint.canvas().fill(item.x, item.y, item.w, item.h, item.argb);
        for (Item item : items) {
            if (!item.kind.equals("icon")) continue;
            // Fitted from its own box, as a widget fits it: one is 16 units and another 24
            float scale = Math.min(item.w / item.picture.width(), item.h / item.picture.height());
            float w = item.picture.width() * scale, h = item.picture.height() * scale;
            paint.canvas().image(CgBrush.svg(item.picture).color(item.argb),
                    item.x + (item.w - w) / 2f, item.y + (item.h - h) / 2f, w, h);
        }
        for (Item item : items) {
            if (!item.kind.equals("text")) continue;
            paint.canvas().textDraw().at(item.x, item.y).text(item.words).color(item.argb)
                    .font(paint.getFont().atSize((int) item.w)).submit();
        }
        view.presenter().present(stage, paint.seal());
    }

    @Override
    public void render(HarnessContext ctx, FrameInfo frame) {
        if (frame.getFrameNumber() == 5) ctx.getArtifactService().requestCapture(System.getProperty("crystalgui.iconsheet.name", "sheet"));
        if (frame.getFrameNumber() >= 8) running = false;
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public boolean shouldShutdownOnComplete() {
        return true;
    }

    @Override
    public boolean uses3DCamera() {
        return false;
    }

    @Override
    public void dispose() {
        if (screen != null) screen.close();
        view.close();
    }
}
