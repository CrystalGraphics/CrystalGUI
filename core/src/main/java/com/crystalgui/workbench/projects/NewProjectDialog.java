package com.crystalgui.workbench.projects;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.TransferPicture;
import com.crystalgui.ui.service.TransferProvider;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.widget.display.UIImage;
import com.crystalgui.widget.overlay.Tooltip;
import java.util.function.Consumer;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.image.ImageRules;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.project.ProjectFolders;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.AnchoredPlacement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Switch;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.image.ImagePicker;
import com.crystalgui.widget.image.PickedImage;
import com.crystalgui.widget.composite.ColorSelector;
import com.crystalgui.widget.config.control.ColorControl;
import com.crystalgui.widget.overlay.Dialog;
import com.crystalgui.widget.overlay.Dropdown;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.widget.text.UIText;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Asks a new project's icon, name, colour and what it starts from, then has the server make it. It floats over the
 * desktop without blocking it.
 *
 * <pre>{@code
 * NewProjectDialog.open(view, workspace, entries, true, false,
 *         (id, newWindow) -> openProject(id, newWindow));
 * }</pre>
 *
 * <p>The icon tile offers the colours and a picture, which an {@link ImagePicker} takes in a second window over this
 * one. {@code from} must be in a document;
 * with none, nothing opens, and while one is open already, asking again only brings the keyboard back to it.</p>
 */
public final class NewProjectDialog {

    public static final String CLASS = "new-project";

    private static final String ON = "on";
    /** On the "+" swatch once it holds a colour of one's own. */
    private static final String FILLED = "filled";
    private static final String COVERED = "covered";
    private static final String ICON_MENU = "new-project-icon-menu";

    /** What a project can start with. */
    private enum Kind {
        JAVA("Java", "Main.java", true, false),
        JS("JavaScript", "Main.js", false, true),
        BOTH("Both", "Java and JS", true, true),
        EMPTY("Empty", "No code", false, false);

        final String title, line;
        final boolean java, js;

        Kind(String title, String line, boolean java, boolean js) {
            this.title = title;
            this.line = line;
            this.java = java;
            this.js = js;
        }
    }

    private final Dialog dialog = new Dialog("New Project");
    private final UIElement form = part("new-project-form");
    private final Button tile = new Button("");
    /** The field the tile and the name share. */
    private final UIElement head = part("new-project-head");
    private final TextField name = new TextField();
    private final UIText note = text("", "new-project-note");
    private final Map<Kind, Button> cards = new EnumMap<>(Kind.class);
    private static final String ICON_SHEET = "crystalgui:apps/projects";

    private final Dropdown copy = new Dropdown();
    private final Switch apart = new Switch();
    private final Button create = new Button("Create");

    private final WorkspaceClient workspace;
    private final List<FsMessages.ProjectEntry> existing;
    private final BiConsumer<String, Boolean> made;

    private Kind kind = Kind.JAVA;
    /** The project being copied, or null when starting from a {@link #kind}. */
    @Nullable
    private FsMessages.ProjectEntry source;
    private int color;
    private boolean newWindow;
    @Nullable
    private PickedImage picture;
    @Nullable
    private Popover iconMenu;
    /** The colour picker while it is open. */
    @Nullable
    private Dialog colors;
    @Nullable
    private ProjectIcon icon;
    /** What {@link #icon} was built from. */
    private List<Object> shown = List.of();
    /** The picture window while it is open. */
    @Nullable
    private Dialog picker;

    /**
     * @param existing     the projects there are, offered to copy and whose names are taken
     * @param chooseWindow whether there is a project open to keep, so where to open the new one is asked
     * @param inThisWindow the choice the dialog starts with
     * @param made         given the new project's id, and whether it was asked for in a window of its own
     */
    public static NewProjectDialog open(UIElement from, WorkspaceClient workspace,
                                        List<FsMessages.ProjectEntry> existing, boolean chooseWindow,
                                        boolean inThisWindow, BiConsumer<String, Boolean> made) {
        NewProjectDialog asked = new NewProjectDialog(workspace, existing, chooseWindow, inThisWindow, made);
        UIDocument window = from.document();
        if (window == null) return asked;
        if (window.querySelector("." + CLASS + " .new-project-name") instanceof UIElement already) {
            window.focus().requestFocus(already);
            return asked;
        }
        window.addOverlay(asked.dialog, null);
        asked.styleCopyList(window);
        asked.dialog.removeWhenClosed();
        asked.dialog.show();
        window.focus().requestFocus(asked.name);
        asked.name.selectAll();
        return asked;
    }

    private NewProjectDialog(WorkspaceClient workspace, List<FsMessages.ProjectEntry> existing, boolean chooseWindow,
                             boolean inThisWindow, BiConsumer<String, Boolean> made) {
        this.workspace = workspace;
        this.existing = List.copyOf(existing);
        this.made = made;
        this.color = existing.size() % ProjectFolders.COLORS;
        this.newWindow = chooseWindow && !inThisWindow;
        dialog.addClass(CLASS);
        dialog.addClass(Dialog.FLOATING_CLASS);
        dialog.onClosed.connect(() -> {
            if (picker != null) picker.close();
            if (iconMenu != null) iconMenu.hide();
        });

        form.append(identity());
        form.append(templates());
        UIElement options = options(chooseWindow);
        if (options != null) form.append(options);
        form.append(foot());
        dialog.getContent().append(form);

        name.onTextChanged.connect(typed -> refresh());
        name.onSubmit.connect(typed -> create());
        name.setText(untitled());
        refresh();
    }

    // ── The form ────────────────────────────────────────────────────────────

    private UIElement identity() {
        UIElement identity = part("new-project-identity");
        tile.addClass("new-project-tile");
        tile.onPressed.connect(this::showIconMenu);
        head.append(tile);
        name.addClass("new-project-name");
        head.append(name);
        identity.append(head);
        identity.append(note);
        return identity;
    }

    /** The icon's colours and picture, under the tile. */
    private void showIconMenu() {
        UIDocument window = tile.document();
        if (window == null) return;
        // Built per press, and in the top layer: inside the tile, a press on a colour would press the tile
        Popover menu = new Popover().removeWhenHidden();
        menu.addClass(ICON_MENU);
        UIElement row = part("new-project-swatches");
        List<Button> swatches = new ArrayList<>();
        for (int i = 0; i < ProjectFolders.COLORS; i++) {
            int chosen = i;
            Button swatch = new Button("");
            swatch.addClass("new-project-swatch");
            swatch.addClass("project-color-" + i);
            swatch.setState(ON, i == color);
            swatch.onPressed.connect(() -> {
                color = chosen;
                for (int each = 0; each < swatches.size(); each++) swatches.get(each).setState(ON, each == color);
                refresh();
            });
            swatches.add(swatch);
            row.append(swatch);
        }
        Button own = new Button("");
        own.addClass("new-project-swatch");
        own.addClass("new-project-custom");
        if (ProjectFolders.isCustomColor(color)) {
            own.setState(ON, true);
            own.setState(FILLED, true);
            ProjectIcon.paint(own, color);
        }
        own.onPressed.connect(() -> {
            menu.hide();
            enterColors();
        });
        row.append(own);
        menu.append(row);
        menu.append(pictureRow(menu));
        // Dropped or pasted on the menu, a picture goes to the page as if it had been dropped there
        TransferProvider.of(TransferFiles.class, "Paste picture", files -> handOver(menu, page -> page.take(files)))
                .on(menu);
        TransferProvider.of(TransferPicture.class, "Paste picture", copied -> handOver(menu, page -> page.take(copied)))
                .on(menu);
        TransferProvider.of(String.class, "Paste SVG", text -> handOver(menu, page -> page.take(text))).on(menu);
        menu.setFocusPolicy(FocusPolicy.CLICK_NOT_TABBABLE);
        menu.onKeyDown.connect(event -> {
            if (event.getKeyCode() != CgKeyCodes.KEY_V || !CgModifiers.hasCtrl(event.getModifiers())) return;
            UiClipboard.process().pasteOr(menu, () -> { });
            event.stopPropagation();
        });
        iconMenu = menu;
        window.topLayerNode().append(menu);
        menu.setPreferredSide(AnchoredPlacement.Side.BOTTOM, 4f);
        menu.showFor(tile, tile);
        // So Ctrl+V comes here and not to the name; as a press, which draws no focus ring
        window.focus().requestPointerFocus(menu);
    }

    /** Choosing a picture, or the chosen one with its bin. */
    private UIElement pictureRow(Popover menu) {
        UIElement row = part("new-project-picture-row");
        Button choose = new Button();
        choose.addClass("new-project-choose");
        // A button lays out what it is given in a column of its own, so the row is an element inside it
        UIElement content = part("new-project-picture-content");
        if (picture == null) {
            content.append(part("new-project-picture-glyph"));
        } else {
            UIImage thumb = new UIImage(picture.address());
            thumb.addClass("new-project-thumb");
            thumb.setHitTest(false);
            content.append(thumb);
        }
        UIText label = new UIText(picture == null ? "Choose picture\u2026" : "Change picture\u2026");
        label.addClass("new-project-picture-label");
        label.setHitTest(false);
        content.append(label);
        choose.append(content);
        choose.onPressed.connect(() -> {
            menu.hide();
            enterPicker();
        });
        row.append(choose);
        if (picture != null) {
            Button remove = new Button();
            remove.addClass("new-project-remove");
            Tooltip.attach(remove, "Remove picture");
            remove.onPressed.connect(() -> {
                picture = null;
                menu.hide();
                refresh();
            });
            row.append(remove);
        }
        return row;
    }

    private void handOver(Popover menu, Consumer<ImagePicker> give) {
        menu.hide();
        ImagePicker page = enterPicker();
        if (page != null) give.accept(page);
    }

    /** Any colour at all, from the picker floating under the tile; the icon follows it as it is dragged. */
    private void enterColors() {
        UIDocument window = tile.document();
        if (window == null || colors != null) return;
        ColorSelector selector = new ColorSelector();
        selector.setInitialColor(shownColor());
        selector.onColorChanged.connect(argb -> {
            color = ProjectFolders.customColor(argb);
            refresh();
        });
        Dialog over = new Dialog("Icon color");
        over.addClass(ColorControl.PICKER_DIALOG_CLASS);
        over.addClass(Dialog.FLOATING_CLASS);
        over.getContent().append(selector);
        colors = over;
        over.onClosed.connect(() -> colors = null);
        window.addOverlay(over, null);
        over.removeWhenClosed();
        over.show();
        over.placeBeside(tile, AnchoredPlacement.Side.BOTTOM, 4f);
    }

    /** The colour the tile shows now, a preset's as the theme has it. */
    private int shownColor() {
        String from = icon == null ? null : icon.variable("--project-from");
        boolean hex = from != null && from.length() == 7 && from.charAt(0) == '#';
        return 0xFF000000 | (hex ? Integer.parseInt(from.substring(1), 16) : 0xFFFFFF);
    }

    private UIElement templates() {
        UIElement row = part("new-project-kinds");
        for (Kind each : Kind.values()) {
            Button card = new Button("");
            card.addClass("new-project-kind");
            card.setState(each.name().toLowerCase(Locale.ROOT), true);
            UIElement marks = part("new-project-marks");
            if (each.java) marks.append(part("new-project-java"));
            if (each.js) marks.append(part("new-project-js"));
            if (each == Kind.EMPTY) marks.append(part("new-project-folder"));
            card.append(marks);
            card.append(text(each.title, "new-project-kind-title"));
            card.append(text(each.line, "new-project-kind-line"));
            card.onPressed.connect(() -> {
                kind = each;
                refresh();
            });
            cards.put(each, card);
            row.append(card);
        }
        return row;
    }

    // The list's rows are in the dropdown's shadow tree, which the theme's rules for a project icon don't reach
    private void styleCopyList(UIDocument window) {
        StyleSheet icons = StyleSheetRegistry.of(ICON_SHEET);
        ShadowRoot list = copy.shadowRoot();
        window.styles().addStylesheet(icons, list);
        dialog.onClosed.connect(() -> window.styles().removeStylesheet(icons, list));
        dialog.onClosed.connect(() -> {
            if (colors != null) colors.close();
        });
    }

    /** The grouped list under the cards, or null when there is nothing to ask. */
    @Nullable
    private UIElement options(boolean chooseWindow) {
        if (existing.isEmpty() && !chooseWindow) return null;
        UIElement group = part("new-project-group");
        if (!existing.isEmpty()) {
            // An empty tile, so its label lines up with the projects'
            copy.addOption("None", () -> part("new-project-none"));
            for (FsMessages.ProjectEntry entry : existing) {
                copy.addOption(entry.displayName(), () -> ProjectIcon.of(workspace, entry));
            }
            copy.select(0);
            copy.onSelectionChanged.connect(index -> {
                source = index <= 0 ? null : existing.get(index - 1);
                refresh();
            });
            group.append(option("Copy from", copy));
        }
        if (chooseWindow) {
            apart.setChecked(newWindow);
            apart.onCheckedChanged.connect(on -> newWindow = on);
            group.append(option("Open in a new window", apart));
        }
        return group;
    }

    private static UIElement option(String label, UIElement control) {
        UIElement row = part("new-project-option");
        row.append(text(label, "new-project-option-label"));
        row.append(control);
        return row;
    }

    private UIElement foot() {
        UIElement foot = part("new-project-foot");
        create.addClass("new-project-create");
        create.onPressed.connect(this::create);
        foot.append(create);
        return foot;
    }

    // ── What it will be ─────────────────────────────────────────────────────

    private String untitled() {
        String free = "untitled";
        for (int i = 1; taken(free); i++) free = "untitled" + i;
        return free;
    }

    private boolean taken(String id) {
        return existing.stream().anyMatch(entry -> entry.id().equals(id));
    }

    /** Shows the icon and the choices as they stand, and answers whether it can be made. */
    private boolean refresh() {
        String id = ProjectFolders.idFor(name.getText());
        String wrong = id.isEmpty() ? "Use at least one letter or number."
                : taken(id) ? "A project called \u201c" + id + "\u201d already exists." : null;
        say(wrong);
        create.setEnabled(wrong == null);
        // A copy brings its own files
        cards.forEach((each, card) -> {
            card.setState(ON, source == null && each == kind);
            card.setEnabled(source == null);
        });
        showIcon();
        return wrong == null;
    }

    /** The tile's icon, built anew only when what it shows changes: a change of colour fades the one that is there. */
    private void showIcon() {
        List<Object> shows = Arrays.asList(name.getText(), picture, source);
        if (icon != null && shows.equals(shown)) {
            icon.setColor(color);
            return;
        }
        shown = shows;
        icon = new ProjectIcon(name.getText(), color);
        icon.setHitTest(false);
        if (picture != null) icon.draw(picture.address(), null);
        else if (source != null) icon.fetch(workspace, source.id(), source.icon(), source.iconDark());
        tile.removeAll();
        tile.append(icon);
        UIElement badge = part("new-project-badge");
        badge.setHitTest(false);
        tile.append(badge);
    }

    /** Says what is wrong under the name, or nothing. */
    private void say(@Nullable String wrong) {
        note.setText(wrong == null ? "" : wrong);
        note.setState("error", wrong != null);
        head.setState("error", wrong != null);
    }

    // ── The picture window ──────────────────────────────────────────────────

    /** Opens the picker over this dialog, which takes no input until it closes. */
    @Nullable
    private ImagePicker enterPicker() {
        UIDocument window = tile.document();
        if (window == null || picker != null) return null;
        ImagePicker page = new ImagePicker(ImageRules.ICON);
        Dialog over = new Dialog("Project icon");
        over.addClass(CLASS);
        over.addClass("new-project-picture");
        over.addClass(Dialog.FLOATING_CLASS);
        over.getContent().append(page);
        picker = over;
        page.onCancelled.connect(over::close);
        page.onPicked.connect(picked -> {
            picture = picked;
            refresh();
            over.close();
        });
        over.onClosed.connect(() -> {
            picker = null;
            dialog.setInert(false);
            dialog.setState(COVERED, false);
            window.focus().requestFocus(tile);
        });
        dialog.setInert(true);
        dialog.setState(COVERED, true);
        Box under = dialog.box();
        if (under != null) over.layout(l -> l.width(under.width()).height(under.height()));
        window.addOverlay(over, null);
        over.removeWhenClosed();
        over.show();
        over.placeOver(dialog);
        window.focus().requestFocus(page);
        return page;
    }

    // ── Making it ───────────────────────────────────────────────────────────

    private void create() {
        if (!refresh()) return;
        create.setEnabled(false);
        create.setText("Creating\u2026");
        FsMessages.CreateProjectRequest request = new FsMessages.CreateProjectRequest(name.getText().trim(),
                source == null && kind.java, source == null && kind.js).color(color);
        if (source != null) request = request.copyOf(source.id(), picture == null);
        workspace.createProject(request)
                .then(entry -> give(entry.id(), picture))
                .onError(failure -> {
                    say("The server could not create it: " + failure.detail());
                    create.setText("Create");
                    create.setEnabled(true);
                });
    }

    /** Writes the chosen icon into the project that now exists, then hands it on. */
    private void give(String id, @Nullable PickedImage icon) {
        if (icon == null) {
            done(id);
            return;
        }
        // Every project is made with its .crystal folder, so there is none to make first
        workspace.files()
                .create(Resource.of(CgPath.of(id, ".crystal/icon." + icon.extension())), icon.bytes())
                .then(written -> doneWithIcon(id))
                .onError(failure -> {
                    CrystalGuiCore.LOGGER.warn("[cgui] could not give {} its icon: {}", id, failure.detail());
                    done(id);
                });
    }

    /** Listed and fetched first, so what opens has the picture at once rather than the initials. */
    private void doneWithIcon(String id) {
        workspace.projects().then(entries -> {
            for (FsMessages.ProjectEntry entry : entries) {
                if (!entry.id().equals(id) || entry.icon().hash().isEmpty()) continue;
                workspace.iconAddress(id, entry.icon()).always(() -> done(id));
                return;
            }
            done(id);
        }).onError(failure -> done(id));
    }

    private void done(String id) {
        dialog.close();
        made.accept(id, newWindow);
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
}
