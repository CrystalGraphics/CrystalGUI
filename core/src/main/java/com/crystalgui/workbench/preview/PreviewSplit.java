package com.crystalgui.workbench.preview;

import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.document.DocumentEditor;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.layout.SplitView;
import com.crystalgui.workbench.dock.EditorActionsContributor;
import com.crystalgui.workbench.editor.TextEditorView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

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
    private static final String LAYOUT = "preview.layout", SHARE = "preview.share";

    private final TextEditorView text;
    private final DocumentEditor preview;
    private final Consumer<PreviewLayout> chosen;
    private final Root root = new Root();
    private final List<ActionButton> buttons = new ArrayList<>();
    private PreviewLayout layout;

    /** @param chosen told of each layout the user picks, to open the next file so */
    public PreviewSplit(TextEditorView text, DocumentEditor preview, PreviewLayout layout, Consumer<PreviewLayout> chosen) {
        this.text = text;
        this.preview = preview;
        this.chosen = chosen;
        text.view().addClass("file-preview-text");
        root.first(text.view()).second(preview.view());
        root.addClass(CLASS);
        // Over 1 each: a lone pane that grows by less than 1 leaves the rest of the tab empty
        root.setWeights(50f, 50f);
        for (PreviewLayout each : PreviewLayout.values()) {
            buttons.add(ActionButton.command(commandOf(each)).icon(each.icon()).context(root));
        }
        apply(layout);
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

    /** What a button does: this tab changes, and files opened after it start the same. */
    public void choose(PreviewLayout next) {
        apply(next);
        chosen.accept(next);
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
        out.putFloat(SHARE, root.getPercentage());
    }

    @Override
    public <T> void readViewState(CgStateMap<T> in) {
        text.readViewState(in);
        preview.readViewState(in);
        String kept = in.getString(LAYOUT, "");
        for (PreviewLayout each : PreviewLayout.values()) if (each.name().equals(kept)) apply(each);
        float share = in.getFloat(SHARE, 0f);
        if (share > 0f) root.setPercentage(share);
    }

    @Override
    public void disposeView() {
        text.disposeView();
        preview.disposeView();
    }

    static String commandOf(PreviewLayout layout) {
        return "editor.preview." + layout.name().toLowerCase(Locale.ROOT);
    }

    private static PreviewSplit of(CommandContext context) {
        return context.data().get(SPLIT);
    }

    private final class Root extends SplitView implements DataProvider, EditorActionsContributor {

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
