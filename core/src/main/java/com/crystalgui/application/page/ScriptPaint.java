package com.crystalgui.application.page;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgui.application.page.script.api.Callback;
import com.crystalgui.application.page.script.api.PaintWorklet;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.render.image.CgUiPainter;
import com.crystalgui.render.image.PaintInput;

/**
 * A {@link PaintWorklet} a page's script registered, as a {@link CgUiPainter}. The script runs under its budget only
 * when the box's size, its colour, its arguments or the properties it asked for differ from every drawing kept; what it
 * drew is kept as shapes and replayed, so a frame that changes none of them runs no script.
 */
final class ScriptPaint implements CgUiPainter {

    /** What a drawing was made from. */
    private record Key(float width, float height, int color, List<String> arguments, List<String> properties) {
    }

    /** Drawings kept: one a size, argument and property set among the boxes this painter is used on. */
    private static final int KEPT = 32;

    private final String name;
    private final PaintWorklet worklet;
    /** Runs a handler of the script under its budget. */
    private final Consumer<Callback> run;
    private final Map<Key, List<ScriptCanvas.Shape>> kept = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, List<ScriptCanvas.Shape>> eldest) {
            return size() > KEPT;
        }
    };
    /** How many times the script ran: what a test reads against the frames. */
    private int ran;

    ScriptPaint(String name, PaintWorklet worklet, Consumer<Callback> run) {
        this.name = name;
        this.worklet = worklet;
        this.run = run;
    }

    @Override
    public void paint(CgCanvas canvas, float width, float height, int color) {
        paint(canvas, width, height, color, PaintInput.NONE);
    }

    @Override
    public synchronized void paint(CgCanvas canvas, float width, float height, int color, PaintInput input) {
        List<String> arguments = new ArrayList<>(input.arguments());
        for (int i = 0; i < input.arguments(); i++) arguments.add(input.argument(i));
        List<String> properties = new ArrayList<>();
        Map<String, String> read = new LinkedHashMap<>();
        for (String each : worklet.inputProperties()) {
            String value = input.property(each);
            properties.add(value);
            if (value != null) read.put(each, value);
        }
        Key key = new Key(width, height, color, arguments, properties);
        List<ScriptCanvas.Shape> shapes = kept.get(key);
        if (shapes == null) {
            ran++;
            ScriptCanvas.Recorder recorder = new ScriptCanvas.Recorder(width, height);
            recorder.text = false;
            run.accept(ignored -> worklet.paint(recorder, read, arguments));
            if (recorder.over) CrystalGuiCore.LOGGER.warn("[cgui] paint({}) drew over {} shapes and draws nothing", name,
                    com.crystalgui.application.page.script.api.Canvas.MAX_ITEMS);
            shapes = recorder.over ? List.of() : List.copyOf(recorder.shapes);
            kept.put(key, shapes);
        }
        ScriptCanvas.replay(canvas, shapes, () -> null);
    }

    @Override
    public List<String> inputArguments() {
        return worklet.inputArguments();
    }

    @Override
    public List<String> inputProperties() {
        return worklet.inputProperties();
    }

    /** How many times the script drew, as against the paints. */
    synchronized int ran() {
        return ran;
    }
}
