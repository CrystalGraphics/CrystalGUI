package com.crystalgui.gauntlet.studio;

import com.crystalgraphics.platform.io.CgAtomicFile;
import com.crystalgui.core.CrystalGuiCore;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * The studio's output, written on a thread of its own in the order it was asked for, so a file that says others are
 * ready (a card's {@code .done}, a job's {@code result.json}) is written after them.
 *
 * <pre>{@code
 * StudioFiles files = new StudioFiles();
 * files.pixels(out.resolve("a.rgb"), pixels, width, height);   // "CGRW", width, height, then RGB, rows top first
 * files.text(out.resolve("a.done"), json);
 * files.close();                                               // waits for what was asked
 * }</pre>
 */
final class StudioFiles {

    private static final int MAGIC = 0x43475257;

    // One thread keeps the order; a full queue makes the game wait rather than hold every frame in memory
    private final ThreadPoolExecutor writer = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(64), task -> {
        Thread thread = new Thread(task, "studio-writer");
        thread.setDaemon(true);
        return thread;
    }, (task, pool) -> {
        try {
            pool.getQueue().put(task);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    });
    private volatile String failure = "";

    /** {@code pixels} are {@code 0xRRGGBB}, alpha ignored; the array is the writer's from here. */
    void pixels(Path file, int[] pixels, int width, int height) {
        run(file, () -> {
            ByteBuffer out = ByteBuffer.allocate(12 + width * height * 3);
            out.putInt(MAGIC).putInt(width).putInt(height);
            byte[] bytes = out.array();
            int at = 12;
            for (int i = 0; i < width * height; i++) {
                int pixel = pixels[i];
                bytes[at++] = (byte) (pixel >> 16);
                bytes[at++] = (byte) (pixel >> 8);
                bytes[at++] = (byte) pixel;
            }
            return bytes;
        });
    }

    void text(Path file, String text) {
        run(file, () -> text.getBytes(StandardCharsets.UTF_8));
    }

    private interface Content {
        byte[] bytes();
    }

    private void run(Path file, Content content) {
        if (!failure.isEmpty()) throw new StudioFault(failure);
        writer.execute(() -> {
            try {
                Files.createDirectories(file.getParent());
                CgAtomicFile.write(file, content.bytes());
            } catch (IOException | RuntimeException failed) {
                failure = "couldn't write " + file + ": " + failed;
                CrystalGuiCore.LOGGER.error("[studio] {}", failure);
            }
        });
    }

    void close() {
        writer.shutdown();
        try {
            writer.awaitTermination(30, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
