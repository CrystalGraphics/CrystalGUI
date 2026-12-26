package com.crystalgui.harness.scene.conformance;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Tests judged against the pages they name, as a browser's reftests are: every {@code rel=mismatch} page must look
 * different, and one {@code rel=match} page, where there are any, the same, each within what the test's {@code fuzzy}
 * line allows. Pictures arrive in any order; a test waits for its references, and a reference is dropped once every test
 * that names it has been judged, so a manifest keeps them close together.
 *
 * <pre>{@code
 * references.expect(test, "=40:0,0,0,0;!41:0,2,0,100");   // from the manifest, before anything is drawn
 * references.drawn(index, pixels, frames, false).forEach(...);   // any thread; the tests this one completes
 * }</pre>
 */
final class References {

    /** A letter drawn from another place in the glyph atlas moves a few of its edge pixels by one level. */
    private static final int NEAR_DIFFERENCE = 1, NEAR_PIXELS = 16;

    /** How one page must compare: the fuzzy ranges are of the largest channel difference and of the pixels that differ. */
    record Want(int page, boolean match, int minDifference, int maxDifference, int minPixels, int maxPixels) {
    }

    /**
     * A test's verdict: whether it passed, and how many pixels differ from the first page it names. {@code near}: it
     * failed by no more than glyph placement can move, or a picture it rests on was taken with stand-in glyphs, so it
     * is worth drawing again.
     */
    record Judged(int test, boolean passed, boolean near, int differs, int frames, int[] pixels, String missing) {
    }

    private record Picture(byte[] deflated, int frames, boolean stoodIn) {
    }

    private final Map<Integer, List<Want>> wants = new HashMap<>();
    private final Map<Integer, List<Integer>> wantedBy = new HashMap<>();
    private final Map<Integer, Picture> pages = new HashMap<>(), waiting = new HashMap<>();
    private final Set<Integer> lost = new HashSet<>();
    /** How many tests have yet to use each page. */
    private final Map<Integer, Integer> uses = new HashMap<>();

    synchronized void expect(int test, String spec) {
        List<Want> list = new ArrayList<>();
        for (String each : spec.split(";")) {
            String[] part = each.substring(1).split("[:,]");
            Want want = new Want(Integer.parseInt(part[0]), each.charAt(0) == '=', Integer.parseInt(part[1]),
                    Integer.parseInt(part[2]), Integer.parseInt(part[3]), Integer.parseInt(part[4]));
            list.add(want);
            wantedBy.computeIfAbsent(want.page(), k -> new ArrayList<>()).add(test);
            uses.merge(want.page(), 1, Integer::sum);
        }
        wants.put(test, list);
    }

    boolean isTest(int index) {
        return wants.containsKey(index);
    }

    boolean isReference(int index) {
        return wantedBy.containsKey(index);
    }

    /** Takes a page's picture and gives the tests that can now be judged. */
    List<Judged> drawn(int index, int[] pixels, int frames, boolean stoodIn) {
        Picture picture = new Picture(deflate(pixels), frames, stoodIn);
        List<Integer> ready = new ArrayList<>();
        synchronized (this) {
            if (wants.containsKey(index)) {
                waiting.put(index, picture);
                ready.add(index);
            }
            if (wantedBy.containsKey(index)) {
                pages.put(index, picture);
                ready.addAll(wantedBy.get(index));
            }
        }
        return judge(ready);
    }

    /** A page that will never have a picture: the tests naming it fail. */
    List<Judged> lost(int index) {
        List<Integer> ready;
        synchronized (this) {
            lost.add(index);
            ready = new ArrayList<>(wantedBy.getOrDefault(index, List.of()));
        }
        return judge(ready);
    }

    private List<Judged> judge(List<Integer> tests) {
        List<Judged> judged = new ArrayList<>();
        for (int test : tests) {
            Picture own;
            List<Want> list;
            List<Picture> others = new ArrayList<>();
            String missing = null;
            // Taken out under the lock, compared outside it: a test is judged by one thread
            synchronized (this) {
                own = waiting.get(test);
                list = wants.get(test);
                if (own == null) continue;
                boolean all = true;
                for (Want want : list) {
                    if (lost.contains(want.page())) missing = "a page it names never drew";
                    else if (!pages.containsKey(want.page())) all = false;
                    else others.add(pages.get(want.page()));
                }
                if (!all && missing == null) continue;
                waiting.remove(test);
                for (Want want : list) {
                    if (uses.merge(want.page(), -1, Integer::sum) == 0) pages.remove(want.page());
                }
            }
            int[] pixels = inflate(own.deflated());
            if (missing != null) {
                judged.add(new Judged(test, false, false, 0, own.frames(), pixels, missing));
                continue;
            }
            boolean anyMatch = false, matched = false, told = true, near = false;
            boolean stoodIn = own.stoodIn() || others.stream().anyMatch(Picture::stoodIn);
            int differs = 0;
            for (int i = 0; i < list.size(); i++) {
                Want want = list.get(i);
                int[] other = inflate(others.get(i).deflated());
                int most = 0, count = 0;
                for (int p = 0; p < pixels.length; p++) {
                    int a = pixels[p], b = other[p];
                    if (a == b) continue;
                    count++;
                    most = Math.max(most, Math.max(Math.abs((a >> 16 & 255) - (b >> 16 & 255)),
                            Math.max(Math.abs((a >> 8 & 255) - (b >> 8 & 255)), Math.abs((a & 255) - (b & 255)))));
                }
                if (i == 0) differs = count;
                // wptrunner's rule
                boolean same = count == 0 && want.minPixels() == 0 || most == 0 && want.minDifference() == 0
                        || most >= want.minDifference() && most <= want.maxDifference()
                        && count >= want.minPixels() && count <= want.maxPixels();
                if (want.match()) {
                    anyMatch = true;
                    matched |= same;
                    near |= most <= NEAR_DIFFERENCE && count <= NEAR_PIXELS;
                } else {
                    told &= !same;
                }
            }
            boolean passed = told && (!anyMatch || matched);
            judged.add(new Judged(test, passed, !passed && (stoodIn || told && near), differs, own.frames(), pixels, null));
        }
        return judged;
    }

    private static byte[] deflate(int[] pixels) {
        ByteBuffer bytes = ByteBuffer.allocate(pixels.length * 4);
        bytes.asIntBuffer().put(pixels);
        Deflater deflater = new Deflater(Deflater.BEST_SPEED);
        deflater.setInput(bytes.array());
        deflater.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream(4096);
        byte[] chunk = new byte[65536];
        while (!deflater.finished()) out.write(chunk, 0, deflater.deflate(chunk));
        deflater.end();
        return out.toByteArray();
    }

    private static int[] inflate(byte[] deflated) {
        byte[] bytes = new byte[Comparison.WIDTH * Comparison.HEIGHT * 4];
        Inflater inflater = new Inflater();
        inflater.setInput(deflated);
        try {
            for (int at = 0; at < bytes.length && !inflater.finished(); ) at += inflater.inflate(bytes, at, bytes.length - at);
        } catch (DataFormatException broken) {
            throw new IllegalStateException(broken);
        } finally {
            inflater.end();
        }
        int[] pixels = new int[Comparison.WIDTH * Comparison.HEIGHT];
        ByteBuffer.wrap(bytes).asIntBuffer().get(pixels);
        return pixels;
    }
}
