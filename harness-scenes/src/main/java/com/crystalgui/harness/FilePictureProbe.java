package com.crystalgui.harness;

import com.crystalgui.workbench.search.FindExtension;
import com.crystalgui.workbench.search.FindPanel;
import com.crystalgui.fs.Resource;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.html.view.HtmlFrame;
import com.crystalgui.widget.media.UIVideo;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.fs.CgPath;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.screen.ZoomCommands;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.workbench.chrome.palette.QuickPick;
import com.crystalgui.widget.overlay.MenuItem;
import com.crystalgui.workbench.chrome.menu.MenuBarView;
import com.crystalgui.workbench.chrome.palette.CommandPalette;
import com.crystalgui.workbench.region.DockRegion;
import com.crystalgui.workbench.view.ViewContainer;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgui.workbench.Workbench;
import com.crystalgui.desktop.app.AppDocument;
import com.crystalgui.workbench.preview.MarkdownPreview;
import com.crystalgui.workbench.preview.PagePreview;
import com.crystalgui.workbench.preview.PreviewLayout;
import com.crystalgui.workbench.preview.PreviewSplit;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.List;

/**
 * Opens files in the editor, one after another, and has each photographed: its text and its preview side by side. A Markdown
 * page has the pointer on its first link in view and its text zoomed by a step and back, so the address and the size show.
 * A shot that names a word shows its documentation, with {@code .link=java:java.util.List} as if the pointer were on
 * that link in it. {@code -Dcrystalgui.harness.desktop.filePicture.layout=PREVIEW} shows
 * the preview alone, and {@code .options=project} opens that panel and its ⋮ menu, or with {@code .side=0.06} makes
 * it that share of the window and puts the pointer on it. {@code .zoomIn=true} zooms in a step, for the zoom's bubble,
 * {@code .zoomText=true} the text, for its own, and {@code .fold=16} folds the block at that row.
 * {@code .menu=main/view} opens that menu of the menu bar, with the pointer on its second row.
 * {@code .palette=true} photographs the command palette coming and going, a tenth as fast, and prints its first run at full speed.
 * {@code .run=true} runs the file, a script, and waits for what it opens. A page is waited for, with the stylesheets and pictures of a big one.
 */
public final class FilePictureProbe {

    private static final long WAIT_NANOS = 2_500_000_000L, ENGINE_NANOS = 15_000_000_000L;
    private static final PreviewLayout LAYOUT = PreviewLayout.valueOf(System.getProperty("crystalgui.harness.desktop.filePicture.layout", "BOTH"));

    private static final String OPTIONS = System.getProperty("crystalgui.harness.desktop.filePicture.options");

    private static final float SIDE = Float.parseFloat(System.getProperty("crystalgui.harness.desktop.filePicture.side", "0"));

    private static final boolean RUN = Boolean.getBoolean("crystalgui.harness.desktop.filePicture.run");

    private static final boolean PALETTE = Boolean.getBoolean("crystalgui.harness.desktop.filePicture.palette");
    /** The palette's pictures, and the one it is told to close at. */
    private static final int PALETTE_SHOTS = 28, PALETTE_CLOSE = 20;
    private int paletteShot = -1;
    @Nullable
    private volatile QuickPick palette;
    private volatile long paletteOpened;

    /** A file, the row of its text to put at the top, and the word whose documentation shows, or null. */
    public record Shot(CgPath file, int row, @Nullable String word) {
    }

    private final int startFrame;
    private final List<Shot> shots;
    private final AppDocument application;
    private final Workbench workbench;
    private int frame, at = -1, stage;
    private long since;
    /** Whether the application has done what was last asked of it: it may be seconds behind, making a page. */
    private volatile boolean ran = true;
    /** {@link #made()}, as the application last answered it. */
    private volatile boolean isMade;

    public FilePictureProbe(int startFrame, List<Shot> shots, AppDocument application, Workbench workbench) {
        this.startFrame = startFrame;
        this.shots = shots;
        this.application = application;
        this.workbench = workbench;
    }

    /** @return the name to capture this frame as, or null. {@link #done()} once the last was taken */
    @Nullable
    public String frame() {
        if (frame++ < startFrame || done()) return null;
        long now = System.nanoTime();
        long fast = paletteOpened == 0 ? -1 : (now - paletteOpened) / 1_000_000L;
        if (fast >= 0 && fast < 1300) return String.format("palette-fast-%04d", fast);
        if (at >= 0 && now - since < (stage > 0 && (RUN || shots.get(at).word() != null || System.getProperty("crystalgui.harness.desktop.filePicture.keys") != null) ? ENGINE_NANOS : WAIT_NANOS)) return null;
        // A big page is only made some seconds after its file opens: shown, then given its wait again for its pictures
        if (!ran) {
            since = now;
            return null;
        }
        if (at >= 0 && stage == 1 && !isMade && now - since < ENGINE_NANOS) {
            // On the application's sequence: asking a tab for its view may build it
            application.execute(() -> isMade = made());
            return null;
        }
        since = now;
        if (at < 0 || stage == 3) {
            if (at++ >= 0 && done()) return null;
            stage = 0;
            isMade = false;
            run(() -> {
                workbench.open(Resource.of(shots.get(at).file()));
                if (OPTIONS != null) workbench.showPanel(OPTIONS);
                if (SIDE > 0f) workbench.regions().setWeight(DockRegion.SIDEBAR, SIDE);
            });
        } else if (stage == 1) {
            run(this::settle);
        } else if (PALETTE && paletteShot < PALETTE_SHOTS) {
            if (paletteShot == -1) run(() -> palette(false));
            if (paletteShot == 0) run(() -> palette(true));
            if (paletteShot == PALETTE_CLOSE) run(() -> palette.hide());
            // The first run has its usual wait, then a picture every quarter second
            since = paletteShot++ < 0 ? now : now - WAIT_NANOS + 250_000_000L;
            return paletteShot > 1 ? "palette-" + (paletteShot < 11 ? "0" : "") + (paletteShot - 1) : null;
        } else {
            stage++;
            String name = shots.get(at).file().name().replace('.', '-') + "-" + shots.get(at).row();
            return shots.get(at).word() == null ? name : name + "-" + shots.get(at).word().replaceAll("\\W+", "-");
        }
        stage++;
        return null;
    }

    private void palette(boolean slowly) {
        application.document().timeline().playbackRate(slowly ? 0.1 : 1);
        QuickPick opened = palette = CommandPalette.open(application.document());
        if (slowly) return;
        long began = paletteOpened = System.nanoTime();
        application.document().scheduler().afterLayout(application.document(), (delta, self) -> {
            long at = (System.nanoTime() - began) / 1_000_000L;
            var look = opened.getStyle().getGeneralGroup();
            System.out.println("[palette] " + at + "ms opacity " + look.opacity() + (opened.box() == null ? " gone" : " " + opened.box().localToWorld()).replaceAll("\\s+", " "));
            if (at > 900 && opened.isOpen()) opened.hide();
            if (at > 1500) self.disconnect();
        });
    }

    public boolean done() {
        return at >= shots.size();
    }

    private void run(Runnable what) {
        ran = false;
        application.execute(() -> {
            what.run();
            ran = true;
        });
    }

    /** Whether the file has no page to show, or has shown it. */
    private boolean made() {
        String theme = System.getProperty("crystalgui.harness.desktop.filePicture.theme");
        if (theme != null) workbench.root().document().setTheme(theme);
        // What to find, and after "=>" what to replace it with, in the Find tool window
        String find = System.getProperty("crystalgui.harness.desktop.filePicture.find");
        if (find != null && workbench.revealPanel(FindExtension.TYPE)) {
            FindPanel panel = workbench.find("find-panel", FindPanel.class);
            String[] wanted = find.split("=>", 2);
            if (wanted.length > 1) {
                panel.showReplace(true);
                panel.replaceField().setText(wanted[1]);
            }
            panel.search(wanted[0]);
        }
        TextEditor text = workbench.editorFor(shots.get(at).file());
        PreviewSplit split = text == null ? null : PreviewSplit.around(text);
        if (text == null) return false;
        if (split == null || !(split.preview() instanceof PagePreview preview)) return true;
        return preview.page().box() != null && preview.page().box().height() > 0f;
    }

    private void settle() {
        if (Boolean.getBoolean("crystalgui.harness.desktop.filePicture.zoomText")) {
            TextEditor shown = workbench.editorFor(shots.get(at).file());
            application.document().scheduler().after(shown, 1.5, () -> shown.zoomBy(1));
        }
        if (Boolean.getBoolean("crystalgui.harness.desktop.filePicture.zoomIn")) {
            application.document().scheduler().after(workbench.regions().root(), 1.5,
                    () -> Commands.process().run(ZoomCommands.ZOOM_IN, CommandContext.of(workbench.regions().root())));
        }
        if (OPTIONS != null) {
            for (UIElement each : application.document().composedSubtree()) {
                if (!(each instanceof ViewContainer panel) || !panel.containerId().equals(OPTIONS)) continue;
                if (SIDE > 0f) {
                    Vector2f p = Transform2D.apply(panel.box().localToWorld(), 20f, panel.box().height() * 0.5f);
                    application.document().input().consumeMouseEvent(new CgSystemInput.Mouse.Event((int) p.x, (int) p.y, 0, 0,
                            CgMouseCodes.NONE, false, 0f, System.currentTimeMillis()));
                    return;
                }
                for (UIElement part : panel.composedSubtree()) {
                    if (part instanceof ActionButton button && part.hasClass(ViewContainer.OPTIONS_CLASS)) {
                        button.onPressed.emit();
                        return;
                    }
                }
            }
        }
        String menu = System.getProperty("crystalgui.harness.desktop.filePicture.menu");
        if (menu != null) {
            for (UIElement each : application.document().composedSubtree()) {
                if (each instanceof MenuBarView bar) application.document().scheduler().after(bar, 1f, () -> {
                    bar.open(MenuId.of(menu));
                    bar.document().scheduler().after(bar, 0.5f, () -> {
                        for (UIElement row : application.document().composedSubtree()) {
                            if (!(row instanceof MenuItem) || row.box() == null) continue;
                            Vector2f p = Transform2D.apply(row.box().localToWorld(), 60f, row.box().height() * 1.5f);
                            application.document().input().consumeMouseEvent(new CgSystemInput.Mouse.Event((int) p.x, (int) p.y, 0, 0,
                                    CgMouseCodes.NONE, false, 0f, System.currentTimeMillis()));
                            return;
                        }
                    });
                });
            }
        }
        // A left click at "x,y" of the app's document, which starts under its window's title bar
        String click = System.getProperty("crystalgui.harness.desktop.filePicture.click");
        if (click != null) application.document().scheduler().after(workbench.regions().root(), 5f, () -> {
            String[] xy = click.split(",");
            int x = Integer.parseInt(xy[0].trim()), y = Integer.parseInt(xy[1].trim());
            for (boolean down : new boolean[] {true, false}) {
                application.document().input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0,
                        CgMouseCodes.LEFT_BUTTON, down, 0f, System.currentTimeMillis()));
            }
        });
        // Keys pressed on the first player shown, as CgKeyCodes names less KEY_: "F" or "PERIOD,PERIOD"
        String keys = System.getProperty("crystalgui.harness.desktop.filePicture.keys");
        if (keys != null) application.document().scheduler().after(workbench.regions().root(), 0.5f, () -> press(keys));
        TextEditor text = workbench.editorFor(shots.get(at).file());
        PreviewSplit split = text == null ? null : PreviewSplit.around(text);
        if (text != null) text.scrollTo(0f, text.lineHeight() * shots.get(at).row());
        if (text != null && RUN) application.document().scheduler().after(text, 5f, () -> Commands.process().run("script.run", CommandContext.of(text)));
        int fold = Integer.getInteger("crystalgui.harness.desktop.filePicture.fold", -1);
        if (text != null && fold >= 0) text.toggleFoldAt(fold);
        String word = shots.get(at).word();
        if (text != null && word != null) {
            text.setCaret(Math.max(0, text.getText().indexOf(word)));
            // Asked again until its engine has read the file
            for (int seconds = 1; seconds < 14; seconds += 3) {
                application.document().scheduler().after(text, seconds, () -> {
                    if (text.documentationPopup() == null || !text.documentationPopup().isOpen()) text.showQuickDocumentation();
                });
            }
            String link = System.getProperty("crystalgui.harness.desktop.filePicture.link");
            if (link != null) application.document().scheduler().after(text, 14f, () -> {
                if (text.documentationPopup() != null) text.documentationPopup().onLinkHovered.emit(link);
            });
        }
        if (split == null) return;
        split.choose(LAYOUT);
        String stacked = System.getProperty("crystalgui.harness.desktop.filePicture.stacked");
        if (stacked != null) split.setStacked(Boolean.parseBoolean(stacked));
        // Alone, a preview has no text to follow: its row is how many pixels down it is
        if ((shots.get(at).row() == 0 || LAYOUT == PreviewLayout.PREVIEW) && split.preview() instanceof PagePreview page) page.scroller().scrollTo(0f, shots.get(at).row());
        if (!(split.preview() instanceof MarkdownPreview preview)) return;
        application.document().scheduler().after(text, 1.2, () -> {
            preview.zoomBy(1);
            preview.zoomBy(-1);
            UIElement link = shown(preview, preview.page().page());
            if (link == null) return;
            Box box = link.box();
            Vector2f p = Transform2D.apply(box.localToWorld(), 6f, box.height() * 0.5f);
            application.document().input().consumeMouseEvent(new CgSystemInput.Mouse.Event((int) p.x, (int) p.y, 0, 0,
                    CgMouseCodes.NONE, false, 0f, System.currentTimeMillis()));
        });
    }

    private void hoverTimeline(UIVideo video) {
        for (UIElement part : video.composedSubtree()) {
            if (!part.hasClass("media-bar-timeline") || part.box() == null) continue;
            Box box = part.box();
            Vector2f p = Transform2D.apply(box.localToWorld(), box.width() * 0.4f, box.height() * 0.5f);
            application.document().input().consumeMouseEvent(new CgSystemInput.Mouse.Event((int) p.x, (int) p.y, 0, 0,
                    CgMouseCodes.NONE, false, 0f, System.currentTimeMillis()));
            return;
        }
    }

    private void press(String keys) {
        List<UIElement> all = new ArrayList<>();
        for (UIElement each : application.document().composedSubtree()) {
            all.add(each);
            // A page's content is in its frame's own document, which takes its keys through the frame
            if (each instanceof HtmlFrame frame) {
                for (UIElement in : frame.inner().composedSubtree()) all.add(in);
            }
        }
        for (UIElement each : all) {
            if (!(each instanceof UIVideo video) || video.box() == null) continue;
            if (video.document() != application.document()) {
                for (UIElement at : all) {
                    if (at instanceof HtmlFrame frame) application.document().focus().requestPointerFocus(frame);
                }
            }
            video.document().focus().requestPointerFocus(video);
            for (String key : keys.split(",")) {
                // Not a key: the pointer on the timeline, for what a hover there shows
                if (key.equals("HOVER")) {
                    hoverTimeline(video);
                    continue;
                }
                try {
                    int code = CgKeyCodes.class.getField("KEY_" + key).getInt(null);
                    for (boolean down : new boolean[] {true, false}) {
                        application.document().input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event((char) 0,
                                code, down, false, System.currentTimeMillis()));
                    }
                } catch (ReflectiveOperationException unknown) {
                    throw new IllegalArgumentException("No key " + key, unknown);
                }
            }
            return;
        }
        // A page builds its video some frames after its file opens
        application.document().scheduler().after((UIElement) application.document().root(), 0.25, () -> press(keys));
    }

    @Nullable
    private static UIElement shown(MarkdownPreview preview, HtmlNode in) {
        for (HtmlNode each : in.children()) {
            UIElement made = each.is("a") && each.attribute("href") != null ? preview.page().elementOf(each) : null;
            if (made != null && made.box() != null) {
                float y = Box.originIn(made.box(), preview.scroller().box()).y;
                if (y > 0f && y < preview.scroller().box().height() - 40f) return made;
            }
            UIElement below = shown(preview, each);
            if (below != null) return below;
        }
        return null;
    }
}
