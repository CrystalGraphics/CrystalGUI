package com.crystalgui.harness.scene.conformance;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

import javax.imageio.ImageIO;

/**
 * Test pictures on disk, at 800 by 600. Both are many times faster than {@link ImageIO}: a picture read once is kept
 * beside its PNG as runs of one colour, and a test picture is mostly runs.
 *
 * <pre>{@code
 * int[] rgb = Pictures.read(Path.of("chrome/t12.png"));   // makes chrome/t12.png.runs the first time
 * Pictures.writePng(Path.of("out/t12.png"), rgb);
 * }</pre>
 */
final class Pictures {

    private static final int WIDTH = Comparison.WIDTH, HEIGHT = Comparison.HEIGHT;

    private Pictures() {
    }

    /** RGB, top row first. */
    static int[] read(Path png) throws IOException {
        Path runs = png.resolveSibling(png.getFileName() + ".runs");
        if (Files.exists(runs) && Files.getLastModifiedTime(runs).compareTo(Files.getLastModifiedTime(png)) >= 0) {
            ByteBuffer in = ByteBuffer.wrap(Files.readAllBytes(runs));
            int[] pixels = new int[WIDTH * HEIGHT];
            for (int at = 0; in.hasRemaining(); ) {
                int end = at + in.getInt();
                Arrays.fill(pixels, at, end, in.getInt());
                at = end;
            }
            return pixels;
        }
        BufferedImage image = ImageIO.read(png.toFile());
        int[] pixels = image.getRGB(0, 0, WIDTH, HEIGHT, null, 0, WIDTH);
        for (int i = 0; i < pixels.length; i++) pixels[i] &= 0xFFFFFF;
        keep(runs, pixels);
        return pixels;
    }

    private static void keep(Path runs, int[] pixels) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        for (int from = 0, to; from < pixels.length; from = to) {
            for (to = from + 1; to < pixels.length && pixels[to] == pixels[from]; to++) {
            }
            out.writeInt(to - from);
            out.writeInt(pixels[from]);
        }
        // Moved into place: two workers may want the same reference at once
        Path part = Files.createTempFile(runs.getParent(), "runs", ".part");
        Files.write(part, bytes.toByteArray());
        Files.move(part, runs, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /** An RGB PNG, unfiltered and lightly compressed. */
    static void writePng(Path png, int[] pixels) throws IOException {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        Deflater deflater = new Deflater(Deflater.BEST_SPEED);
        try (DeflaterOutputStream zip = new DeflaterOutputStream(data, deflater)) {
            byte[] row = new byte[1 + WIDTH * 3];
            for (int y = 0; y < HEIGHT; y++) {
                for (int x = 0, at = 1; x < WIDTH; x++) {
                    int rgb = pixels[y * WIDTH + x];
                    row[at++] = (byte) (rgb >> 16);
                    row[at++] = (byte) (rgb >> 8);
                    row[at++] = (byte) rgb;
                }
                zip.write(row);
            }
        } finally {
            deflater.end();
        }
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(file);
        out.writeLong(0x89504E470D0A1A0AL);
        byte[] header = ByteBuffer.allocate(13).putInt(WIDTH).putInt(HEIGHT).put((byte) 8).put((byte) 2).array();
        chunk(out, "IHDR", header);
        chunk(out, "IDAT", data.toByteArray());
        chunk(out, "IEND", new byte[0]);
        Files.write(png, file.toByteArray());
    }

    private static void chunk(DataOutputStream out, String type, byte[] data) throws IOException {
        byte[] name = {(byte) type.charAt(0), (byte) type.charAt(1), (byte) type.charAt(2), (byte) type.charAt(3)};
        CRC32 crc = new CRC32();
        crc.update(name);
        crc.update(data);
        out.writeInt(data.length);
        out.write(name);
        out.write(data);
        out.writeInt((int) crc.getValue());
    }
}
