package com.crystalgui.widget.image;

import com.crystalgraphics.media.image.codec.CgImageFormat;
import com.crystalgraphics.media.image.codec.CgImageTypes;
import com.crystalgraphics.media.image.frames.CgImageFrames;
import com.crystalgraphics.media.image.codec.CgDecodeRequest;
import com.crystalgraphics.media.image.codec.CgImageCaps;
import com.crystalgraphics.media.image.codec.CgImageCodecs;
import com.crystalgraphics.media.image.codec.CgImageException;
import com.crystalgraphics.media.image.codec.CgImageInfo;
import com.crystalgraphics.media.image.codec.png.CgPngEncoder;
import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.job.progress.CgProgressState;
import com.crystalgraphics.platform.CgFileDialog;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.image.ImageRules;
import com.crystalgui.core.image.SquareCrop;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.ui.input.keymap.KeyStroke;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.ui.service.LinkedPicture;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.TransferPicture;
import com.crystalgui.ui.service.TransferProvider;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.ui.service.UiFileDialog;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.display.ProgressBar;
import com.crystalgui.widget.display.UIImage;
import com.crystalgui.widget.text.UIText;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * A page for choosing a square picture: drop one on it, paste one or pick a file, move and zoom it under the frame, and take the
 * result. It fills whatever it is put in. Its tag is {@code imagepicker}, styled by {@code widgets/image-picker.css}.
 *
 * <pre>{@code
 * ImagePicker picker = new ImagePicker(ImageRules.ICON);
 * picker.onPicked.connect(picked -> save("icon." + picked.extension(), picked.bytes()));
 * picker.onCancelled.connect(this::closePage);
 * page.append(picker);
 * document.focus().requestFocus(picker);     // so Ctrl+V reaches it
 * }</pre>
 *
 * <ul>
 *   <li>It takes files, copied pictures, a picture's address and SVG markup, from a drop or a paste. An address is
 *       downloaded ({@link LinkedPicture}), with a bar saying how far it is.</li>
 *   <li>A still picture is cut to the frame and scaled to at most the rules' largest side, then saved as PNG, so a
 *       screenshot is never too big. One already square and small enough is kept byte for byte.</li>
 *   <li>A moving picture and an SVG are kept as they are, so they must already keep the rules.</li>
 *   <li>Files dropped from another program arrive only where the host takes them
 *       ({@code CgDragDrop}); pasting works everywhere.</li>
 * </ul>
 */
public class ImagePicker extends UIElement {

    public static final Name NAME = Name.of("imagepicker");
    /** A picture is loaded and shown. */
    public static final String CHOSEN_STATE = "chosen";
    /** What is chosen is kept as it is, so there is nothing to move or zoom. */
    public static final String FIXED_STATE = "fixed";
    /** A pasted address is being downloaded. */
    public static final String FETCHING_STATE = "fetching";
    /** The last thing brought was refused; the line under the rules says why. */
    public static final String REFUSED_STATE = "refused";

    /** The largest side a preview is shown at: a screenshot's own pixels are more than the page draws. */
    private static final int PREVIEW_SIDE = 1024;
    private static final float MAX_ZOOM = 8f;
    private static final List<String> COMMON_FORMATS = List.of("PNG", "JPEG", "GIF", "WebP", "AVIF", "SVG");

    public final Signal.Value<PickedImage> onPicked = new Signal.Value<>();
    public final Signal.Action onCancelled = new Signal.Action();

    private final ImageRules rules;
    private final UIElement well = part("image-picker-well");
    private final UIText refused = text("", "image-picker-refusal");
    private final UIText fetching = text("", "image-picker-fetching-name");
    private final ProgressBar fetched = new ProgressBar();
    private final UIText fetchedBytes = text("", "image-picker-note");
    private final UIElement cropRow = part("image-picker-crop-row");
    private final UIElement stage = part("image-picker-stage");
    private final UIElement hole = part("image-picker-hole");
    private final UIImage picture = new UIImage();
    private final Thumb preview = new Thumb();
    private final UIElement zoomRow = part("image-picker-zoom");
    private final Slider zoom = new Slider();
    private final Button another = new Button("Choose another");
    private final Button use = new Button("Use picture");

    @Nullable
    private Loaded loaded;
    @Nullable
    private LinkedPicture.Download download;
    @Nullable
    private Connection following;
    /** The frame's centre, in the picture's own pixels. */
    private float centreX, centreY;

    /** A picture read and ready to show. {@code rgba} is null where the file is kept as it is. */
    private record Loaded(String name, String extension, byte[] file, int width, int height, @Nullable byte[] rgba,
                          String preview, boolean original) {
    }

    private record Read(@Nullable Loaded loaded, @Nullable String refusal) {
    }

    public ImagePicker(ImageRules rules) {
        super(NAME);
        this.rules = rules;
        setFocusPolicy(FocusPolicy.CLICK_NOT_TABBABLE);
        buildWell();
        buildCrop();
        buildFoot();

        TransferProvider.of(TransferFiles.class, "Paste picture", this::take).on(this);
        TransferProvider.of(TransferPicture.class, "Paste picture", this::take).on(this);
        TransferProvider.of(String.class, "Paste SVG", this::take).on(this);
        onKeyDown.connect(event -> {
            if (event.getKeyCode() != CgKeyCodes.KEY_V || !CgModifiers.hasCtrl(event.getModifiers())) return;
            paste();
            event.stopPropagation();
        });
    }

    /** Asks for a picture with the system's dialog, and takes it as a drop of that file. */
    private void chooseFile() {
        UiFileDialog.show(CgFileDialog.file().title("Choose a Picture").filter("Pictures", CgImageTypes.globs()).filter("All files", "*.*"),
                chosen -> take(new TransferFiles(chosen, false)));
    }

    /** Takes what is on the clipboard, as Ctrl+V does. */
    public void paste() {
        UiClipboard.process().pasteOr(this, () -> refuse("The clipboard holds no picture."));
    }

    @Override
    public boolean claimsKey(int key, char typed, int modifiers) {
        return key == CgKeyCodes.KEY_V && CgModifiers.hasCtrl(modifiers) || super.claimsKey(key, typed, modifiers);
    }

    private void buildWell() {
        well.append(part("image-picker-glyph"));
        well.append(text("Drop a picture here", "image-picker-title"));
        UIElement ways = part("image-picker-ways");
        if (CgFileDialog.isAvailable()) {
            Button choose = new Button("Choose file\u2026");
            choose.addClass("image-picker-choose");
            choose.onPressed.connect(this::chooseFile);
            ways.append(choose);
        }
        Button paste = new Button("Paste");
        paste.addClass("image-picker-paste");
        paste.append(text(KeyStroke.parse("Mod+V").toString(), "image-picker-key"));
        paste.onPressed.connect(this::paste);
        ways.append(paste);
        well.append(ways);
        UIElement wait = part("image-picker-fetching");
        wait.append(fetching);
        wait.append(fetched);
        wait.append(fetchedBytes);
        Button stop = new Button("Stop");
        stop.addClass("image-picker-stop");
        stop.onPressed.connect(this::clear);
        wait.append(stop);
        well.append(wait);
        well.append(refused);
        well.append(formats());
        well.append(text("At least " + rules.minSide() + " px, up to " + (rules.maxBytes() >> 20) + " MB",
                "image-picker-limits"));
        append(well);
    }

    /** A tag for each format taken: the ones people meet most first, the rest as the engine lists them. */
    private UIElement formats() {
        List<String> titles = new ArrayList<>();
        for (CgImageFormat format : CgImageFormat.values()) titles.add(format.title());
        titles.add("SVG");
        titles.sort(Comparator.comparingInt(title -> {
            int at = COMMON_FORMATS.indexOf(title);
            return at < 0 ? COMMON_FORMATS.size() : at;
        }));
        UIElement formats = part("image-picker-formats");
        for (String title : titles) formats.append(text(title, "image-picker-format"));
        return formats;
    }

    private void buildCrop() {
        UIElement anchor = part("image-picker-anchor");
        picture.addClass("image-picker-picture");
        picture.setHitTest(false);
        anchor.setHitTest(false);
        hole.setHitTest(false);
        anchor.append(picture);
        stage.append(anchor);
        stage.append(hole);
        stage.onMouseDown.connect(event -> {
            if (event.getButtonId() != CgMouseCodes.LEFT_BUTTON || movable() == null) return;
            drag(event.getPosition().x(), event.getPosition().y());
            event.stopPropagation();
        });
        stage.onMouseScroll.connect(event -> {
            if (movable() == null) return;
            zoom.setValue(zoom.getValue() * (event.getScroll() > 0 ? 1.1f : 1 / 1.1f));
            event.preventDefault();
            event.stopPropagation();
        });
        cropRow.append(stage);

        // What it will look like, laid over a corner of the stage
        cropRow.append(preview.frame);
        append(cropRow);
    }

    private void buildFoot() {
        UIElement foot = part("image-picker-foot");
        zoom.setRange(1f, MAX_ZOOM);
        zoom.onValueChanged.connect(value -> place());
        zoomRow.append(zoomStep("image-picker-zoom-out", 1 / 1.25f));
        zoomRow.append(zoom);
        zoomRow.append(zoomStep("image-picker-zoom-in", 1.25f));
        foot.append(zoomRow);
        Button cancel = new Button("Cancel");
        cancel.addClass("image-picker-cancel");
        cancel.onPressed.connect(onCancelled::emit);
        another.addClass("image-picker-another");
        another.onPressed.connect(this::clear);
        use.addClass("image-picker-use");
        use.onPressed.connect(this::pick);
        foot.append(cancel);
        foot.append(another);
        foot.append(use);
        append(foot);
    }

    private Button zoomStep(String name, float by) {
        Button step = new Button("");
        step.addClass(name);
        step.onPressed.connect(() -> zoom.setValue(zoom.getValue() * by));
        return step;
    }

    /** Back to the empty well. */
    public void clear() {
        stopFetching();
        loaded = null;
        setState(CHOSEN_STATE, false);
        setState(FIXED_STATE, false);
        setState(REFUSED_STATE, false);
        refused.setText("");
    }

    private void refuse(String why) {
        clear();
        setState(REFUSED_STATE, true);
        refused.setText(why);
    }

    // ── What arrives ────────────────────────────────────────────────────────

    /**
     * Takes the first of {@code files} as a drop on the page does, for whatever catches one before the page is up.
     *
     * <pre>{@code
     * TransferProvider.of(TransferFiles.class, "Paste picture", files -> openPicker().take(files)).on(button);
     * }</pre>
     */
    public void take(TransferFiles files) {
        if (files.files().isEmpty()) return;
        stopFetching();
        Path file = files.files().get(0);
        String name = String.valueOf(file.getFileName());
        int dot = name.lastIndexOf('.');
        String extension = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!CgImageTypes.isPicture(name)) {
            refuse(name + " is not a picture this can read.");
            return;
        }
        read(() -> {
            try {
                String tooBig = rules.sizeRefusal(Files.size(file));
                if (tooBig != null) return new Read(null, name + " " + tooBig + ".");
                return read(name, extension, Files.readAllBytes(file));
            } catch (IOException unreadable) {
                return new Read(null, name + " cannot be read.");
            }
        });
    }

    /** Takes a copied picture, as pasting it on the page does. */
    public void take(TransferPicture copied) {
        stopFetching();
        read(() -> {
            try {
                return read("Pasted picture", "png", copied.png());
            } catch (IllegalArgumentException broken) {
                return new Read(null, "What was pasted is not a picture.");
            }
        });
    }

    /** Takes a picture's address or SVG markup, as pasting it on the page does. */
    public void take(String text) {
        if (LinkedPicture.is(text)) {
            fetch(text);
            return;
        }
        stopFetching();
        String markup = text.trim();
        if (!markup.startsWith("<") || !markup.contains("<svg")) {
            refuse("That is text, not a picture.");
            return;
        }
        read(() -> read("Pasted drawing", "svg", markup.getBytes(StandardCharsets.UTF_8)));
    }

    // ── An address ──────────────────────────────────────────────────────────

    private void fetch(String link) {
        clear();
        setState(FETCHING_STATE, true);
        fetching.setText("Downloading\u2026");
        fetchedBytes.setText("");
        fetched.setFraction(-1f);
        download = LinkedPicture.fetch(CgJobKey.of(this, "link"), link,
                picture -> {
                    endFetching();
                    read(() -> read(picture.fileName(), picture.extension(), picture.file()));
                },
                why -> {
                    endFetching();
                    refuse(why);
                });
        UIDocument document = document();
        if (document != null) following = document.scheduler().every(this, delta -> follow());
    }

    private void follow() {
        if (download == null) return;
        // Stopped from the status bar: neither callback runs
        if (download.isCancelled()) {
            endFetching();
            return;
        }
        CgProgressState now = download.progress();
        // Known from the site's header, or once that much has come
        String tooBig = rules.sizeRefusal(Math.max(now.total(), now.done()));
        if (tooBig != null) {
            refuse("That picture " + tooBig + ".");
            return;
        }
        fetching.setText(now.what());
        fetched.setFraction(now.fraction());
        String amount = now.summary();
        fetchedBytes.setText(amount == null ? "" : amount);
    }

    private void stopFetching() {
        boolean running = download != null;
        endFetching();
        if (running) JobScheduler.shared().cancel(CgJobKey.of(this, "link"));
    }

    private void endFetching() {
        download = null;
        if (following != null) following.disconnect();
        following = null;
        setState(FETCHING_STATE, false);
    }

    @Override
    protected void disconnected() {
        super.disconnected();
        stopFetching();
    }

    private void read(Supplier<Read> work) {
        JobScheduler.shared()
                .job(CgJobKey.of(this, "read"), CgJobLane.INTERACTIVE, context -> work.get())
                .onDone(this::show)
                .submit();
    }

    /** Off the frame: decoding and re-encoding a screenshot takes tens of milliseconds. */
    private Read read(String name, String extension, byte[] file) {
        String tooBig = rules.sizeRefusal(file.length);
        if (tooBig != null) return new Read(null, name + " " + tooBig + ".");
        if (CgImageTypes.isSvg("." + extension)) {
            String address = new PickedImage("svg", file).address();
            return new Read(new Loaded(name, "svg", file, 0, 0, null, address, true), null);
        }
        try {
            CgDecodeRequest request = CgDecodeRequest.of(name).caps(CgImageCaps.strict());
            CgImageInfo info = CgImageCodecs.info(file, request);
            // The bytes say what it is, whatever the file is called
            String format = info.format().extensions().get(0);
            if (info.animated()) {
                String why = rules.refusal(info);
                if (why != null) return new Read(null, name + " " + why + ". A moving picture is used as it is.");
                return new Read(new Loaded(name, format, file, info.width(), info.height(), null,
                        new PickedImage(format, file).address(), true), null);
            }
            if (Math.min(info.width(), info.height()) < rules.minSide()) {
                return new Read(null, name + " is " + info.width() + " \u00d7 " + info.height() + ", under "
                        + rules.minSide() + " on a side.");
            }
            CgImageFrames frames = CgImageCodecs.decode(file, request).frames();
            ByteBuffer pixels = frames.pixels(0).duplicate();
            byte[] rgba = new byte[pixels.remaining()];
            pixels.get(rgba);
            boolean original = info.width() == info.height() && info.width() <= rules.maxSide();
            return new Read(new Loaded(name, format, file, frames.width(), frames.height(), rgba,
                    preview(rgba, frames.width(), frames.height()), original), null);
        } catch (CgImageException broken) {
            return new Read(null, name + " cannot be read: " + broken.getMessage());
        }
    }

    /** The whole picture, no larger than the page draws it. */
    private static String preview(byte[] rgba, int width, int height) {
        int step = (Math.max(width, height) + PREVIEW_SIDE - 1) / PREVIEW_SIDE;
        if (step <= 1) return new PickedImage("png", CgPngEncoder.encode(rgba, width, height)).address();
        int w = width / step, h = height / step;
        byte[] small = new byte[w * h * 4];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                System.arraycopy(rgba, (y * step * width + x * step) * 4, small, (y * w + x) * 4, 4);
            }
        }
        return new PickedImage("png", CgPngEncoder.encode(small, w, h)).address();
    }

    private void show(Read read) {
        Loaded now = read.loaded();
        if (now == null) {
            refuse(read.refusal());
            return;
        }
        clear();
        loaded = now;
        centreX = now.width() / 2f;
        centreY = now.height() / 2f;
        setState(CHOSEN_STATE, true);
        setState(FIXED_STATE, now.rgba() == null);
        picture.src().set(now.preview());
        preview.picture.src().set(now.preview());
        zoom.setValue(1f);
        UIDocument document = document();
        // The frame and the preview have their sizes once they are laid out
        if (document != null) document.scheduler().afterLayoutIfAbsent(this, delta -> place());
        place();
    }

    // ── Under the frame ─────────────────────────────────────────────────────

    @Nullable
    private Loaded movable() {
        return loaded != null && loaded.rgba() != null ? loaded : null;
    }

    /** The square cut out, in the picture's pixels: its short side at no zoom. */
    private float side(Loaded now) {
        return Math.max(Math.min(now.width(), now.height()) / zoom.getValue(), rules.minSide());
    }

    private void place() {
        Loaded now = loaded;
        Box frame = hole.box();
        if (now == null || frame == null || frame.width() <= 0) return;
        if (movable() == null) {
            // Kept whole: cropped to its middle, as it will be drawn
            fit(picture, -frame.width() / 2, -frame.height() / 2, frame.width(), frame.height());
            preview.fill();
            return;
        }
        float side = side(now);
        centreX = Math.max(side / 2, Math.min(now.width() - side / 2, centreX));
        centreY = Math.max(side / 2, Math.min(now.height() - side / 2, centreY));
        float scale = frame.width() / side;
        fit(picture, -centreX * scale, -centreY * scale, now.width() * scale, now.height() * scale);
        preview.crop(now, centreX - side / 2, centreY - side / 2, side);
    }

    private static void fit(UIElement element, float left, float top, float width, float height) {
        StyleGroup.inlinePipeline(element.getStyle().getLayoutGroup(),
                l -> l.left(left).top(top).width(width).height(height));
    }

    private void drag(float x, float y) {
        float fromX = centreX, fromY = centreY;
        Drag.start(stage, x, y, new Drag.Listener() {
            @Override
            public void onDragUpdate(float mx, float my, float sx, float sy, float dx, float dy) {
                Loaded now = movable();
                Box frame = hole.box();
                if (now == null || frame == null) return;
                float scale = frame.width() / side(now);
                centreX = fromX - dx / scale;
                centreY = fromY - dy / scale;
                place();
            }
        });
    }

    private void pick() {
        Loaded now = loaded;
        if (now == null) return;
        boolean whole = now.rgba() == null || now.original() && zoom.getValue() == 1f;
        if (whole) {
            onPicked.emit(new PickedImage(now.extension(), now.file()));
            return;
        }
        int side = Math.min(Math.round(side(now)), Math.min(now.width(), now.height()));
        int left = Math.max(0, Math.min(now.width() - side, Math.round(centreX - side / 2f)));
        int top = Math.max(0, Math.min(now.height() - side, Math.round(centreY - side / 2f)));
        int out = Math.min(side, rules.maxSide());
        use.setEnabled(false);
        JobScheduler.shared()
                .job(CgJobKey.of(this, "cut"), CgJobLane.INTERACTIVE, context -> new PickedImage("png",
                        CgPngEncoder.encode(SquareCrop.of(now.rgba(), now.width(), now.height(), left, top, side, out),
                                out, out)))
                .onDone(picked -> {
                    use.setEnabled(true);
                    onPicked.emit(picked);
                })
                .submit();
    }

    private static UIElement part(String name) {
        UIElement part = new UIElement();
        part.addClass(name);
        return part;
    }

    private static UIText text(String text, String name) {
        UIText line = new UIText(text);
        line.addClass(name);
        return line;
    }

    /** The result, as the icon it will be. */
    private static final class Thumb {

        final UIElement frame = part("image-picker-preview");
        final UIImage picture = new UIImage();

        Thumb() {
            frame.setHitTest(false);
            picture.setHitTest(false);
            frame.append(picture);
        }

        void fill() {
            Box box = frame.box();
            if (box != null) fit(picture, 0, 0, box.width(), box.height());
        }

        /** Shows the square of {@code side} whose corner is at {@code left, top}, in the picture's pixels. */
        void crop(Loaded now, float left, float top, float side) {
            Box box = frame.box();
            if (box == null || box.width() <= 0) return;
            float scale = box.width() / side;
            fit(picture, -left * scale, -top * scale, now.width() * scale, now.height() * scale);
        }
    }
}
