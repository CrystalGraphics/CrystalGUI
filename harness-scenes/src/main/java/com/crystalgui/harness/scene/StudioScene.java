package com.crystalgui.harness.scene;

import com.crystalgui.ui.dom.Attribute;
import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.InteractiveSceneLifecycle;
import com.crystalgraphics.harness.capture.HarnessCapture;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.gpu.resource.CgReadback;
import com.crystalgraphics.platform.rhi.resource.CgTextureView;
import com.crystalgui.gauntlet.studio.StudioHost;
import com.crystalgui.gauntlet.studio.StudioPlayer;
import com.crystalgui.screen.CgUiScreen;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The docs' picture studio on the harness: the same {@link StudioPlayer} that {@code crystalgui:studio} plays in
 * Minecraft, over the harness's desktop and no world. It takes the studio's jobs from {@code crystalgui.studio.folder}
 * and runs until {@code studio.py} sends its quit. Run {@code tools/studio/studio.py}, not this.
 *
 * <pre>{@code
 * ./gradlew :gl-debug-harness:runHarness --args="--mode=studio --width=2048 --height=1280" \
 *     -Dcrystalgui.studio.folder=build/studio -Dcrystalgui.ui.screenScale=2
 * }</pre>
 *
 * <p>Run with {@code -Dcrystalgui.ui.async=false -Dcrystalgui.ui.sequence=true} so a frame is a frame of every document.
 * What is behind the desktop is the harness's world, not Minecraft's: a picture that needs the game's is taken there.</p>
 */
public final class StudioScene implements InteractiveSceneLifecycle {
    /** For stages that show attributes: a stage can only set one some Java has declared. */
    static final Attribute<String> RARITY = Attribute.of("rarity", String.class, ""),
            ELEMENT = Attribute.of("element", String.class, "");


    private HarnessContext ctx;
    private StudioPlayer player;
    private boolean running = true;
    private int frames;
    private boolean started;

    private record Wanted(int x, int y, int width, int height, StudioHost.Pixels sink) {
    }

    /** Reads asked for since the last frame ended. */
    private final List<Wanted> wanted = new ArrayList<>();

    /** Copies each part as the frame left it; the pixels arrive frames later, and the GPU is not waited for. */
    private void read() {
        CgTextureView colour = ctx.getTarget().color();
        int total = ctx.getTarget().height();
        for (Wanted each : wanted) {
            try {
                // The texture's rows are bottom first
                CgReadback.texture(colour.texture(),
                        CgReadback.region(colour, each.x(), total - each.y() - each.height(), each.width(), each.height()),
                        new CgReadback.Sink() {
                            @Override
                            public void accept(ByteBuffer rgba) {
                                each.sink().accept(topDown(rgba, each.width(), each.height()));
                            }

                            @Override
                            public void failed(String reason) {
                                each.sink().failed(reason);
                            }
                        });
            } catch (RuntimeException broken) {
                each.sink().failed(broken.toString());
            }
        }
        wanted.clear();
    }

    /** Rows bottom first, RGBA, as {@code 0xRRGGBB}, rows top first. */
    private static int[] topDown(ByteBuffer rgba, int width, int height) {
        int[] out = new int[width * height];
        for (int row = 0; row < height; row++) {
            int from = (height - 1 - row) * width * 4;
            for (int column = 0; column < width; column++) {
                int i = from + column * 4;
                out[row * width + column] = (rgba.get(i) & 0xFF) << 16 | (rgba.get(i + 1) & 0xFF) << 8
                        | (rgba.get(i + 2) & 0xFF);
            }
        }
        return out;
    }

    @Override
    public void init(HarnessContext context) {
        ctx = context;
        // A picture run shares the harness's saved projects, and must not become what the editor reopens
        System.setProperty("crystalgui.projects.remember", "false");
        player = new StudioPlayer(new Harness());
        if (!player.init()) running = false;
        ctx.getUi().openAtStart(() -> { });
    }

    @Override
    public void render(HarnessContext context, FrameInfo frame) {
        frames++;
        if (frames % 300 == 0) System.out.println("[studio] frame " + frames + ": " + player.status());
        // The desktop is up from the first frame; the player takes it down and brings it back, so it only waits at the start
        if (!started && (frames < 3 || !CgUiScreen.isOpen() || !CgUiScreen.hasPainted())) return;
        started = true;
        if (player.ready()) player.tick(frame.getDeltaTime());
        // Open for the next job, which can be half an hour away: not a core spinning on frames of nothing
        if (player.waiting()) {
            try {
                Thread.sleep(16);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Override
    public void dispose() {
        if (player != null) player.end();
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public boolean uses3DCamera() {
        return true;
    }

    @Override
    public boolean shouldShutdownOnComplete() {
        return true;
    }

    private final class Harness implements StudioHost {

        @Override
        public int width() {
            return ctx.getViewport().getWidth();
        }

        @Override
        public int height() {
            return ctx.getViewport().getHeight();
        }

        @Override
        public void pixels(int x, int y, int width, int height, Pixels sink) {
            // The runner keeps one callback a frame, so a frame's reads are gathered and asked for together
            if (wanted.isEmpty()) ctx.getRuntimeServices().setPostRenderCallback(StudioScene.this::read);
            wanted.add(new Wanted(x, y, width, height, sink));
        }

        @Override
        public byte[] png(int[] pixels, int width, int height) throws IOException {
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            image.setRGB(0, 0, width, height, pixels, 0, width);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        }

        @Override
        public void screenshot(Path file) {
            ctx.getRuntimeServices().setPostRenderCallback(() -> {
                try {
                    HarnessCapture.write(HarnessCapture.image(ctx.getTarget()), file.getParent().toString(),
                            file.getFileName().toString());
                } catch (RuntimeException broken) {
                    System.out.println("[studio] couldn't photograph the failed shot: " + broken);
                }
            });
        }

        /** As the game's: the desktop is off the screen while the scene's commands run, so no screen is open to close. */
        @Override
        public void leaveDesktop() {
            CgUiScreen.holdHostPointer(false);
            if (CgUiScreen.isOpen()) CgUiScreen.close();
        }

        @Override
        public void enterDesktop() {
            CgUiScreen.open();
            CgUiScreen.holdHostPointer(true);
        }

        /** The scene's commands set a Minecraft world's time and weather; there is none here, so they are taken and ignored. */
        @Override
        public boolean command(String command) {
            return true;
        }

        @Override
        public void finish() {
            running = false;
        }

        @Override
        public void fail(String key, String why) {
            System.out.println("[studio] FAIL " + key + ": " + why);
            running = false;
        }

        @Override
        public void info(String key, String value) {
            System.out.println("[studio] " + key + " is " + value);
        }
    }
}
