package com.crystalgui.widget.display;

import com.crystalgraphics.media.image.codec.CgImageTypes;
import com.crystalgui.fs.project.SourceRoots;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.texture.asset.FileIconTheme;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.text.lang.SymbolInfo;
import com.crystalgui.text.lang.SymbolKind;
import com.crystalgui.text.lang.SymbolModifier;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Collections;
import java.util.Locale;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Set;

/**
 * What a declaration IS, drawn — a class glyph, an interface glyph, with {@code static} and
 * {@code final} marks over it.
 *
 * <h3>One widget, because there were two of everything</h3>
 *
 * <p>The completion popup grew this first: a box whose picture comes from a state naming its
 * kind, with two full-size mark layers parented to it. Then a library viewer's tab needed the same
 * answer and got a second implementation — a Java table of icon NAMES, resolved to a drawable and set as
 * an overlay, with no marks at all because those are elements rather than a name.</p>
 *
 * <p>Two tables saying one thing is the ordinary failure, and it is invisible here: a class glyph on an
 * interface looks like a tab with an icon rather than a tab with the wrong icon. This is the union —
 * the completion row and the tab now build the same element and the vocabulary exists once, in the
 * stylesheet, where a theme can reach it.</p>
 *
 * <h3>Styling one</h3>
 *
 * <pre>{@code
 * symbolicon:state(method) { background: icon("mymod:method"); }
 * symbolicon:state(class):state(abstract) { background: icon("mymod:abstract-class"); }
 *
 * // inside a tab or a button, whose icon is its part pre-icon:
 * ::part(pre-icon):state(symbol):state(method) { background: icon("mymod:method"); }
 * }</pre>
 *
 * <p>The state is the {@link SymbolKind}'s name in lower case with hyphens, such as {@code enum-member}.</p>
 *
 * <h3>Kind and modifier are two axes</h3>
 *
 * <p>An abstract class is not a kind, it is a class that draws differently, so {@code abstract} refines
 * the kind through a compound selector. {@code static} and {@code final} are neither: they are
 * <b>full-size layers stacked over the glyph</b>, because JetBrains draws each mark on its own 16×16
 * canvas with the glyph already placed — static bottom-left, final top-left. That is what lets both show
 * at once, and scaling one into a small corner box re-does, badly, the positioning the artwork already
 * did.</p>
 */
public class SymbolIcon extends UIElement {

    public static final Name NAME = Name.of("symbolicon");

    /** On every symbol icon: inside another widget's shadow tree a sheet can't name its type. */
    public static final String SYMBOL_STATE = "symbol";
    /** On one drawing an abstract type or method. */
    public static final String ABSTRACT_STATE = "abstract";

    /**
     * The same answer in words — "Final class", "Interface", "Abstract class".
     *
     * <p>Beside the glyph on purpose. A tooltip over an icon says what the icon means, so the picture and
     * the wording are one answer given twice, and the ordinary failure is that they drift: the glyph
     * gains a kind the sentence has never heard of and reads as "Unknown" over a perfectly good picture.
     * Both are switched off {@link SymbolKind} here, in one file.</p>
     *
     * <p><b>{@code abstract} and {@code final} lead; {@code static} does not.</b> The first two qualify
     * the noun — an abstract class is a kind of class — while a static <em>type</em> is a nested type,
     * which is a statement about where it is declared rather than what it is, and IntelliJ does not say
     * it either. The mark is still drawn; it is just not read out.</p>
     *
     * <p>Null for a kind with nothing worth saying, so a caller can leave the tooltip off entirely rather
     * than showing the word "Unknown" — which is worse than silence, because it looks like an answer.</p>
     */
    @Nullable
    public static String describe(@Nullable SymbolKind kind, @Nullable Set<SymbolModifier> modifiers) {
        String noun = nounFor(kind);
        if (noun == null) return null;
        Set<SymbolModifier> marks = modifiers == null ? Collections.emptySet() : modifiers;
        // ABSTRACT before FINAL, and never both: the two are mutually exclusive on a type in every
        // language this draws, so the order only decides which wins if a broken engine reports both.
        if (marks.contains(SymbolModifier.ABSTRACT)) return "Abstract " + noun.toLowerCase(Locale.ROOT);
        if (marks.contains(SymbolModifier.FINAL)) return "Final " + noun.toLowerCase(Locale.ROOT);
        return noun;
    }

    /** The bare noun for a kind, capitalised, or null where there is nothing useful to say. */
    @Nullable
    private static String nounFor(@Nullable SymbolKind kind) {
        if (kind == null) return null;
        switch (kind) {
            case CLASS:          return "Class";
            case INTERFACE:      return "Interface";
            case ENUM:           return "Enum";
            case RECORD:         return "Record";
            case EXCEPTION:      return "Exception";
            case ANNOTATION:     return "Annotation";
            case TYPE_PARAMETER: return "Type parameter";
            case METHOD:         return "Method";
            case CONSTRUCTOR:    return "Constructor";
            case FUNCTION:       return "Function";
            case FIELD:          return "Field";
            case ENUM_MEMBER:    return "Enum constant";
            case CONSTANT:       return "Constant";
            case PARAMETER:      return "Parameter";
            case LOCAL_VARIABLE: return "Local variable";
            case PROPERTY:       return "Property";
            case PACKAGE:        return "Package";
            case MODULE:         return "Module";
            // KEYWORD, LABEL and UNKNOWN deliberately fall through. A keyword has no declaration to
            // describe, and "Unknown" is a worse answer than none -- it reads as a fact rather than as
            // the absence of one.
            default:             return null;
        }
    }

    /**
     * The same answer for a directory's ROLE — "Module", "Sources root".
     *
     * <h3>Here, beside the symbol version, because it is the same question</h3>
     *
     * <p>A tree row's icon says what the node IS, and a tooltip over an icon says what the icon means.
     * That is one answer given twice whichever kind of node it is, and this class exists because there
     * were two of everything: the ordinary failure is that the glyph gains a case the sentence has never
     * heard of and reads as nothing over a perfectly good picture.</p>
     *
     * <p><b>Null for a package and a plain folder, deliberately.</b> "Module" and "Sources root" are
     * structural facts the row shows nowhere else — a directory called {@code main} does not look like a
     * module and {@code java} does not look like where packages start counting from. A package's name IS
     * its information, so a tooltip reading "Package" over {@code com} restates the row and costs a
     * hover, which is the same reason {@link #describe(SymbolKind, Set)} answers null rather than
     * "Unknown".</p>
     */
    @Nullable
    public static String describe(@Nullable SourceRoots.Role role) {
        if (role == null) return null;
        switch (role) {
            case MODULE:      return "Module";
            // IntelliJ's own wording, plural: a source root is one of possibly several roots OF sources,
            // not the root of one source.
            case SOURCE_ROOT: return "Sources root";
            case RESOURCES_ROOT: return "Resources root";
            default:          return null;
        }
    }

    /**
     * The {@code static} mark. {@code symbolicon::part(static-mark)} in a sheet.
     *
     * <p>A FULL-SIZE layer, not a badge in a corner box: JetBrains draws each mark on its own 16x16
     * canvas with the glyph already placed -- static bottom-left, final top-left -- which is what lets
     * both show at once. Scaled into a small corner instead, a mark silently draws a third too large
     * and in the wrong corner, and reads as bad artwork.</p>
     */
    public static final String STATIC_MARK_PART = "static-mark";
    /** The {@code final} mark. See {@link #STATIC_MARK_PART}. */
    public static final String FINAL_MARK_PART = "final-mark";
    /** The run arrow of a type a program can start from, in the top right. See {@link #STATIC_MARK_PART}. */
    public static final String RUNNABLE_MARK_PART = "runnable-mark";

    /** The dot of a program that is running, where its run arrow was. See {@link #setRunning}. */
    public static final String RUNNING_MARK_PART = "running-mark";
    /** Set while it shows a picture that is no kind's, such as a file type's. */
    public static final String PICTURE_STATE = "picture";

    /** A picture file showing itself. */
    public static final String THUMBNAIL_STATE = "thumbnail";
    /** Set while it shows that dot. */
    public static final String RUNNING_STATE = "running";

    /**
     * What a DIRECTORY is, as a class: {@code noderole-source-root}.
     *
     * <p>Here because this is already where "what is this node"
     * is answered -- {@link #describe(SourceRoots.Role)} is a few lines up. Two readers want it, the
     * project tree and the status trail, and a package drawn one way in a tree and another in a
     * breadcrumb is exactly what one rule in one place prevents.</p>
     */
    public static final String NODEROLE_CLASS_PREFIX = "noderole-";

    /** @see #NODEROLE_CLASS_PREFIX */
    @Nullable
    public static String classFor(@Nullable SourceRoots.Role role) {
        return role == null ? null
                : NODEROLE_CLASS_PREFIX + role.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /** The state that draws {@code kind}'s glyph, such as {@code enum-member}. Null is {@code unknown}. */
    public static String stateFor(@Nullable SymbolKind kind) {
        return kind == null ? "unknown" : kind.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private final ShadowRoot shadow;
    private final UIElement staticMark = new UIElement();
    private final UIElement finalMark = new UIElement();
    private final UIElement runnableMark = new UIElement();
    private final UIElement runningMark = new UIElement();
    private boolean runnable, running;
    @Nullable
    private String kindState;

    public SymbolIcon() {
        super(NAME);
        setState(SYMBOL_STATE, true);
        // NOT HITTABLE BY DEFAULT, which is what every current consumer wants: a completion row is
        // clicked as a whole, and a tab's icon must not swallow the press that selects the tab.
        // A caller that needs the icon itself to be hoverable turns it back on -- see setHitTest.
        setHitTest(false);

        // A SHADOW TREE, which is what replaced markAsInternal/addInternalChild and the
        // class together: an outer rule cannot reach a mark at all except
        // through the part name this class chose to expose.
        this.shadow = attachShadow();

        staticMark.set(Attribute.PART, STATIC_MARK_PART);
        staticMark.setHitTest(false);
        shadow.append(staticMark);

        finalMark.set(Attribute.PART, FINAL_MARK_PART);
        finalMark.setHitTest(false);
        shadow.append(finalMark);

        runnableMark.set(Attribute.PART, RUNNABLE_MARK_PART);
        runnableMark.setHitTest(false);
        shadow.append(runnableMark);

        runningMark.set(Attribute.PART, RUNNING_MARK_PART);
        runningMark.setHitTest(false);
        runningMark.setDisplayed(false);
        shadow.append(runningMark);

        show(null, Collections.emptySet());
    }

    /** Draws {@code kind}, refined by {@code modifiers}, in place of what it drew. Null kind draws the unknown glyph. */
    public SymbolIcon show(@Nullable SymbolKind kind, @Nullable Set<SymbolModifier> modifiers) {
        picture(CgUiImage.NONE);
        Set<SymbolModifier> marks = modifiers == null ? Collections.emptySet() : modifiers;
        showKind(stateFor(kind));
        setState(ABSTRACT_STATE, marks.contains(SymbolModifier.ABSTRACT));
        staticMark.setDisplayed(marks.contains(SymbolModifier.STATIC));
        finalMark.setDisplayed(marks.contains(SymbolModifier.FINAL));
        runnable = marks.contains(SymbolModifier.RUNNABLE);
        runnableMark.setDisplayed(runnable && !running);
        return this;
    }

    /**
     * Whether what it stands for is running now, such as a script with its window open: a dot in the top right, in
     * place of the run arrow.
     *
     * <pre>{@code
     * button.setPreIcon(new SymbolIcon().showFile(script.name(), symbol).setRunning(sessions.isActive(script)));
     * }</pre>
     */
    public SymbolIcon setRunning(boolean running) {
        this.running = running;
        setState(RUNNING_STATE, running);
        runningMark.setDisplayed(running);
        runnableMark.setDisplayed(runnable && !running);
        return this;
    }

    /**
     * Draws NOTHING of its own — for a consumer whose rows are not all declarations.
     *
     * <p>Distinct from {@code show(null, …)}, which draws the <b>unknown</b> glyph: that is the right
     * answer for a completion row, where every row IS a declaration and one whose kind could not be
     * worked out still needs a picture. A file tree is not like that. Most of its rows are folders and
     * plain files, and they carry their own icon already — so the kind has to come off entirely,
     * or the unknown glyph paints as a BACKGROUND under the file-type icon\'s overlay and every ordinary
     * row grows a second picture behind the first.</p>
     */
    public SymbolIcon showNothing() {
        return showPicture(null);
    }

    /**
     * Draws {@code picture} in place of a kind, such as a file type's icon, with the marks over it. Null draws nothing.
     * As a background, where a sheet's {@code overlay} would cover the marks.
     */
    public SymbolIcon showPicture(@Nullable CgUiImage picture) {
        picture(picture == null ? CgUiImage.NONE : picture);
        showKind(null);
        setState(ABSTRACT_STATE, false);
        staticMark.setDisplayed(false);
        finalMark.setDisplayed(false);
        runnable = false;
        runnableMark.setDisplayed(false);
        return this;
    }

    /**
     * Draws a file as the file tree, the tabs and the breadcrumbs do: what it declares, such as a class with its run
     * mark, or its type's icon while nobody knows.
     *
     * <pre>{@code
     * menu.addItem(file.name()).setPreIcon(new SymbolIcon().showFile(file.name(), workspace.symbolOf(file)));
     * }</pre>
     */
    public SymbolIcon showFile(String fileName, @Nullable SymbolInfo declared) {
        return showFile(fileName, declared, null);
    }

    /**
     * {@link #showFile} for a file on this computer at {@code here}, so a program shows its own icon and a picture
     * shows itself, {@code :state(thumbnail)}.
     */
    public SymbolIcon showFile(String fileName, @Nullable SymbolInfo declared, @Nullable Path here) {
        FileIconTheme theme = FileIconTheme.getDefault();
        String type = null;
        if (declared != null && declared.kind() != null) {
            show(declared.kind(), declared.modifiers());
        } else {
            showPicture(thumbnailOr(CgUiImage.findIcon(theme.iconFor(fileName, () -> here)), fileName, here));
            type = theme.classFor(fileName, false);
        }
        if (fileType != null) removeClass(fileType);
        fileType = type;
        if (type != null) addClass(type);
        return this;
    }

    // A picture on this computer is its own icon
    @Nullable
    private static CgUiImage thumbnailOr(@Nullable CgUiImage icon, String fileName, @Nullable Path here) {
        if (here == null || !CgImageTypes.isPicture(fileName)) return icon;
        try {
            return CgUiImage.thumbnail(here.toString().replace('\\', '/'), Files.getLastModifiedTime(here).toMillis(),
                    icon == null ? CgUiImage.NONE : icon);
        } catch (IOException gone) {
            return icon;
        }
    }

    private void picture(CgUiImage now) {
        if (now.equals(picture)) return;
        picture = now;
        setState(PICTURE_STATE, now != CgUiImage.NONE);
        setState(THUMBNAIL_STATE, now instanceof CgUiImage.Thumbnail);
        // DEFAULT, so a theme's rule for the type's class wins
        StyleGroup.defaultPipeline(getStyle().getGeneralGroup(), g -> g.background(now));
    }

    private CgUiImage picture = CgUiImage.NONE;

    /** The class {@link #showFile} gave it. */
    @Nullable
    private String fileType;

    private void showKind(@Nullable String state) {
        if (Objects.equals(state, kindState)) return;
        if (kindState != null) setState(kindState, false);
        if (state != null) setState(state, true);
        kindState = state;
    }
}
