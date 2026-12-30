package com.crystalgui.workbench.preview;

import com.crystalgraphics.media.image.CgImage;
import com.crystalgraphics.media.image.frames.CgImagePlayback;
import com.crystalgraphics.media.image.CgImages;
import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgraphics.svg.SvgGeometry;
import com.crystalgraphics.svg.SvgNode;
import com.crystalgraphics.svg.SvgPicture;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.document.BytesDocumentModel;
import com.crystalgui.document.Document;
import com.crystalgui.document.DocumentEditor;
import com.crystalgui.document.TextDocumentModel;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.project.SourceRoots;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.text.Rope;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.workbench.editor.BinaryFileView;
import org.xml.sax.SAXParseException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * An SVG as its text says it is now, saved or not, or a picture file: on a {@link PictureCanvas}, under a toolbar.
 *
 * <p>Beside its text, the shape under the caret is outlined, and a click on a shape takes the caret to its element.</p>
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

    private record Read(@Nullable SvgPicture drawing, @Nullable SvgSourceMap sources, long bytes, @Nullable String problem) {
    }

    private final Document document;
    private final UIElement root = new UIElement(), toolbar = new UIElement(), stage = new UIElement();
    private final PictureCanvas canvas = new PictureCanvas();
    private final IconSizes sizes = new IconSizes();
    private final PicturePlayer player = new PicturePlayer(canvas);
    private final UIText info = new UIText(""), zoom = new UIText(""), problem = new UIText("");
    private final ActionButton squares, grid, fit;
    /** Which way the split it is in goes, while both halves of one are up. */
    private final UIElement turning = new UIElement();
    private final ActionButton turn = ActionButton.menu("Split Layout", PreviewSplit.SPLIT_MENU).icon(ActionIcons.TEXT_AND_PREVIEW);
    private boolean stacked;
    private static final float AWAY_SECONDS = 20f;
    private float away;
    /** The clock of one put away, held where it was. */
    @Nullable
    private CgImagePlayback resume;
    private boolean resumePaused, resumeLoops;
    private boolean stale = true;
    private long bytes;
    /** The drawing shown and where its elements are in the text it was read from; null for a file of pixels. */
    @Nullable
    private SvgPicture drawn;
    @Nullable
    private SvgSourceMap sources;
    private int caretWas = -1;

    public PicturePreview(Document document) {
        this.document = document;
        root.addClass(CLASS);
        root.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        toolbar.addClass(TOOLBAR_CLASS);
        info.addClass(INFO_CLASS);
        info.addClass("picture-details");
        zoom.addClass(INFO_CLASS);
        zoom.addClass("picture-zoom");
        problem.addClass(PROBLEM_CLASS);
        squares = button(PictureCommands.TRANSPARENCY, ActionIcons.TRANSPARENCY);
        grid = button(PictureCommands.GRID, ActionIcons.PIXEL_GRID);
        fit = button(PictureCommands.FIT, ActionIcons.FIT);
        toolbar.append(squares, grid,
                rule(), button(PictureCommands.ZOOM_IN, ActionIcons.ZOOM_IN), button(PictureCommands.ZOOM_OUT, ActionIcons.ZOOM_OUT),
                button(PictureCommands.ACTUAL_SIZE, ActionIcons.ACTUAL_SIZE), fit);
        turning.append(rule(), turn);
        turning.addClass("picture-toolbar-split");
        turning.setDisplayed(false);
        toolbar.append(turning, info, zoom);
        problem.setDisplayed(false);
        stage.addClass(STAGE_CLASS);
        stage.append(canvas, sizes, player);
        root.append(toolbar, stage, problem);
        // A press on any of its controls leaves the keys with the picture, not with the tabs around it
        canvas.onShapeClicked.connect(this::reveal);
        root.setFocusPolicy(FocusPolicy.CLICK);
        root.onFocus.connect(event -> {
            if (event.getTarget() == root) root.document().focus().requestPointerFocus(canvas);
        });
        stage.onMouseMove.attachListener((element, event) -> player.pointerAt(event.getPosition().x(), event.getPosition().y()), true, false);
        stage.onMouseLeave.connect(event -> player.rest());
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
        if (root.box() == null) {
            away += seconds;
            if (away > AWAY_SECONDS && !stale) putAway();
            return;
        }
        away = 0f;
        if (stale) {
            stale = false;
            read();
        }
        followCaret();
        squares.setState(PreviewSplit.SELECTED_STATE, canvas.isTransparencyShown());
        grid.setState(PreviewSplit.SELECTED_STATE, canvas.isGridShown());
        // Lit for as long as the picture keeps to the window
        fit.setState(PreviewSplit.SELECTED_STATE, canvas.isFitted());
        PreviewSplit split = PreviewSplit.around(root);
        boolean turns = split != null && split.layout() == PreviewLayout.BOTH;
        if (turning.isDisplayed() != turns) turning.setDisplayed(turns);
        if (turns && split.isStacked() != stacked) {
            stacked = split.isStacked();
            turn.icon(stacked ? ActionIcons.PREVIEW_BELOW : ActionIcons.TEXT_AND_PREVIEW);
        }
        CgImage image = canvas.image();
        if (resume != null && image != null && image.timeline() != null) {
            image.loop(resumeLoops);
            resume = null;
        }
        player.tick(seconds);
        if (image != null && image.error() != null) say("This picture can't be read: " + image.error());
        String now = canvas.pictureWidth() <= 0f ? "" : PictureCommands.sizeOf(canvas) + "   "
                + document.resource().extension().toUpperCase(Locale.ROOT) + "   " + BinaryFileView.size((int) bytes);
        if (!now.equals(info.getText())) info.setText(now);
        String scale = canvas.pictureWidth() <= 0f ? "" : Math.round(canvas.getZoom() * 100f) + "%";
        if (!scale.equals(zoom.getText())) zoom.setText(scale);
    }

    /** Behind another tab for a while: nothing is kept decoded, and coming back reads it again, where it was. */
    private void putAway() {
        CgImage image = canvas.image();
        if (image != null) {
            resume = image.playback();
            resumePaused = resume.paused();
            resumeLoops = image.loops();
            resume.pause();
        }
        player.closePeek();
        canvas.clear();
        sizes.show(null);
        drawn = null;
        stale = true;
    }

    private void read() {
        if (document.model() instanceof BytesDocumentModel file) {
            bytes = file.size();
            say(null);
            CgImage image = CgImages.of(document.resource().name(), file.bytes());
            if (resume != null) {
                image.playback().speed(resume.speed());
                if (resumePaused) image.playback().pause();
                image.playback().seek(resume.positionMs());
            }
            canvas.show(image);
            canvas.copy(document.resource().name(), file.bytes());
            player.peeksWith(() -> CgImages.of(document.resource().name(), file.bytes()));
            return;
        }
        Rope text = ((TextDocumentModel) document.model()).buffer().document();
        String path = assetOf(document.resource());
        canvas.copy(document.resource().name(), text.toString().getBytes(StandardCharsets.UTF_8));
        JobScheduler.shared().job(CgJobKey.of(this, "read"), CgJobLane.LATENCY, ctx -> read(text.toString(), path)).onDone(read -> {
            if (read == null) return;
            bytes = read.bytes();
            if (read.drawing() != null) {
                drawn = read.drawing();
                sources = read.sources();
                caretWas = -1;
                canvas.show(read.drawing());
                sizes.show(read.drawing());
            }
            say(read.problem());
        }).submit();
    }

    private static Read read(String svg, @Nullable String path) {
        long size = svg.getBytes(StandardCharsets.UTF_8).length;
        try {
            return new Read(SvgPicture.draft(svg, path), SvgSourceMap.of(svg), size, null);
        } catch (SAXParseException unfinished) {
            return new Read(null, null, size, "Line " + unfinished.getLineNumber() + ": " + unfinished.getMessage());
        } catch (Exception wrong) {
            return new Read(null, null, size, String.valueOf(wrong.getMessage()));
        }
    }

    /** Outlines the shape of the element the caret is in. */
    private void followCaret() {
        PreviewSplit split = PreviewSplit.around(root);
        if (split == null || drawn == null || sources == null) return;
        int caret = split.text().editor().getCaret();
        if (caret == caretWas) return;
        caretWas = caret;
        canvas.outline(cornersOf(find(drawn.document(), sources.at(caret))));
    }

    /** A click on a shape: the caret goes to its element. */
    private void reveal(SvgNode shape) {
        PreviewSplit split = PreviewSplit.around(root);
        if (split == null || sources == null) return;
        int at = sources.start(shape.sourceIndex());
        if (at < 0) return;
        TextEditor editor = split.text().editor();
        editor.setSelection(at, at);
        editor.revealCaretCentred();
    }

    @Nullable
    private static SvgNode find(SvgNode from, int element) {
        if (element <= 0) return null;
        if (from.sourceIndex() == element) return from;
        for (SvgNode child : from.children()) {
            SvgNode found = find(child, element);
            if (found != null) return found;
        }
        return null;
    }

    /** The corners of a node's box in viewBox units; null for one that draws nothing where it stands. */
    @Nullable
    private static float[] cornersOf(@Nullable SvgNode node) {
        if (node == null) return null;
        for (SvgNode up = node; up.parent() != null; up = up.parent()) {
            if (!up.drawn()) return null;
        }
        float[] box = SvgGeometry.bounds(node);
        if (box[2] <= 0f && box[3] <= 0f) return null;
        Matrix4f to = SvgGeometry.ctm(node);
        float[] corners = new float[8];
        Vector3f at = new Vector3f();
        for (int i = 0; i < 4; i++) {
            to.transformPosition(at.set(box[0] + (i == 1 || i == 2 ? box[2] : 0f), box[1] + (i >= 2 ? box[3] : 0f), 0f));
            corners[i * 2] = at.x;
            corners[i * 2 + 1] = at.y;
        }
        return corners;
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
        player.closePeek();
        canvas.clear();
        sizes.show(null);
    }
}
