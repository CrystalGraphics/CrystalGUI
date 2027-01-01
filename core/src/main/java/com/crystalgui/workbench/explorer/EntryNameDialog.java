package com.crystalgui.workbench.explorer;

import java.nio.file.Path;
import com.crystalgui.text.lang.SymbolInfo;
import com.crystalgui.render.texture.asset.SystemIcons;
import com.crystalgui.fs.CgPath;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.texture.asset.FileIconTheme;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.display.SymbolIcon;
import com.crystalgui.widget.overlay.Confirmation;
import com.crystalgui.widget.text.UIText;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Names a file or folder, new or renamed, on a card wearing the {@link SymbolIcon} its row in the tree will.
 *
 * <pre>{@code
 * EntryNameDialog.file("New File").in(parent).taken(tree::holds).open(row, name -> create(parent.resolve(name)));
 * EntryNameDialog.file("New JavaScript File").suffix(".js").in(parent).open(row, name -> write(name));
 * EntryNameDialog.folder("New Package").dotted().in(parent).open(row, this::makePackages);
 * EntryNameDialog.file("Rename File").renaming(path.name()).in(path.parent()).open(row, name -> rename(path, name));
 * }</pre>
 *
 * <ul>
 *   <li>The name handed on is trimmed and well formed, as typed: a {@link #suffix} is not added to it.</li>
 *   <li>The answer is disabled, with the reason under the field, while the name cannot be used.</li>
 * </ul>
 */
final class EntryNameDialog {

    private static final String CARD_CLASS = "new-entry";
    private static final String PROBLEM_CLASS = "new-entry-problem";
    private static final String UNNAMED = "untitled";

    private final String title;
    private final boolean directory;
    private String suffix = "";
    private boolean dotted;
    @Nullable
    private String renamed;
    @Nullable
    private SymbolInfo declared;
    @Nullable
    private Path disk;
    @Nullable
    private CgPath parent;
    private Predicate<String> taken = name -> false;

    private final SymbolIcon icon = new SymbolIcon();
    private final TextField field = new TextField();
    private final UIText problem = new UIText("");

    private EntryNameDialog(String title, boolean directory) {
        this.title = title;
        this.directory = directory;
    }

    static EntryNameDialog file(String title) {
        return new EntryNameDialog(title, false);
    }

    static EntryNameDialog folder(String title) {
        return new EntryNameDialog(title, true);
    }

    /** What the caller adds to a name that lacks it, such as {@code .js}. */
    EntryNameDialog suffix(String suffix) {
        this.suffix = suffix;
        return this;
    }

    /** A name is a package: dots part it into folders, and none of the parts may be empty. */
    EntryNameDialog dotted() {
        this.dotted = true;
        return this;
    }

    /**
     * Renames what is called {@code name}: the field opens with it, its stem selected, and the name it has is not
     * {@link #taken}.
     */
    EntryNameDialog renaming(String name) {
        this.renamed = name;
        return this;
    }

    /**
     * What the renamed file declares and where it is on this computer, so the card wears its row's icon, such as a
     * class and its run mark or a picture itself, for as long as the extension stays.
     */
    EntryNameDialog holding(@Nullable SymbolInfo declared, @Nullable Path disk) {
        this.declared = declared;
        this.disk = disk;
        return this;
    }

    /** A class on the icon, as a folder's row has for its role. */
    EntryNameDialog wearing(String iconClass) {
        icon.addClass(iconClass);
        return this;
    }

    /** The folder it lands in, shown under the title. */
    EntryNameDialog in(CgPath parent) {
        this.parent = parent;
        return this;
    }

    /** Whether the folder already holds something of that name. */
    EntryNameDialog taken(Predicate<String> taken) {
        this.taken = taken;
        return this;
    }

    void open(@Nullable UIElement from, Consumer<String> onName) {
        field.setPlaceholder("Name");
        if (renamed != null) field.setText(renamed);
        problem.addClass(PROBLEM_CLASS);
        Confirmation card = new Confirmation(title)
                .styled(CARD_CLASS)
                .icon(icon)
                .field(field)
                .under(problem)
                .accepting(typed -> problemWith(typed.trim()) == null)
                .primary(renamed == null ? "Create" : "Rename", () -> onName.accept(field.getText().trim()));
        List<String> where = parent == null ? List.of() : foldersDownTo(parent);
        if (!where.isEmpty()) {
            card.location(ExplorerEditModel.middleElided(where), String.join("/", where));
        }
        field.onTextChanged.connect(typed -> show(typed.trim()));
        show(field.getText().trim());
        card.open(from);
        // After opening, which selects all of it
        int dot = renamed == null || directory ? -1 : renamed.lastIndexOf('.');
        if (dot > 0) field.setSelection(0, dot);
    }

    private void show(String typed) {
        String name = named(typed.isEmpty() ? UNNAMED : typed);
        if (directory) {
            CgUiImage folder = FileIconTheme.getDefault().imageFor(name, true, false);
            CgUiImage painted = folder == null ? CgUiImage.NONE : folder;
            icon.showNothing();
            StyleGroup.defaultPipeline(icon.getStyle().getGeneralGroup(), g -> g.overlay(painted));
            icon.swapPrefixedClass(ProjectFileTree.FILETYPE_PREFIX, FileIconTheme.getDefault().classFor(name, true));
        } else {
            boolean same = renamed != null && extensionOf(name).equalsIgnoreCase(extensionOf(renamed));
            showFile(icon, name, same ? declared : null, same ? disk : null);
        }
        String wrong = typed.isEmpty() ? null : problemWith(typed);
        problem.setText(wrong == null ? "" : wrong);
        problem.setDisplayed(wrong != null);
    }

    /** A file's icon as the tree draws it. */
    static void showFile(SymbolIcon icon, String name, @Nullable SymbolInfo declared, @Nullable Path disk) {
        icon.showFile(name, declared, disk);
        // The system's icons carry their own margin, so the sheet draws them larger
        boolean system = declared == null && SystemIcons.is(FileIconTheme.getDefault().iconFor(name, () -> disk));
        if (system) icon.addClass("system-icon");
        else icon.removeClass("system-icon");
    }

    private static String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot);
    }

    private String named(String typed) {
        return typed.endsWith(suffix) ? typed : typed + suffix;
    }

    @Nullable
    private String problemWith(String typed) {
        for (String part : dotted ? typed.split("[.]", -1) : new String[]{typed}) {
            if (!ProjectFileTree.isWellFormedName(part)) {
                return dotted ? "Each part of a package needs a name, without / or \\."
                        : "A name can't be . or .., or have / or \\ in it.";
            }
        }
        // Its own name, in any case, is no clash
        return !dotted && !named(typed).equalsIgnoreCase(renamed) && taken.test(named(typed)) ? "\"" + named(typed) + "\" already exists here." : null;
    }

    // Each folder from the project's top down to {@code folder}; none for the top itself
    private static List<String> foldersDownTo(CgPath folder) {
        List<String> folders = new ArrayList<>();
        for (CgPath at = folder; !at.isProjectRoot(); at = at.parent()) folders.add(0, at.name());
        return folders;
    }
}
