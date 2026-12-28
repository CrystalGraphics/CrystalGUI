package com.crystalgui.workbench.preview;

import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.workbench.dock.panel.ContributedContent;
import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.document.DocumentEditor;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.layout.SplitView;
import com.crystalgui.workbench.dock.EditorActionsContributor;
import com.crystalgui.workbench.editor.TextEditorView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import javax.annotation.Nullable;

/**
 * A text file and its preview in one tab, either or both on screen: IntelliJ's {@code TextEditorWithPreview}.
 *
 * <p>Both are kept while hidden, so neither the caret nor the view of the picture is lost by looking at the other.</p>
 */
public final class PreviewSplit implements DocumentEditor {

    public static final String CLASS = "file-preview-split";
    public static final DataKey<PreviewSplit> SPLIT = DataKey.create("workbench.previewSplit", PreviewSplit.class);

    /** On a button whose choice is the one in use. */
    static final String SELECTED_STATE = "selected";
    /** Which way the two are put: what the toolbar's button drops down, and a submenu of the picture's menu. */
    static final MenuId SPLIT_MENU = MenuId.of("workbench/preview/split");
    private static final String LAYOUT = "preview.layout", STACKED = "preview.stacked", SHARE = "preview.share";

    private final TextEditorView text;
    private final DocumentEditor preview;
    private final Consumer<PreviewLayout> chosen;
    private final Consumer<Boolean> turned;
    private final Root root = new Root();
    private final List<ActionButton> buttons = new ArrayList<>();
    private PreviewLayout layout;

    /**
     * @param stacked the preview under the text, not beside it
     * @param chosen  told of each layout the user picks, to open the next file so
     * @param turned  the same for {@code stacked}
     */
    public PreviewSplit(TextEditorView text, DocumentEditor preview, PreviewLayout layout, Consumer<PreviewLayout> chosen,
                        boolean stacked, Consumer<Boolean> turned) {
        this.text = text;
        this.preview = preview;
        this.chosen = chosen;
        this.turned = turned;
        text.view().addClass("file-preview-text");
        root.first(text.view()).second(ContributedContent.hosted(preview.view()));
        root.addClass(CLASS);
        root.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        // Over 1 each: a lone pane that grows by less than 1 leaves the rest of the tab empty
        root.setWeights(50f, 50f);
        for (PreviewLayout each : PreviewLayout.values()) {
            buttons.add(ActionButton.command(commandOf(each)).icon(each.icon()).context(root));
        }
        apply(layout);
        stack(stacked);
    }

    public TextEditorView text() {
        return text;
    }

    public DocumentEditor preview() {
        return preview;
    }

    public PreviewLayout layout() {
        return layout;
    }

    /** What a button does: this tab changes, and files opened after it start the same. Both, chosen again, turns them. */
    public void choose(PreviewLayout next) {
        if (next == PreviewLayout.BOTH && layout == next) {
            setStacked(!isStacked());
            return;
        }
        apply(next);
        chosen.accept(next);
    }

    /** Whether the preview is under the text. */
    public boolean isStacked() {
        return root.getOrientation() == SplitView.Orientation.VERTICAL;
    }

    /** Puts the preview under the text or beside it, here and in files opened after. */
    public void setStacked(boolean stacked) {
        stack(stacked);
        turned.accept(stacked);
    }

    private void stack(boolean stacked) {
        root.setOrientation(stacked ? SplitView.Orientation.VERTICAL : SplitView.Orientation.HORIZONTAL);
        buttons.get(PreviewLayout.BOTH.ordinal()).icon(stacked ? ActionIcons.PREVIEW_BELOW : PreviewLayout.BOTH.icon());
    }

    /** Brings the text back beside a preview shown alone, for something that is about to show a place in it. */
    public void showText() {
        if (layout == PreviewLayout.PREVIEW) apply(PreviewLayout.BOTH);
    }

    private void apply(PreviewLayout next) {
        layout = next;
        boolean both = next == PreviewLayout.BOTH;
        root.pane(0).setDisplayed(next != PreviewLayout.PREVIEW);
        root.divider().setDisplayed(both);
        root.pane(1).setDisplayed(next != PreviewLayout.TEXT);
        for (PreviewLayout each : PreviewLayout.values()) buttons.get(each.ordinal()).setState(SELECTED_STATE, each == next);
    }

    @Override
    public UIElement view() {
        return root;
    }

    @Override
    public void activated(boolean active) {
        text.activated(active);
        preview.activated(active);
    }

    @Override
    public void setReadOnly(boolean readOnly) {
        text.setReadOnly(readOnly);
    }

    @Override
    public <T> void writeViewState(CgStateMap<T> out) {
        text.writeViewState(out);
        preview.writeViewState(out);
        out.putString(LAYOUT, layout.name());
        out.putBool(STACKED, isStacked());
        out.putFloat(SHARE, root.getPercentage());
    }

    @Override
    public <T> void readViewState(CgStateMap<T> in) {
        text.readViewState(in);
        preview.readViewState(in);
        String kept = in.getString(LAYOUT, "");
        for (PreviewLayout each : PreviewLayout.values()) if (each.name().equals(kept)) apply(each);
        stack(in.getBool(STACKED, isStacked()));
        float share = in.getFloat(SHARE, 0f);
        if (share > 0f) root.setPercentage(share);
    }

    @Override
    public void disposeView() {
        text.disposeView();
        preview.disposeView();
    }

    /** The split {@code half} is in, its text or its preview, or null. */
    @Nullable
    public static PreviewSplit around(UIElement half) {
        for (UIElement at = half.parentElement(); at != null; at = at.parentElement()) {
            if (at instanceof Root found) return found.split();
        }
        return null;
    }

    static String commandOf(PreviewLayout layout) {
        return "editor.preview." + layout.name().toLowerCase(Locale.ROOT);
    }

    static final String BESIDE_COMMAND = "editor.preview.beside", BELOW_COMMAND = "editor.preview.below";

    private static Command turn(String id, String label, boolean stacked) {
        return Command.of(id, label)
                .enabledWhen(context -> of(context) != null && of(context).layout == PreviewLayout.BOTH)
                .toggledWhen(context -> of(context) != null && of(context).isStacked() == stacked)
                .run(context -> {
                    PreviewSplit split = of(context);
                    if (split != null) split.setStacked(stacked);
                });
    }

    private static PreviewSplit of(CommandContext context) {
        return context.data().get(SPLIT);
    }

    private final class Root extends SplitView implements DataProvider, EditorActionsContributor {

        PreviewSplit split() {
            return PreviewSplit.this;
        }

        @Override
        public Object getData(DataKey<?> key) {
            return key == SPLIT ? PreviewSplit.this : null;
        }

        @Override
        public List<ActionButton> editorActions() {
            return buttons;
        }

        @Override
        protected void registerCommands(Commands registry) {
            super.registerCommands(registry);
            registry.register(turn(BESIDE_COMMAND, "Vertical Layout", false).menu(SPLIT_MENU, "1_split", 0));
            registry.register(turn(BELOW_COMMAND, "Horizontal Layout", true).menu(SPLIT_MENU, "1_split", 10));
            for (PreviewLayout each : PreviewLayout.values()) {
                registry.register(Command.of(commandOf(each), each.label())
                        .icon(each.icon())
                        .enabledWhen(context -> of(context) != null)
                        .toggledWhen(context -> of(context) != null && of(context).layout == each)
                        .run(context -> {
                            PreviewSplit split = of(context);
                            if (split != null) split.choose(each);
                        }));
            }
        }
    }
}
