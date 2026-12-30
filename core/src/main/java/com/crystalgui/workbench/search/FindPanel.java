package com.crystalgui.workbench.search;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgui.core.collection.tree.TreeDataSource;
import com.crystalgui.core.search.SearchQuery;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.text.TextRange;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.collection.tree.TreeRenderer;
import com.crystalgui.core.collection.tree.TreeRow;
import com.crystalgui.widget.collection.tree.TreeView;
import com.crystalgui.widget.composite.SearchField;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.overlay.InputDialog;
import com.crystalgui.widget.text.UIText;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Find in Files tool window: a query with its options, a file mask, and the matches grouped by file. Its replace
 * row, folded away until asked for, replaces the match last chosen or all of them; Delete drops a result from both.
 *
 * <pre>{@code
 * FindPanel panel = new FindPanel();
 * panel.bind(new ContentSearch(source));
 * panel.onMatchChosen.connect(at -> open(at.path(), at.match()));
 * panel.search("TODO");
 * panel.bind(new ContentReplace(target));
 * panel.showReplace(true);
 * }</pre>
 */
public class FindPanel extends UIElement {

    public static final Name NAME = Name.of("find-panel");

    /** A row: a file, or one of its matches. */
    public record Row(ContentSearch.FileMatches file, ContentSearch.Match match) {
        public boolean isFile() {
            return match == null;
        }

        public String path() {
            return file.path();
        }
    }

    public final Signal.Value<Row> onMatchChosen = new Signal.Value<>();

    private final SearchField query = new SearchField();
    private final SearchField mask = new SearchField();
    private final Button matchCase = SearchField.optionToggle("search-option-match-case", "Match Case", "Alt+C");
    private final Button words = SearchField.optionToggle("search-option-words", "Words", "Alt+W");
    private final Button regex = SearchField.optionToggle("search-option-regex", "Regex", "Alt+X");
    private final UIText summary = new UIText("");
    private final Button fold = new Button("");
    private final UIElement replacing = new UIElement();
    private final SearchField replacement = new SearchField();
    private final Button preserveCase = SearchField.optionToggle("search-option-preserve-case", "Preserve Case", "Alt+P");
    private final Button replaceAll = new Button("Replace All");

    private final List<Row> files = new ArrayList<>();
    private final TreeView<Row> tree;

    private ContentSearch search;
    private ContentSearch.Run run;
    private ContentReplace replace;
    private SearchQuery wanted = SearchQuery.EMPTY;
    private Row current;
    private boolean preserving;
    /** What the last replace did, said ahead of the search that follows it. */
    private String replaced = "";
    private SearchQuery.Options options = SearchQuery.Options.DEFAULT;

    public FindPanel() {
        super(NAME);
        query.setPlaceholder("Find in files");
        mask.setPlaceholder("File mask: *.java, !build/*");
        query.field().setPlaceholderShownUnfocused(true);
        mask.field().setPlaceholderShownUnfocused(true);
        for (Button option : new Button[]{matchCase, words, regex}) query.addOption(option);
        matchCase.onPressed.connect(() -> option(matchCase,
                new SearchQuery.Options(!options.matchCase(), options.wholeWords(), options.regex()), !options.matchCase()));
        words.onPressed.connect(() -> option(words,
                new SearchQuery.Options(options.matchCase(), !options.wholeWords(), options.regex()), !options.wholeWords()));
        regex.onPressed.connect(() -> option(regex,
                new SearchQuery.Options(options.matchCase(), options.wholeWords(), !options.regex()), !options.regex()));
        query.field().onTextChanged.connect(text -> retype());
        mask.field().onTextChanged.connect(text -> retype());
        query.field().onSubmit.connect(text -> step(1));

        summary.addClass("find-summary");
        tree = new TreeView<>(source());
        tree.addClass("find-results");
        tree.setItemHeight(28f);
        tree.setRenderer(renderer());
        tree.onRowActivated.connect(this::choose);

        query.addClass("find-query");
        mask.addClass("find-mask");

        fold.addClass("find-fold");
        fold.onPressed.connect(() -> showReplace(!isReplacing()));
        replacement.setPlaceholder("Replace with");
        replacement.field().setPlaceholderShownUnfocused(true);
        replacement.addOption(preserveCase);
        preserveCase.onPressed.connect(() -> {
            preserving = !preserving;
            SearchField.setOptionOn(preserveCase, preserving);
        });
        replacement.field().onSubmit.connect(text -> replaceCurrent());
        replaceAll.addClass("find-replace-all");
        replaceAll.onPressed.connect(this::confirmReplaceAll);
        replacing.addClass("find-replacing");
        replacing.append(replacement);
        replacing.append(replaceAll);
        replacing.setDisplayed(false);

        UIElement head = new UIElement();
        head.addClass("find-head");
        head.append(query);
        head.append(fold);
        onKeyDown.connect(event -> {
            int key = event.getKeyCode();
            if (key == CgKeyCodes.KEY_DELETE && !tree.selectedItems().isEmpty()) {
                dismiss(tree.selectedItems());
                event.stopPropagation();
            }
        });
        append(head);
        append(replacing);
        append(mask);
        append(summary);
        append(tree);
    }

    public void bind(ContentSearch search) {
        this.search = search;
    }

    public void bind(ContentReplace replace) {
        this.replace = replace;
    }

    public void showReplace(boolean shown) {
        replacing.setDisplayed(shown);
        fold.setState("open", shown);
        enable();
    }

    public boolean isReplacing() {
        return replacing.isDisplayed();
    }

    public TextField replaceField() {
        return replacement.field();
    }

    /** Replaces the match last chosen, else the first, and goes on to the next. */
    public void replaceCurrent() {
        if (current == null) step(1);
        if (current == null || !isReplacing()) return;
        replace(Map.of(current.path(), List.of(current.match())));
    }

    /** Searches for {@code text}, as typing it does. */
    public void search(String text) {
        query.setText(text);
        retype();
    }

    /** The keyboard in the query, its text selected. */
    public TextField queryField() {
        return query.field();
    }

    /** Goes to the next or previous match from the one last chosen, wrapping. */
    public void step(int by) {
        List<Row> matches = new ArrayList<>();
        for (Row file : files) {
            for (ContentSearch.Match match : file.file().matches()) matches.add(new Row(file.file(), match));
        }
        if (matches.isEmpty()) return;
        int at = current == null ? -1 : matches.indexOf(current);
        int next = at < 0 ? (by > 0 ? 0 : matches.size() - 1) : Math.floorMod(at + by, matches.size());
        current = matches.get(next);
        List<TreeRow<Row>> shown = tree.visibleRows();
        for (int i = 0; i < shown.size(); i++) {
            if (!current.equals(shown.get(i).item())) continue;
            tree.select(i);
            tree.scrollToIndex(i);
        }
        onMatchChosen.emit(current);
    }

    private void option(Button button, SearchQuery.Options next, boolean on) {
        options = next;
        SearchField.setOptionOn(button, on);
        run();
    }

    private void retype() {
        replaced = "";
        run();
    }

    private void confirmReplaceAll() {
        Map<String, List<ContentSearch.Match>> all = new LinkedHashMap<>();
        int matches = 0;
        for (Row file : files) {
            all.put(file.path(), file.file().matches());
            matches += file.file().matches().size();
        }
        if (matches == 0) return;
        String text = replacement.getText();
        InputDialog.confirm(this, "Replace All", "Replace " + count(matches, "match", "matches") + " in "
                        + count(all.size(), "file", "files") + " with \u201c" + text + "\u201d?",
                "Each file takes one undo.", "Replace", () -> replace(all));
    }

    private void replace(Map<String, List<ContentSearch.Match>> chosen) {
        if (replace == null || wanted.isEmpty()) return;
        replaceAll.setEnabled(false);
        replace.replace(wanted, chosen, replacement.getText(), preserving, done -> {
            replaced = "Replaced " + done.matches() + " in " + count(done.files(), "file", "files");
            if (done.moved() > 0) replaced += ", " + done.moved() + " had moved";
            if (done.failed() > 0) replaced += ", " + count(done.failed(), "file", "files") + " not written";
            run();
        });
    }

    private void dismiss(List<Row> gone) {
        for (Row row : new ArrayList<>(gone)) {
            for (int i = 0; i < files.size(); i++) {
                Row file = files.get(i);
                if (!file.path().equals(row.path())) continue;
                if (row.isFile()) {
                    files.remove(i);
                } else {
                    List<ContentSearch.Match> left = new ArrayList<>(file.file().matches());
                    if (!left.remove(row.match())) break;
                    if (left.isEmpty()) {
                        files.remove(i);
                    } else {
                        Row next = new Row(new ContentSearch.FileMatches(file.path(), left), null);
                        files.set(i, next);
                        tree.setExpanded(next, true);
                    }
                }
                break;
            }
        }
        current = null;
        tree.refresh();
        enable();
    }

    private void enable() {
        replaceAll.setEnabled(!files.isEmpty() && run != null && run.isDone());
    }

    private static String count(int n, String one, String many) {
        return n + " " + (n == 1 ? one : many);
    }

    private void run() {
        if (run != null) run.cancel();
        files.clear();
        current = null;
        tree.refresh();
        query.setNotFound(false);
        if (search == null) return;
        wanted = SearchQuery.of(query.getText(), options);
        enable();
        if (wanted.text().isEmpty()) {
            summary.setText("");
            return;
        }
        if (wanted.isInvalidPattern()) {
            query.setNotFound(true);
            summary.setText("Not a valid regular expression");
            return;
        }
        summary.setText("Searching…");
        run = search.start(wanted, mask.getText(), this::add, done -> {
            query.setNotFound(done.matches() == 0);
            String text = done.matches() == 0 ? "No matches"
                    : done.matches() + (done.matches() == 1 ? " match in " : " matches in ")
                    + done.files() + (done.files() == 1 ? " file" : " files");
            if (done.limited()) text += " (stopped here)";
            if (done.skipped() > 0) text += ", " + done.skipped() + " skipped";
            summary.setText(replaced.isEmpty() ? text : replaced + ". " + text);
            enable();
        });
        enable();
    }

    private void add(ContentSearch.FileMatches found) {
        // Kept in path order, so results do not move about as jobs finish
        int at = 0;
        while (at < files.size() && files.get(at).path().compareTo(found.path()) < 0) at++;
        Row file = new Row(found, null);
        files.add(at, file);
        tree.setExpanded(file, true);
        tree.refresh();
    }

    private void choose(int index) {
        TreeRow<Row> row = index < 0 ? null : tree.rowAt(index);
        if (row == null || row.item().isFile()) return;
        current = row.item();
        onMatchChosen.emit(current);
    }

    private TreeDataSource<Row> source() {
        return new TreeDataSource<Row>() {
            @Override
            public List<Row> roots() {
                return files;
            }

            @Override
            public List<Row> children(Row parent) {
                List<Row> out = new ArrayList<>(parent.file().matches().size());
                for (ContentSearch.Match match : parent.file().matches()) out.add(new Row(parent.file(), match));
                return out;
            }

            @Override
            public boolean hasChildren(Row item) {
                return item.isFile();
            }
        };
    }

    private TreeRenderer<Row> renderer() {
        return new TreeRenderer<Row>() {
            @Override
            public UIElement createTemplate() {
                UIElement row = new UIElement();
                row.addClass("find-row");
                UIElement twisty = new UIElement();
                twisty.addClass(TreeView.TWISTY_CLASS);
                UIText line = new UIText("");
                line.addClass("find-line");
                UIText text = new UIText("");
                text.addClass("find-text");
                UIText detail = new UIText("");
                detail.addClass("find-detail");
                for (UIElement part : new UIElement[]{twisty, line, text, detail}) {
                    part.setHitTest(false);
                    row.append(part);
                }
                return row;
            }

            @Override
            public void bind(Row item, TreeRow<Row> row, int index, UIElement template) {
                List<UIElement> parts = template.children();
                UIText line = (UIText) parts.get(1);
                UIText text = (UIText) parts.get(2);
                UIText detail = (UIText) parts.get(3);
                template.setState("file", item.isFile());
                line.setDisplayed(!item.isFile());
                text.highlights().remove("search-match");
                if (item.isFile()) {
                    int slash = item.path().lastIndexOf('/');
                    text.setText(item.path().substring(slash + 1));
                    detail.setText((slash < 0 ? "" : item.path().substring(0, slash) + "   ")
                            + item.file().matches().size());
                    return;
                }
                ContentSearch.Match match = item.match();
                line.setText(String.valueOf(match.line() + 1));
                text.setText(match.preview());
                detail.setText("");
                int end = Math.min(match.preview().length(), match.at() + match.length());
                if (end > match.at()) text.highlights().set("search-match", List.of(TextRange.of(match.at(), end)));
            }

            @Override
            public String copyTextFor(Row item) {
                return item.isFile() ? item.path() : item.match().preview();
            }
        };
    }
}
