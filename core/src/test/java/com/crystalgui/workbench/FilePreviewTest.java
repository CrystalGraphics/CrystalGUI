package com.crystalgui.workbench;

import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import com.crystalgui.workbench.preview.FilePreviews;
import com.crystalgui.workbench.preview.FilePreview;
import com.crystalgui.document.DocumentKind;
import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.core.async.Owner;
import com.crystalgui.testsupport.ColumnBoxes;
import com.crystalgui.text.lang.CompletionItem;
import com.crystalgui.text.lang.CompletionList;
import com.crystalgui.text.lang.CompletionProvider;
import com.crystalgui.text.lang.DeclarationSite;
import com.crystalgui.text.lang.SymbolInfo;
import com.crystalgui.text.lang.Versioned;
import com.crystalgui.testsupport.TestPlatformService;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgui.widget.texteditor.part.FontSizePill;
import com.crystalgui.html.view.LinkBubble;
import com.crystalgui.html.view.HtmlView;
import com.crystalgraphics.platform.input.CgMouseCodes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.lang.ref.WeakReference;
import java.nio.file.Paths;
import java.util.LinkedHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;

import org.joml.Vector3f;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.media.image.CgImage;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.media.image.codec.webp.CgWebpMux;
import com.crystalgraphics.net.CgInMemoryTransport;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocols;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.app.crystal.ReferencePaths;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.cursor.Cursor;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.project.ProjectRegistry;
import com.crystalgui.fs.project.WorkspaceProject;
import com.crystalgui.fs.provider.InMemoryFileSystem;
import com.crystalgui.fs.server.FileLane;
import com.crystalgui.fs.server.ProjectManager;
import com.crystalgui.fs.server.WorkspaceActor;
import com.crystalgui.fs.server.WorkspaceBinding;
import com.crystalgui.fs.server.WorkspacePermission;
import com.crystalgui.fs.server.WorkspaceService;
import com.crystalgui.document.DocumentEditor;
import com.crystalgui.document.EditorInput;
import com.crystalgui.fs.Resource;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.text.Change;
import com.crystalgui.text.ChangeSet;
import com.crystalgui.text.TextPoint;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.overlay.MenuItem;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgui.widget.texteditor.doc.DocumentationPopup;
import com.crystalgui.widget.layout.SplitView;
import com.crystalgui.workbench.dock.DockGroup;
import com.crystalgui.workbench.dock.EditorActionsContributor;
import com.crystalgui.workbench.preview.HtmlPreview;
import com.crystalgui.workbench.preview.MarkdownPreview;
import com.crystalgui.workbench.preview.PagePreview;
import com.crystalgui.workbench.preview.PictureCanvas;
import com.crystalgui.workbench.preview.PictureCommands;
import com.crystalgui.workbench.preview.PicturePreview;
import com.crystalgui.workbench.preview.PreviewLayout;
import com.crystalgui.workbench.preview.PreviewSplit;

/** An SVG opens beside its drawing, which follows the text and stays where the user puts it. */
public class FilePreviewTest extends UiDocumentTestBase {

    private static final String PROJECT = "scratch";
    private static final CgPath ICON = CgPath.of(PROJECT, "icon.svg"), PLAIN = CgPath.of(PROJECT, "plain.txt"),
            SHEET = CgPath.of(PROJECT, "styles/card.css"), FILM = CgPath.of(PROJECT, "film.webp"),
            GUIDE = CgPath.of(PROJECT, "guide.md"), PAGE = CgPath.of(PROJECT, "site/index.html"), LOOK = CgPath.of(PROJECT, "site/look.css");
    private static final String SVG = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 64 64\"><rect width=\"64\" height=\"64\"/></svg>";

    private Workbench workbench;
    private CgInMemoryTransport<Object>[] link;
    private CgProtocolConnection<Object> serverEnd;
    private CgProtocolConnection<Object> clientEnd;

    @Before
    public void openWorkbench() {
        ColumnBoxes.remove(document);
        CgProtocols.resetForTesting();
        InMemoryFileSystem files = new InMemoryFileSystem().seed(ICON.toString(), SVG).seed(PLAIN.toString(), "one")
                .seed(SHEET.toString(), "a { background: url(\"../icon.svg\"); }\nb { background: url(\"gone.svg\"); }");
        files.write(FILM, film(), true, false);
        files.seed(GUIDE.toString(), guide());
        files.seed(PAGE.toString(), "<!DOCTYPE html>\n<link rel=\"stylesheet\" href=\"look.css\">\n<h1>Wolves</h1>\n").seed(LOOK.toString(), "h1 { color: #ff0000 }");
        files.seed(CgPath.of(PROJECT, "notes/start.md").toString(), "See [thirty](../guide.md#heading-30) and [the web](https://example.com/a).\n");
        WorkspaceService service = new WorkspaceService(
                new ProjectRegistry().register(() -> List.of(new WorkspaceProject(PROJECT, "Scratch", Paths.get("/srv/scratch")))),
                files, WorkspacePermission.ALLOW_ALL);
        link = CgInMemoryTransport.pair();
        serverEnd = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "host");
        clientEnd = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
        new WorkspaceBinding<>(service, new ProjectManager(service, FileLane.inline()), WorkspaceActor.LOCAL, "host", CgPlainOps.INSTANCE).installOn(serverEnd);
        workbench = new Workbench(WorkspaceClient.of(clientEnd).project(PROJECT));
        UIElement root = new UIElement().layout(l -> l.display(TaffyDisplay.FLEX).flexDirection(FlexDirection.COLUMN)
                .width(1200).height(800));
        root.append(workbench);
        document.append(root);
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
    }

    @After
    public void closeWorkbench() {
        workbench.dispose();
        clientEnd.close("test over");
        serverEnd.close("test over");
        CgProtocols.resetForTesting();
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            frame();
            link[0].deliver();
            link[1].deliver();
            serverEnd.tick();
            clientEnd.tick();
        }
    }

    private void until(BooleanSupplier done) throws InterruptedException {
        for (long end = System.nanoTime() + 20_000_000_000L; !done.getAsBoolean() && System.nanoTime() < end; ) {
            frames(1);
            Thread.sleep(2);
        }
        assertTrue(done.getAsBoolean());
    }

    private PreviewSplit open() throws InterruptedException {
        workbench.open(Resource.of(ICON));
        frames(12);
        PreviewSplit split = (PreviewSplit) workbench.editors().tabFor(EditorInput.of(Resource.of(ICON))).editor();
        until(() -> canvas(split).pictureWidth() > 0f);
        frames(3);
        return split;
    }

    private static PictureCanvas canvas(PreviewSplit split) {
        return ((PicturePreview) split.preview()).canvas();
    }

    private static void type(TextEditor editor, String was, String now) {
        int at = editor.getText().indexOf(was);
        editor.buffer().edit(ChangeSet.of(editor.buffer().length(), new Change(at, at + was.length(), now)));
    }

    @Test
    public void theDrawingFollowsTheText() throws InterruptedException {
        PreviewSplit split = open();
        TextEditor editor = workbench.editorFor(ICON);
        assertNotNull("the text is still the workbench's editor for the file", editor);
        PicturePreview preview = (PicturePreview) split.preview();
        assertEquals(64f, canvas(split).pictureWidth(), 0f);

        type(editor, "0 0 64 64", "0 0 32 16");
        until(() -> canvas(split).pictureWidth() == 32f);
        assertEquals("", preview.problem());

        type(editor, "</svg>", "</sv");
        until(() -> !preview.problem().isEmpty());
        assertEquals("the last drawing stays", 32f, canvas(split).pictureWidth(), 0f);
        assertTrue(preview.problem(), preview.problem().startsWith("Line 1: "));

        type(editor, "</sv", "</svg>");
        until(() -> preview.problem().isEmpty());
    }

    @Test
    public void theViewIsTheUsersOnceTheyMoveIt() throws InterruptedException {
        PreviewSplit split = open();
        PictureCanvas canvas = canvas(split);
        assertEquals("a small picture starts about 128 pixels", 2f, canvas.getZoom(), 0f);
        assertFalse(canvas.isFitted());

        canvas.zoomIn();
        canvas.panBy(40f, 0f);
        float zoom = canvas.getZoom(), pan = canvas.getPanX();
        type(workbench.editorFor(ICON), "0 0 64 64", "0 0 32 16");
        until(() -> canvas.pictureWidth() == 32f);
        frames(3);
        assertEquals(zoom, canvas.getZoom(), 0f);
        assertEquals(pan, canvas.getPanX(), 0f);

        CgStateMap<Object> kept = new CgStateMap<>(CgPlainOps.INSTANCE);
        split.writeViewState(kept);
        Commands.process().run(PictureCommands.FIT, CommandContext.of(canvas));
        assertTrue(canvas.isFitted());
        assertEquals("it fills the canvas but for a margin", Math.min((canvas.box().width() - 16f) / 32f,
                (canvas.box().height() - 16f) / 16f), canvas.getZoom(), 0.01f);
        split.choose(PreviewLayout.PREVIEW);
        frames(3);
        assertEquals("and follows its size", Math.min((canvas.box().width() - 16f) / 32f,
                (canvas.box().height() - 16f) / 16f), canvas.getZoom(), 0.01f);
        split.choose(PreviewLayout.BOTH);
        frames(3);
        split.readViewState(kept);
        frames(2);
        assertEquals(zoom, canvas.getZoom(), 1e-4f);
        assertEquals(pan, canvas.getPanX(), 0.01f);
    }

    @Test
    public void theButtonsChooseWhatTheTabShows() throws InterruptedException {
        PreviewSplit split = open();
        DockGroup group = workbench.dock().activeGroup();
        assertTrue(group.hasState(DockGroup.ACTIONS_STATE));
        assertEquals(PreviewLayout.BOTH, split.layout());
        assertNotNull(split.preview().view().box());

        UIElement text = split.text().view(), picture = split.preview().view();
        assertTrue("side by side", Box.originIn(picture.box(), split.view().box()).x > text.box().width() - 1f);
        Commands.process().run("editor.preview.below", CommandContext.of(canvas(split)));
        frames(3);
        assertEquals("one above the other", text.box().width(), picture.box().width(), 1f);
        assertTrue(text.box().width() > group.box().width() - 6f);
        assertTrue("the next one opens the same", WorkbenchSettings.previewBelow(workbench));
        split.setStacked(false);
        frames(3);

        split.choose(PreviewLayout.TEXT);
        frames(3);
        assertSame(null, split.preview().view().box());
        assertTrue("the text has the tab's width", workbench.editorFor(ICON).box().width() > group.box().width() - 6f);
        split.choose(PreviewLayout.PREVIEW);
        frames(3);
        assertTrue("the preview has it", canvas(split).box().width() > group.box().width() - 6f);
        assertEquals("the next one opens the same", PreviewLayout.PREVIEW, WorkbenchSettings.previewLayout(workbench));

        workbench.open(Resource.of(ICON), EditorOpenOptions.DEFAULT.at(new TextPoint(0, 5)).focusing());
        frames(3);
        assertEquals("a place in the text brings the text back", PreviewLayout.BOTH, split.layout());

        workbench.open(Resource.of(PLAIN));
        frames(12);
        assertFalse("a file with no preview has no buttons", workbench.dock().activeGroup().hasState(DockGroup.ACTIONS_STATE));
    }

    @Test
    public void restingOnAPicturesAddressShowsIt() throws InterruptedException {
        open();
        workbench.open(Resource.of(SHEET));
        frames(12);
        TextEditor editor = workbench.editorFor(SHEET);
        int address = editor.getText().indexOf("../icon"), inside = editor.getText().indexOf("icon.svg") + 6;
        assertEquals("anywhere in it is the one address", address, editor.hoverCardAt(inside).from());
        assertSame("a file that isn't there is none", null, editor.hoverCardAt(editor.getText().indexOf("gone")));
        assertSame(null, editor.hoverCardAt(editor.getText().indexOf("background")));

        editor.langFeatures().showDocumentationAt(address, () -> true);
        until(() -> editor.documentationPopup() != null && editor.documentationPopup().hasState(DocumentationPopup.CARD_STATE));
        frames(4);
        assertEquals("64 enlarged as the preview enlarges it", 128f,
                document.querySelector(".picture-card .picture-canvas-picture").box().width(), 0.01f);
        assertTrue("the box is as wide as the picture", editor.documentationPopup().box().width() >= 128f);
        editor.closeQuickDocumentation();
        frames(2);
        assertSame(null, document.querySelector(".picture-card"));
    }

    /** What starts a film: its tab is told only when the file was picked in the tree. */
    @Test
    public void aTabIsToldOnlyWhenTheUserPickedItsFile() throws InterruptedException {
        int[] chosen = {0};
        Disposable preview = FilePreviews.process().contribute(Owner.PROCESS, FilePreview.of("test:chosen", "Chosen")
                .files(DocumentKind.FilePatterns.extension("txt")).streams().view(opened -> new DocumentEditor() {
                    private final UIElement view = new UIElement();

                    @Override public UIElement view() { return view; }

                    @Override public void chosen() { chosen[0]++; }
                }));
        try {
            workbench.open(Resource.of(PLAIN));
            until(() -> workbench.editors().tabFor(EditorInput.of(Resource.of(PLAIN))) != null);
            frames(3);
            assertEquals("a restore or a jump says nothing", 0, chosen[0]);
            workbench.open(Resource.of(PLAIN), EditorOpenOptions.DEFAULT.chosenByUser());
            frames(3);
            assertEquals("its tab was already open", 1, chosen[0]);
        } finally {
            preview.dispose();
        }
    }

    /** Ten frames of 100 ms. */
    private static byte[] film() {
        CgWebpMux mux = new CgWebpMux(8, 8);
        byte[] canvas = new byte[8 * 8 * 4];
        for (int f = 0; f < 10; f++) {
            for (int p = 0; p < 8 * 8; p++) {
                canvas[p * 4] = (byte) (f * 20);
                canvas[p * 4 + 3] = -1;
            }
            mux.add(canvas, 100);
        }
        return mux.finish(0);
    }

    /** Its controls work from the file's own times, whichever size of it is decoded to be drawn. */
    @Test
    public void aMovingPictureStepsAndSeeks() throws InterruptedException {
        workbench.open(Resource.of(FILM));
        frames(12);
        PicturePreview preview = (PicturePreview) workbench.editors().tabFor(EditorInput.of(Resource.of(FILM))).editor();
        PictureCanvas canvas = preview.canvas();
        until(() -> canvas.image() != null && canvas.image().timeline() != null);
        frames(3);
        assertNotNull("its player is up", preview.view().querySelector(".picture-player").box());

        CommandContext on = CommandContext.of(canvas);
        Commands.process().run(PictureCommands.PLAY, on);
        assertTrue(canvas.image().playback().paused());
        canvas.image().playback().seek(0);
        Commands.process().run(PictureCommands.NEXT_FRAME, on);
        Commands.process().run(PictureCommands.NEXT_FRAME, on);
        assertEquals(200, canvas.image().playback().positionMs());
        for (int i = 0; i < 3; i++) Commands.process().run(PictureCommands.PREVIOUS_FRAME, on);
        assertEquals("round to the last", 900, canvas.image().playback().positionMs());

        Slider timeline = (Slider) preview.view().querySelector(".media-bar-timeline");
        frames(1);
        assertEquals(900f, timeline.getValue(), 0f);
        timeline.setValue(450f);
        assertEquals("the frame there, whole", 400, canvas.image().playback().positionMs());
        assertEquals(400f, timeline.getValue(), 0f);
        assertTrue("a place on it is held, not played from", canvas.image().playback().paused());
        Commands.process().run(PictureCommands.RESTART, on);
        assertFalse(canvas.image().playback().paused());

        Commands.process().run("picture.speed.0.5", on);
        assertEquals(0.5, canvas.image().playback().speed(), 0.0);
        Commands.process().run(PictureCommands.SETTINGS, on);
        frames(10);
        assertEquals("0.5×", valueOf("media-settings-speed-row"));
        Commands.process().run(PictureCommands.SETTINGS, on);
        frames(20);
        boolean looped = canvas.image().loops();
        Commands.process().run(PictureCommands.LOOP, on);
        assertEquals(!looped, canvas.image().loops());

        TextField frame = (TextField) preview.view().querySelector(".picture-player-frame");
        document.focus().requestFocus(frame);
        frames(2);
        assertTrue("it holds still to be typed over", canvas.image().playback().paused());
        frame.setText("7");
        frame.onSubmit.emit("7");
        assertEquals(600, canvas.image().playback().positionMs());
    }

    /** What a row of the open settings says at its end. */
    private String valueOf(String row) {
        return ((UIText) document.querySelector("." + row + " > .media-settings-value")).getText();
    }

    /** The triangle's two halves become the two bars, and not all at once. */
    @Test
    public void thePlayMarkTurnsIntoThePauseMark() throws InterruptedException {
        workbench.open(Resource.of(FILM));
        frames(12);
        PicturePreview preview = (PicturePreview) workbench.editors().tabFor(EditorInput.of(Resource.of(FILM))).editor();
        CgImage image = preview.canvas().image();
        until(() -> image.timeline() != null);
        UIElement mark = (UIElement) preview.view().querySelector(".media-bar-mark");
        image.playback().pause();
        frames(60);
        ClipPath triangle = mark.computedStyle().get(StylePropertyRegistry.CLIP_PATH);
        image.playback().play();
        Set<String> shapes = new LinkedHashSet<>();
        for (int i = 0; i < 60; i++) {
            frames(1);
            shapes.add(String.valueOf(mark.computedStyle().get(StylePropertyRegistry.CLIP_PATH)));
        }
        assertFalse("it ends as the bars", triangle.equals(mark.computedStyle().get(StylePropertyRegistry.CLIP_PATH)));
        assertTrue("through shapes between them: " + shapes, shapes.size() > 4);
    }

    /** Every control leaves the keys with the picture, and the play button takes a press anywhere on it. */
    @Test
    public void itsControlsLeaveTheKeysWithThePicture() throws InterruptedException {
        workbench.open(Resource.of(FILM));
        frames(12);
        PicturePreview preview = (PicturePreview) workbench.editors().tabFor(EditorInput.of(Resource.of(FILM))).editor();
        CgImage image = preview.canvas().image();
        until(() -> image.timeline() != null);
        frames(3);
        UIElement play = (UIElement) preview.view().querySelector(".media-bar-play");
        UIElement gear = (UIElement) preview.view().querySelector(".media-bar-settings");
        boolean looped = image.loops();
        clickOn(gear);
        frames(20);
        clickOn((UIElement) document.querySelector(".media-settings-loop"));
        frames(3);
        assertEquals("the gear's panel changes the picture", !looped, image.loops());
        clickOn(gear);
        frames(20);
        assertSame(preview.canvas(), document.focus().focused());

        clickOn(play);
        assertTrue("a press on its mark", image.playback().paused());
        int[] at = centreOf(play);
        click(at[0] - 13, at[1]);
        assertFalse("a press beside it", image.playback().paused());
        for (String control : new String[] {".media-bar-play", ".media-bar-timeline", ".media-bar-buttons > button", ".picture-toolbar > button"}) {
            clickOn((UIElement) preview.view().querySelector(control));
            assertSame(control, preview.canvas(), document.focus().focused());
            boolean before = image.playback().paused();
            key(CgKeyCodes.KEY_SPACE, true);
            key(CgKeyCodes.KEY_SPACE, false);
            assertEquals("Space after " + control, !before, image.playback().paused());
        }
    }

    /** A held step runs on through the frames; a held toggle is one press. */
    @Test
    public void aHeldKeyStepsAndNeverToggles() throws InterruptedException {
        workbench.open(Resource.of(FILM));
        frames(12);
        PicturePreview preview = (PicturePreview) workbench.editors().tabFor(EditorInput.of(Resource.of(FILM))).editor();
        CgImage image = preview.canvas().image();
        until(() -> image.timeline() != null);
        frames(3);
        clickOn(preview.canvas());
        image.playback().pause();
        image.playback().seek(0);
        hold(CgKeyCodes.KEY_PERIOD, 5);
        assertEquals(500, image.playback().positionMs());
        hold(CgKeyCodes.KEY_COMMA, 3);
        assertEquals(200, image.playback().positionMs());
        hold(CgKeyCodes.KEY_SPACE, 4);
        assertFalse("it plays, from one press", image.playback().paused());
    }

    /** Out of the picture's way once the pointer rests, held or playing, and back for a step. */
    @Test
    public void itFadesWhilePausedToo() throws InterruptedException {
        workbench.open(Resource.of(FILM));
        frames(12);
        PicturePreview preview = (PicturePreview) workbench.editors().tabFor(EditorInput.of(Resource.of(FILM))).editor();
        CgImage image = preview.canvas().image();
        until(() -> image.timeline() != null);
        frames(3);
        UIElement player = (UIElement) preview.view().querySelector(".picture-player");
        clickOn(preview.canvas());
        image.playback().pause();
        frames(3);
        assertFalse(player.hasState("resting"));
        assertFalse(Cursor.NONE == preview.canvas().computedStyle().get(StylePropertyRegistry.CURSOR));
        frames(200);
        assertTrue(player.hasState("resting"));
        assertSame("the pointer goes with it", Cursor.NONE, preview.canvas().computedStyle().get(StylePropertyRegistry.CURSOR));
        int[] near = centreOf(preview.canvas());
        move(near[0] + 5, near[1]);
        frames(3);
        assertFalse(player.hasState("resting"));
        assertFalse(Cursor.NONE == preview.canvas().computedStyle().get(StylePropertyRegistry.CURSOR));
        frames(200);
        key(CgKeyCodes.KEY_PERIOD, true);
        key(CgKeyCodes.KEY_PERIOD, false);
        frames(2);
        assertFalse("a step shows where it went", player.hasState("resting"));
        move(2f, 2f);
        frames(3);
        assertTrue("at once when the pointer leaves", player.hasState("resting"));
    }

    /** A hover fades in on every button of the player, and only the play button dips when it is pressed. */
    @Test
    public void itsButtonsAnswerToAPress() throws InterruptedException {
        workbench.open(Resource.of(FILM));
        frames(12);
        PicturePreview preview = (PicturePreview) workbench.editors().tabFor(EditorInput.of(Resource.of(FILM))).editor();
        until(() -> preview.canvas().image() != null && preview.canvas().image().timeline() != null);
        frames(3);
        for (UIElement button : preview.view().querySelectorAll(".picture-player button")) {
            int[] at = centreOf(button);
            String resting = background(button);
            move(at[0], at[1]);
            frames(3);
            String coming = background(button);
            frames(30);
            String pointed = background(button);
            assertFalse(button + " says it is pointed at", pointed.equals(resting));
            assertFalse(button + " fades there", coming.equals(pointed));
            press(at[0], at[1]);
            frames(20);
            String down = String.valueOf(button.computedStyle().get(StylePropertyRegistry.SCALE));
            move(2f, 2f);
            release(2f, 2f);
            frames(40);
            boolean dipped = !down.equals(String.valueOf(button.computedStyle().get(StylePropertyRegistry.SCALE)));
            assertEquals(button + " dips", button.hasClass("media-bar-play"), dipped);
        }
    }

    private static String background(UIElement of) {
        return String.valueOf(of.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
    }

    private void hold(int key, int times) {
        for (int i = 0; i < times; i++) {
            document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event((char) 0, key, true, i > 0, 1000 + i * 33));
            frames(1);
        }
        key(key, false);
    }

    private void clickOn(UIElement on) {
        int[] at = centreOf(on);
        move(at[0], at[1]);
        frames(2);
        click(at[0], at[1]);
        frames(2);
    }

    /** Pointing along the timeline shows the frame there and leaves the picture where it is; a press goes to it. */
    @Test
    public void pointingAtTheTimelineShowsTheFrameThere() throws InterruptedException {
        workbench.open(Resource.of(FILM));
        frames(12);
        PicturePreview preview = (PicturePreview) workbench.editors().tabFor(EditorInput.of(Resource.of(FILM))).editor();
        CgImage image = preview.canvas().image();
        until(() -> image.timeline() != null);
        image.playback().pause();
        image.playback().seek(0);
        frames(3);
        UIElement line = (UIElement) preview.view().querySelector(".media-bar-timeline");
        UIElement peek = (UIElement) preview.view().querySelector(".media-bar-peek");
        assertFalse(peek.hasState("shown"));
        Vector3f at = line.box().localToWorld().transformPosition(new Vector3f(line.box().width() * 0.5f, line.box().height() / 2f, 0f));
        move(at.x(), at.y());
        frames(2);
        assertTrue(peek.hasState("shown"));
        assertEquals("Frame 5", ((UIText) peek.querySelector("text")).getText());
        assertEquals("the picture stays where it is", 0, image.playback().positionMs());
        assertEquals("a mark between each two frames' starts", 8, preview.view().querySelector(".picture-player-marks").children().size());
        UIElement mark = preview.view().querySelector(".picture-player-marks").children().get(3);
        UIElement thumb = (UIElement) line.shadowRoot().querySelector("[part=thumb]");
        press(at.x(), at.y());
        release(at.x(), at.y());
        frames(2);
        assertEquals(400, image.playback().positionMs());
        // Under the pointer the handle is scaled: its centre is its own middle, mapped out
        float handle = thumb.box().localToWorld().transformPosition(new Vector3f(thumb.box().width() / 2f, 0f, 0f)).x();
        assertEquals("the handle is on that frame's mark", centreOf(mark)[0], handle, 1f);
        move(2f, 2f);
        frames(2);
        assertFalse(peek.hasState("shown"));
    }

    /** Closing a preview's tab leaves nothing of it: no picture at any size, no view, no copy of the file. */
    @Test
    public void closingOneLetsGoOfItAll() throws InterruptedException {
        workbench.open(Resource.of(PLAIN));
        List<WeakReference<Object>> held = List.of(openedAndClosed(FILM), openedAndClosed(ICON));
        frames(5);
        for (int i = 0; i < 40 && held.stream().anyMatch(each -> each.get() != null); i++) {
            System.gc();
            frames(1);
            Thread.sleep(10);
        }
        for (WeakReference<Object> each : held) {
            Object still = each.get();
            if (still != null) fail("held by " + ReferencePaths.find(still, Map.of(workbench, "workbench", document, "document")));
        }
    }

    private WeakReference<Object> openedAndClosed(CgPath path) throws InterruptedException {
        workbench.open(Resource.of(path));
        frames(12);
        DocumentEditor view = workbench.editors().tabFor(EditorInput.of(Resource.of(path))).editor();
        PicturePreview preview = (PicturePreview) (view instanceof PreviewSplit split ? split.preview() : view);
        until(() -> preview.canvas().pictureWidth() > 0f);
        CgImage image = preview.canvas().image();
        if (image != null) {
            until(() -> image.ready() && image.sized(4, 4).ready());
        }
        workbench.dock().closePanel(workbench.refFor(path));
        frames(5);
        if (image != null) assertFalse("its frames are freed at once", image.loaded() || image.sized(4, 4).loaded());
        return new WeakReference<>(preview);
    }

    /** Behind another tab for a while, it keeps nothing decoded, and comes back where it was. */
    @Test
    public void oneLeftBehindIsPutAway() throws InterruptedException {
        workbench.open(Resource.of(FILM));
        frames(12);
        PicturePreview preview = (PicturePreview) workbench.editors().tabFor(EditorInput.of(Resource.of(FILM))).editor();
        until(() -> preview.canvas().image() != null && preview.canvas().image().timeline() != null);
        preview.canvas().image().playback().pause();
        preview.canvas().image().playback().seek(300);
        workbench.open(Resource.of(PLAIN));
        until(() -> preview.canvas().image() == null);
        workbench.open(Resource.of(FILM));
        until(() -> preview.canvas().image() != null);
        assertEquals(300, preview.canvas().image().playback().positionMs());
        assertTrue(preview.canvas().image().playback().paused());
    }

    /** The page follows each edit and the text's scrolling, and its own scrolling leaves the text alone. */
    @Test
    public void aMarkdownPageFollowsItsTextAndNeverLeadsIt() throws InterruptedException {
        workbench.open(Resource.of(GUIDE));
        frames(12);
        PreviewSplit split = (PreviewSplit) workbench.editors().tabFor(EditorInput.of(Resource.of(GUIDE))).editor();
        MarkdownPreview preview = (MarkdownPreview) split.preview();
        TextEditor text = split.text().editor();
        until(() -> preview.page().page() != null);
        frames(3);
        ScrollerView scroller = preview.scroller();
        assertEquals("opens at its top", 0f, scroller.scrollTop(), 0f);

        List<HtmlNode> blocks = preview.page().page().first("body").children().stream().filter(each -> !each.text().isBlank()).toList();
        Box heading = preview.page().elementOf(blocks.get(0)).box(), words = preview.page().elementOf(blocks.get(1)).box();
        assertEquals("only their margins are between two blocks, not the line end in the file", 16f,
                words.y() - heading.y() - heading.height(), 3f);

        type(text, "Heading 0", "Renamed");
        until(() -> preview.page().page().text().contains("Renamed"));
        frames(3);

        float row = text.lineHeight() * (4 * 20);
        text.scrollTo(0f, row);
        until(() -> text.scrollTop() == row);
        frames(3);
        HtmlNode twentieth = preview.page().page().first("body").children().stream()
                .filter(each -> each.is("h2") && each.text().equals("Heading 20")).findFirst().get();
        assertEquals("heading 20 is at the top of both", 0f,
                Box.originIn(preview.page().elementOf(twentieth).box(), scroller.box()).y, 1.5f);

        float at = text.scrollTop();
        scroller.scrollTo(0f, 0f);
        until(() -> scroller.scrollTop() == 0f);
        frames(5);
        assertEquals(at, text.scrollTop(), 0f);
        assertEquals("and stays where the reader put it", 0f, scroller.scrollTop(), 0f);

        type(text, "Renamed", "Again");
        until(() -> preview.page().page().text().contains("Again"));
        frames(3);
        assertEquals("an edit doesn't move it either", 0f, scroller.scrollTop(), 0f);
    }

    /** Pointing at the line between them moves nothing, whatever fraction of a pixel the two halves end on. */
    @Test
    public void pointingAtTheDividerMovesNothing() throws InterruptedException {
        workbench.open(Resource.of(GUIDE));
        frames(12);
        PreviewSplit split = (PreviewSplit) workbench.editors().tabFor(EditorInput.of(Resource.of(GUIDE))).editor();
        SplitView root = (SplitView) split.view();
        MarkdownPreview preview = (MarkdownPreview) split.preview();
        until(() -> preview.page().page() != null);
        for (float share : new float[] {50f, 47.3f, 41.1f, 62.77f}) {
            root.setPercentage(share);
            frames(6);
            String before = places(split.view(), new StringBuilder()).toString();
            point(root.divider());
            frames(6);
            assertTrue(root.divider().isHovered());
            assertEquals("at " + share, before, places(split.view(), new StringBuilder()).toString());
            point(preview.view());
            frames(6);
        }
    }

    private static StringBuilder places(UIElement in, StringBuilder out) {
        for (UIElement each : in.composedChildren()) {
            Box box = each.box();
            if (box != null) out.append(each.getClass().getSimpleName()).append(' ').append(box.x()).append(' ').append(box.y()).append(' ').append(box.width()).append(' ').append(box.height()).append('\n');
            places(each, out);
        }
        return out;
    }

    @Test
    public void choosingBothAgainTurnsThem() throws InterruptedException {
        workbench.open(Resource.of(GUIDE));
        frames(12);
        PreviewSplit split = (PreviewSplit) workbench.editors().tabFor(EditorInput.of(Resource.of(GUIDE))).editor();
        ActionButton both = ((EditorActionsContributor) split.view()).editorActions().get(PreviewLayout.BOTH.ordinal());
        UIElement text = split.text().view(), page = split.preview().view();
        assertTrue("side by side", Box.originIn(page.box(), split.view().box()).x > text.box().width() - 1f);

        clickOn(both);
        frames(3);
        assertTrue("one above the other", Box.originIn(page.box(), split.view().box()).y > text.box().height() - 1f);
        assertTrue("the next one opens the same", WorkbenchSettings.previewBelow(workbench));

        split.choose(PreviewLayout.TEXT);
        clickOn(both);
        assertTrue("coming back to both leaves them as they were", split.isStacked());
        clickOn(both);
        assertFalse(split.isStacked());
    }

    /** Ctrl and the wheel over a page change its text's size, for every preview and not for the text. */
    @Test
    public void theWheelZoomsThePageAloneAndSaysSo() throws InterruptedException {
        workbench.open(Resource.of(GUIDE));
        frames(12);
        PreviewSplit split = (PreviewSplit) workbench.editors().tabFor(EditorInput.of(Resource.of(GUIDE))).editor();
        MarkdownPreview preview = (MarkdownPreview) split.preview();
        until(() -> preview.page().page() != null);
        frames(3);
        float text = split.text().editor().getFontSize();
        UIElement words = preview.page().elementOf(preview.page().page().first("p"));
        assertEquals(20f, words.computedStyle().get(StylePropertyRegistry.FONT_SIZE) * words.computedStyle().effectiveZoom(), 0.1f);

        preview.scroller().scrollTo(0f, 900f);
        until(() -> preview.scroller().scrollTop() == 900f);
        frames(3);
        UIElement top = topmost(preview);
        float at = Box.originIn(top.box(), preview.scroller().box()).y;

        point(preview.scroller());
        TestPlatformService.holdModifiers(CgModifiers.CTRL);
        try {
            for (int i = 0; i < 4; i++) {
                document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(pointedX, pointedY, 0, 0, CgMouseCodes.NONE, false, -1f, 5L + i));
                frames(2);
            }
        } finally {
            TestPlatformService.holdModifiers(0);
        }
        assertEquals(24, preview.fontSize());
        assertEquals(24f, words.computedStyle().get(StylePropertyRegistry.FONT_SIZE) * words.computedStyle().effectiveZoom(), 0.1f);
        assertEquals("the text has its own", text, split.text().editor().getFontSize(), 0f);
        frames(3);
        assertEquals("what was at the top still is", at, Box.originIn(top.box(), preview.scroller().box()).y, 2f);
        FontSizePill pill = (FontSizePill) preview.view().children().get(2);
        assertTrue(pill.isShown());

        preview.resetZoom();
        frames(2);
        assertEquals(20, preview.fontSize());
    }

    /** At a page's or the text's largest and smallest size the wheel is still theirs: the application would zoom with it. */
    @Test
    public void theWheelIsKeptAtTheLargestAndSmallestSize() throws InterruptedException {
        List<Double> left = new ArrayList<>();
        document.input().onWheelLeft(left::add);
        for (CgPath file : List.of(GUIDE, PAGE)) {
            workbench.open(Resource.of(file));
            frames(12);
            PreviewSplit split = (PreviewSplit) workbench.editors().tabFor(EditorInput.of(Resource.of(file))).editor();
            PagePreview preview = (PagePreview) split.preview();
            until(() -> preview.page().page() != null);
            frames(3);
            for (float notch : new float[] {-1f, 1f}) {
                for (int i = 0; i < 100; i++) preview.zoomBy(notch < 0f ? 1 : -1);
                for (int i = 0; i < 100; i++) split.text().editor().zoomBy(notch < 0f ? 1 : -1);
                frames(3);
                for (UIElement under : new UIElement[] {preview.view(), split.text().editor()}) {
                    point(under);
                    TestPlatformService.holdModifiers(CgModifiers.CTRL);
                    try {
                        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(pointedX, pointedY, 0, 0, CgMouseCodes.NONE, false, notch, 5L));
                        frames(2);
                    } finally {
                        TestPlatformService.holdModifiers(0);
                    }
                    assertTrue(file + ", " + notch + " over " + under, left.isEmpty());
                }
            }
            preview.resetZoom();
            split.text().editor().resetZoom();
        }
    }

    private static UIElement topmost(MarkdownPreview preview) {
        for (HtmlNode each : preview.page().page().first("body").children()) {
            UIElement made = preview.page().elementOf(each);
            if (made != null && made.box() != null && Box.originIn(made.box(), preview.scroller().box()).y >= 0f) return made;
        }
        throw new AssertionError("nothing in view");
    }

    /** A link to a part of another file opens that file there, its text and its page. */
    @Test
    public void aLinkIntoAnotherFileOpensItAtThatPart() throws InterruptedException {
        CgPath start = CgPath.of(PROJECT, "notes/start.md");
        workbench.open(Resource.of(start));
        frames(12);
        MarkdownPreview from = (MarkdownPreview) ((PreviewSplit) workbench.editors().tabFor(EditorInput.of(Resource.of(start))).editor()).preview();
        until(() -> from.page().page() != null);
        frames(3);
        LinkBubble bubble = (LinkBubble) from.view().children().get(1);
        point(from.page().elementOf(from.page().page().first("a")));
        assertTrue(bubble.isShown());
        assertEquals("as the project has it", "guide.md#heading-30", bubble.text());

        press();
        until(() -> workbench.editors().tabFor(EditorInput.of(Resource.of(GUIDE))) != null);
        PreviewSplit split = (PreviewSplit) workbench.editors().tabFor(EditorInput.of(Resource.of(GUIDE))).editor();
        MarkdownPreview guide = (MarkdownPreview) split.preview();
        TextEditor text = split.text().editor();
        until(() -> guide.page().page() != null && text.getCaret() > 0);
        frames(12);
        assertEquals("the text's caret is at the heading", text.buffer().document().toString().indexOf("## Heading 30"), text.getCaret());
        Box heading = guide.page().elementOf(HtmlView.target(guide.page().page(), "heading-30")).box();
        float y = Box.originIn(heading, guide.scroller().box()).y;
        assertTrue("and it is in view in the page: " + y, y > -1f && y < guide.scroller().box().height());
    }

    /** An HTML file is a page as wide as its half of the tab, in the colours its stylesheet has now, saved or not. */
    @Test
    public void anHtmlPageFollowsItsTextAndItsStylesheet() throws InterruptedException {
        workbench.open(Resource.of(PAGE));
        frames(12);
        PreviewSplit split = (PreviewSplit) workbench.editors().tabFor(EditorInput.of(Resource.of(PAGE))).editor();
        HtmlPreview preview = (HtmlPreview) split.preview();
        until(() -> preview.page().page() != null && colour(preview) == 0xFFFF0000);

        workbench.open(Resource.of(LOOK));
        frames(12);
        type(workbench.editorFor(LOOK), "#ff0000", "#0000ff");
        workbench.open(Resource.of(PAGE));
        until(() -> colour(preview) == 0xFF0000FF);

        type(split.text().editor(), "Wolves", "Foxes");
        until(() -> preview.page().page().text().contains("Foxes"));
        frames(3);
        assertEquals(0xFF0000FF, colour(preview));

        preview.zoomBy(1);
        assertEquals(110, preview.zoom());
        preview.zoomBy(-2);
        preview.resetZoom();
        assertEquals(100, preview.zoom());
    }

    private static int colour(HtmlPreview preview) {
        UIElement title = preview.page().elementOf(preview.page().page().first("h1"));
        return title == null ? 0 : title.computedStyle().get(StylePropertyRegistry.COLOR);
    }

    private int pointedX, pointedY;

    private void point(UIElement at) {
        Box box = at.box();
        pointedX = Math.round(box.worldX() + Math.min(12f, box.width() / 2f));
        pointedY = Math.round(box.worldY() + box.height() / 2f);
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(pointedX, pointedY, 0, 0, CgMouseCodes.NONE, false, 0f, 1L));
        frames(2);
    }

    private void press() {
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(pointedX, pointedY, 0, 0, 0, true, 0f, 2L));
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(pointedX, pointedY, 0, 0, 0, false, 0f, 3L));
        frames(2);
    }

    @Test
    public void onlyAWebPageGoesToTheBrowser() {
        for (String each : new String[] {"javascript:alert(1)", "file:///c:/a.exe", "a.md", "//x", "https:", "ftp://a/b", "https://a b"}) {
            assertFalse(each, MarkdownPreview.isWeb(each));
        }
        assertTrue(MarkdownPreview.isWeb("https://example.com/a?b=c#d"));
    }

    private static String guide() {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < 60; i++) out.append("## Heading ").append(i).append("\n\nWords of *it*.\n\n");
        return out.toString();
    }

    /** What the text editor knows of a link: where it goes, and what else it could say. */
    @Test
    public void aLinkIsFollowedAndCompletedInTheText() throws InterruptedException {
        CgPath start = CgPath.of(PROJECT, "notes/start.md");
        workbench.open(Resource.of(start));
        until(() -> workbench.editorFor(start) != null && workbench.sourceIndex().crawledFiles().size() > 5);
        TextEditor editor = workbench.editorFor(start);

        DeclarationSite section = follows(editor, "thirty");
        assertEquals(GUIDE, section.resource().asPath());
        assertTrue("at the heading, not the top", section.start().row() > 0);
        assertEquals("https", follows(editor, "the web").resource().scheme());
        assertNull(follows(editor, "See"));

        assertTrue(completes(editor, "[a](").contains("../"));
        assertTrue(completes(editor, "[a](../").containsAll(List.of("guide.md", "notes/")));
        assertTrue(completes(editor, "[a](../gui").contains("guide.md"));
        assertTrue(completes(editor, "[a](../guide.md#heading-").contains("heading-30"));
        assertTrue(completes(editor, "```ja").contains("java"));
        assertEquals("prose completes nothing", List.of(), completes(editor, "a word"));
        assertEquals("the end of a block names no language", List.of(), completes(editor, "```java\n```"));
    }

    private DeclarationSite follows(TextEditor editor, String words) throws InterruptedException {
        List<Versioned<SymbolInfo>> answers = new ArrayList<>();
        editor.languageServices().resolver().resolveAt(editor.getText().indexOf(words) + 1, answers::add);
        until(() -> !answers.isEmpty());
        return answers.get(0).value() == null ? null : answers.get(0).value().declaration();
    }

    private List<String> completes(TextEditor editor, String text) throws InterruptedException {
        editor.setText(text);
        int from = text.length();
        while (from > 0 && Character.isLetterOrDigit(text.charAt(from - 1))) from--;
        List<Versioned<CompletionList>> answers = new ArrayList<>();
        editor.languageServices().completion().complete(CompletionProvider.Request.explicit(text.length(), text.substring(from)), answers::add);
        until(() -> !answers.isEmpty());
        List<String> labels = new ArrayList<>();
        for (CompletionItem each : answers.get(0).value().items()) labels.add(each.label());
        return labels;
    }
}
