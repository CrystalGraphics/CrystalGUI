package com.crystalgui.workbench.preview;

import com.crystalgraphics.image.CgImage;
import com.crystalgraphics.image.CgImages;
import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgraphics.svg.SvgPicture;
import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.document.BytesDocumentModel;
import com.crystalgui.document.Document;
import com.crystalgui.document.DocumentEditor;
import com.crystalgui.document.TextDocumentModel;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.project.SourceRoots;
import com.crystalgui.text.Rope;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.workbench.editor.BinaryFileView;
import org.xml.sax.SAXParseException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

/**
 * An SVG as its text says it is now, saved or not, or a picture file: on a {@link PictureCanvas}, under a toolbar.
 *
 * <p>Text that doesn't parse, as it often doesn't between two keystrokes, leaves the last drawing up, with a line under it
 * saying what is unfinished. Each edit is read on a worker, the newest replacing any still waiting; while the preview is
 * hidden none is.</p>
 */
public final class PicturePreview implements DocumentEditor {

    public static final String CLASS = "picture-preview";
    public static final String TOOLBAR_CLASS = "picture-toolbar";
    /** The canvas, with a moving picture's player over it. */
    public static final String STAGE_CLASS = "picture-stage";
    public static final String INFO_CLASS = "picture-info";
    public static final String PROBLEM_CLASS = "picture-problem";

    private static final String RESOURCES = SourceRoots.RESOURCES + "/";

    private record Read(@Nullable SvgPicture drawing, long bytes, @Nullable String problem) {
    }

    private final Document document;
    private final UIElement root = new UIElement(), toolbar = new UIElement(), stage = new UIElement();
    private final PictureCanvas canvas = new PictureCanvas();
    private final PicturePlayer player = new PicturePlayer(canvas);
    private final UIText info = new UIText(""), problem = new UIText("");
    private final ActionButton squares, grid;
    private boolean stale = true;
    private long bytes;

    public PicturePreview(Document document) {
        this.document = document;
        root.addClass(CLASS);
        toolbar.addClass(TOOLBAR_CLASS);
        info.addClass(INFO_CLASS);
        problem.addClass(PROBLEM_CLASS);
        squares = button(PictureCommands.TRANSPARENCY, ActionIcons.TRANSPARENCY);
        grid = button(PictureCommands.GRID, ActionIcons.PIXEL_GRID);
        toolbar.append(squares, grid,
                rule(), button(PictureCommands.ZOOM_IN, ActionIcons.ZOOM_IN), button(PictureCommands.ZOOM_OUT, ActionIcons.ZOOM_OUT),
                button(PictureCommands.ACTUAL_SIZE, ActionIcons.ACTUAL_SIZE), button(PictureCommands.FIT, ActionIcons.FIT));
        toolbar.append(info);
        problem.setDisplayed(false);
        stage.addClass(STAGE_CLASS);
        stage.append(canvas, player);
        root.append(toolbar, stage, problem);
        stage.onMouseMove.attachListener((element, event) -> player.stir(), true, false);
        root.whileConnected(() -> document.model().onChanged().connect(() -> stale = true));
        root.onConnected(() -> root.document().scheduler().every(root, this::tick));
    }

    private ActionButton button(String command, String icon) {
        return ActionButton.command(command).icon(icon).context(canvas);
    }

    private static UIElement rule() {
        return new UIElement().addClass("picture-toolbar-rule");
    }

    public PictureCanvas canvas() {
        return canvas;
    }

    /** What is unfinished in the text, while an older drawing is up; empty otherwise. */
    public String problem() {
        return problem.isDisplayed() ? problem.getText() : "";
    }

    @Override
    public UIElement view() {
        return root;
    }

    private void tick(float seconds) {
        if (root.box() == null) return;
        if (stale) {
            stale = false;
            read();
        }
        squares.setState(PreviewSplit.SELECTED_STATE, canvas.isTransparencyShown());
        grid.setState(PreviewSplit.SELECTED_STATE, canvas.isGridShown());
        CgImage image = canvas.image();
        player.tick(seconds);
        if (image != null && image.error() != null) say("This picture can't be read: " + image.error());
        String now = canvas.pictureWidth() <= 0f ? "" : PictureCommands.sizeOf(canvas) + "   "
                + frames()
                + document.resource().extension().toUpperCase(Locale.ROOT) + "   " + BinaryFileView.size((int) bytes) + "   "
                + Math.round(canvas.getZoom() * 100f) + "%";
        if (!now.equals(info.getText())) info.setText(now);
    }

    private String frames() {
        return PictureCommands.moves(canvas) ? "Frame " + (PictureCommands.frameOf(canvas) + 1) + " of "
                + canvas.image().timeline().count() + "   " : "";
    }

    private void read() {
        if (document.model() instanceof BytesDocumentModel file) {
            bytes = file.size();
            say(null);
            canvas.show(CgImages.of(document.resource().name(), file.encode()));
            return;
        }
        Rope text = ((TextDocumentModel) document.model()).buffer().document();
        String path = assetOf(document.resource());
        JobScheduler.shared().job(CgJobKey.of(this, "read"), CgJobLane.LATENCY, ctx -> read(text.toString(), path)).onDone(read -> {
            if (read == null) return;
            bytes = read.bytes();
            if (read.drawing() != null) canvas.show(read.drawing());
            say(read.problem());
        }).submit();
    }

    private static Read read(String svg, @Nullable String path) {
        long size = svg.getBytes(StandardCharsets.UTF_8).length;
        try {
            return new Read(SvgPicture.draft(svg, path), size, null);
        } catch (SAXParseException unfinished) {
            return new Read(null, size, "Line " + unfinished.getLineNumber() + ": " + unfinished.getMessage());
        } catch (Exception wrong) {
            return new Read(null, size, String.valueOf(wrong.getMessage()));
        }
    }

    private void say(@Nullable String what) {
        problem.setDisplayed(what != null);
        if (what != null && !what.equals(problem.getText())) problem.setText(what);
    }

    /** What the file is called while it runs, so what it names beside it is found; null for one no game loads. */
    @Nullable
    private static String assetOf(Resource resource) {
        if (!resource.isProject()) return null;
        String path = String.join("/", resource.asPath().segments());
        String space = CgIO.projectNamespace(resource.asPath().project());
        return path.startsWith(RESOURCES) && CgIO.mounts().containsKey(space) ? space + ":" + path.substring(RESOURCES.length()) : null;
    }

    @Override
    public <T> void writeViewState(CgStateMap<T> out) {
        canvas.writeViewState(out);
    }

    @Override
    public <T> void readViewState(CgStateMap<T> in) {
        canvas.readViewState(in);
    }

    @Override
    public void disposeView() {
        if (JobScheduler.hasShared()) JobScheduler.shared().cancelAll(this);
        canvas.clear();
    }
}
