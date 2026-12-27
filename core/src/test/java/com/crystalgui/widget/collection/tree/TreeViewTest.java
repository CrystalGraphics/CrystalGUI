package com.crystalgui.widget.collection.tree;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.core.collection.list.SelectionMode;
import com.crystalgui.core.collection.tree.TreeDataSource;
import com.crystalgui.core.collection.tree.TreeRow;
import com.crystalgui.ui.input.FocusPolicy;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * P6.1.4 — the tree.
 *
 * <h3>A tree is a flattened list</h3>
 * <p>So most of what a tree needs was already true: virtualisation, recycling, selection, focus-by-index
 * and the scroll machinery all come from {@code ListView} and are tested there. What is tested <em>here</em>
 * is the part that is genuinely tree-shaped — flattening against an expansion set, and the ARIA keyboard
 * contract, whose Left/Right asymmetry is the thing implementations get wrong.</p>
 */
public class TreeViewTest extends UiDocumentTestBase {

    /** a → a1 (→ a1a, a1b), a2 · b → b1 · c (leaf) */
    private static final Map<String, List<String>> CHILDREN = Map.of(
            "a", List.of("a1", "a2"),
            "a1", List.of("a1a", "a1b"),
            "b", List.of("b1"));

    private TreeView<String> tree;
    private int childrenCalls;
    /** What the source answers: {@link #CHILDREN}, which a test may edit before a refresh. */
    private final Map<String, List<String>> children = new HashMap<>(CHILDREN);

    private TreeView<String> build() {
        childrenCalls = 0;
        TreeDataSource<String> source = new TreeDataSource<>() {
            @Override
            public List<String> roots() {
                return List.of("a", "b", "c");
            }

            @Override
            public List<String> children(String parent) {
                childrenCalls++;
                return children.getOrDefault(parent, List.of());
            }

            @Override
            public boolean hasChildren(String item) {
                return children.containsKey(item);
            }
        };

        tree = new TreeView<>(source);
        tree.setItemHeight(10f);
        tree.layout(l -> l.width(100).height(100));
        tree.setRenderer(new TreeRenderer<String>() {
            @Override
            public UIElement createTemplate() {
                UIElement row = new UIElement();
                row.setFocusPolicy(FocusPolicy.FOCUSABLE);
                return row;
            }

            @Override
            public void bind(String item, TreeRow<String> row, int index, UIElement template) {
                template.setId(item);
            }
        });

        UIElement root = new UIElement().layout(l -> l.width(100).height(100));
        root.append(tree);
        document.append(root);
        settle();
        return tree;
    }

    private void settle() {
        for (int i = 0; i < 4; i++) frame();
    }

    private List<String> visible() {
        List<String> out = new ArrayList<>();
        for (TreeRow<String> row : tree.visibleRows()) out.add(row.item());
        return out;
    }

    private void key(int keyCode) {
        UIElement focused = document.focus().focused();
        UIElement target = focused != null ? focused : tree;
        document.input().send(target,
                new com.crystalgui.ui.event.KeyboardEvent.Down(target, keyCode, (char) 0, false, 0, 0L));
        settle();
    }

    // ── Flattening ──────────────────────────────────────────────────────────

    @Test
    public void onlyRootsAreVisibleUntilSomethingIsExpanded() {
        build();
        assertEquals(List.of("a", "b", "c"), visible());
    }

    @Test
    public void expandingSplicesChildrenInPlace() {
        build();
        tree.setExpanded("a", true);
        assertEquals(List.of("a", "a1", "a2", "b", "c"), visible());

        tree.setExpanded("a1", true);
        assertEquals("nested expansion nests", List.of("a", "a1", "a1a", "a1b", "a2", "b", "c"), visible());

        tree.setExpanded("a", false);
        assertEquals("collapsing a hides its whole subtree", List.of("a", "b", "c"), visible());
    }

    /**
     * <b>Expansion state survives a collapse.</b>
     *
     * <p>Held against the caller's items rather than the flattened rows, which are rebuilt wholesale — so
     * re-opening a node restores what was open inside it, exactly as every file explorer does.</p>
     */
    @Test
    public void reExpandingRestoresTheInnerState() {
        build();
        tree.setExpanded("a", true);
        tree.setExpanded("a1", true);
        tree.setExpanded("a", false);
        tree.setExpanded("a", true);

        assertEquals(List.of("a", "a1", "a1a", "a1b", "a2", "b", "c"), visible());
    }

    @Test
    public void depthAndParentAreCarriedOnEachRow() {
        build();
        tree.setExpanded("a", true);
        tree.setExpanded("a1", true);
        List<TreeRow<String>> rows = tree.visibleRows();

        assertEquals(0, rows.get(0).depth());   // a
        assertEquals(1, rows.get(1).depth());   // a1
        assertEquals(2, rows.get(2).depth());   // a1a
        assertEquals("a root has no parent", -1, rows.get(0).parentIndex());
        assertEquals("a1a's parent is a1, at index 1", 1, rows.get(2).parentIndex());
    }

    /** A leaf cannot be opened, and asking is not an error — a caller toggling blindly is normal. */
    @Test
    public void aLeafCannotBeExpanded() {
        build();
        tree.setExpanded("c", true);
        assertFalse(tree.isExpanded("c"));
        assertEquals(List.of("a", "b", "c"), visible());
    }

    /**
     * <b>Children are pulled on expand, not up front.</b>
     *
     * <p>The point of a pull-based source: a file explorer must not read ten thousand directories to show
     * three. {@code hasChildren} decides the twisty without reading anything.</p>
     */
    @Test
    public void childrenAreOnlyAskedForWhenExpanded() {
        build();
        assertEquals("nothing expanded, so nothing read", 0, childrenCalls);

        tree.setExpanded("a", true);
        assertTrue("only a was read", childrenCalls >= 1);
        int afterA = childrenCalls;

        tree.setExpanded("b", false);   // already collapsed — a no-op
        assertEquals(afterA, childrenCalls);
    }

    /**
     * <b>Expanding must change what is on screen, not only what is in the model.</b>
     *
     * <p>Reported from the harness as "pressing Right twice takes me to the next folder" — which was the
     * decisive clue. The second press moving at all proved the node HAD expanded and the model HAD
     * re-flattened; what had not happened was any re-binding, because {@code ListView} only realised
     * indices it was not already holding. Every visible row kept its old contents over a new model.</p>
     *
     * <p>Every other test here passed throughout, because they all read {@code visibleRows()} — the
     * model. This one reads the rows.</p>
     */
    @Test
    public void expandingReBindsTheRowsOnScreen() {
        build();
        assertEquals("a", renderedAt(0));
        assertEquals("b", renderedAt(1));

        tree.setExpanded("a", true);
        settle();

        assertEquals("a", renderedAt(0));
        assertEquals("a1 is now on screen where b used to be", "a1", renderedAt(1));
        assertEquals("a2", renderedAt(2));
        assertEquals("b", renderedAt(3));
    }

    /** And collapsing puts them back. */
    @Test
    public void collapsingReBindsTheRowsOnScreen() {
        build();
        tree.setExpanded("a", true);
        settle();
        assertEquals("a1", renderedAt(1));

        tree.setExpanded("a", false);
        settle();

        assertEquals("b", renderedAt(1));
    }

    /** A sheet that sets the rows' display, as the built-in ones do, can't keep a closed branch's rows on screen. */
    @Test
    public void collapsingTakesTheRowsOffTheScreenWhateverTheirDisplay() {
        document.styles().addStylesheet(StyleSheet.parse(".list-row { display: flex; }"));
        build();
        tree.setExpanded("a", true);
        settle();
        UIElement closed = tree.realisedRows().get(4);
        assertNotNull(closed.box());

        tree.collapseAll();
        settle();

        assertEquals(3, tree.realisedRows().size());
        assertNull("the pooled row still has a box", closed.box());
    }

    /** What the renderer last wrote into the realised row at {@code index} — the display, not the model. */
    private String renderedAt(int index) {
        UIElement row = tree.realisedRows().get(index);
        assertNotNull("row " + index + " is not realised", row);
        return row.id();
    }

    // ── The APG keyboard contract ───────────────────────────────────────────

    /** <b>Right on a collapsed node opens it and does NOT move focus.</b> The asymmetry implementations
     * get wrong, and the reason the table in the plan is written out row by row. */
    @Test
    public void rightOnACollapsedNodeOpensItWithoutMovingFocus() {
        build();
        tree.setFocusedIndex(0);
        settle();

        key(CgKeyCodes.KEY_RIGHT);

        assertTrue(tree.isExpanded("a"));
        assertEquals("focus stays on the node that opened", 0, tree.getFocusedIndex());
    }

    @Test
    public void rightOnAnOpenNodeMovesToTheFirstChild() {
        build();
        tree.setExpanded("a", true);
        tree.setFocusedIndex(0);
        settle();

        key(CgKeyCodes.KEY_RIGHT);

        assertEquals("a1 is the row after a", 1, tree.getFocusedIndex());
        assertTrue("and it stays open", tree.isExpanded("a"));
    }

    @Test
    public void rightOnALeafDoesNothing() {
        build();
        tree.setFocusedIndex(2);   // c
        settle();

        key(CgKeyCodes.KEY_RIGHT);

        assertEquals(2, tree.getFocusedIndex());
        assertEquals(List.of("a", "b", "c"), visible());
    }

    @Test
    public void leftOnAnOpenNodeClosesIt() {
        build();
        tree.setExpanded("a", true);
        tree.setFocusedIndex(0);
        settle();

        key(CgKeyCodes.KEY_LEFT);

        assertFalse(tree.isExpanded("a"));
        assertEquals("focus stays on the node that closed", 0, tree.getFocusedIndex());
    }

    @Test
    public void leftOnAChildMovesToItsParent() {
        build();
        tree.setExpanded("a", true);
        tree.setFocusedIndex(1);   // a1
        settle();

        key(CgKeyCodes.KEY_LEFT);

        assertEquals("up to a", 0, tree.getFocusedIndex());
        assertTrue("without closing anything on the way", tree.isExpanded("a"));
    }

    @Test
    public void leftOnAClosedRootDoesNothing() {
        build();
        tree.setFocusedIndex(1);   // b, collapsed, no parent
        settle();

        key(CgKeyCodes.KEY_LEFT);

        assertEquals(1, tree.getFocusedIndex());
    }

    /** Up/Down move through VISIBLE nodes without opening anything — satisfied by the flattening rather
     * than by any tree code, which is the point of building it this way. */
    @Test
    public void upAndDownWalkTheVisibleNodesOnly() {
        build();
        tree.setExpanded("a", true);
        tree.setFocusedIndex(0);
        settle();

        key(CgKeyCodes.KEY_DOWN);
        key(CgKeyCodes.KEY_DOWN);

        assertEquals("a -> a1 -> a2", 2, tree.getFocusedIndex());
        assertEquals("a2", tree.rowAt(2).item());
        assertFalse("and nothing opened on the way", tree.isExpanded("a2"));
    }

    /** The APG's optional asterisk. */
    @Test
    public void asteriskExpandsEverySiblingAtThatLevel() {
        build();
        tree.setFocusedIndex(0);
        settle();

        key(CgKeyCodes.KEY_MULTIPLY);

        assertTrue(tree.isExpanded("a"));
        assertTrue(tree.isExpanded("b"));
        assertFalse("c is a leaf and stays alone", tree.isExpanded("c"));
    }

    /**
     * <b>A twisty listener must ask for its row's index at click time.</b>
     *
     * <p>The element it is attached to represents a different row every time it is recycled, so capturing
     * an index in {@code createTemplate} would open whatever node happened to occupy that slot first.
     * This is the tree-shaped instance of the split {@code ListRenderer} exists to enforce.</p>
     */
    @Test
    public void aRowElementReportsTheIndexItCurrentlyRepresents() {
        build();
        UIElement rowOne = tree.realisedRows().get(1);
        assertEquals(1, tree.indexOfRowElement(rowOne));
        assertEquals("b", tree.rowAt(tree.indexOfRowElement(rowOne)).item());

        tree.setExpanded("a", true);
        settle();

        assertEquals("the same element now represents a1, and says so",
                "a1", tree.rowAt(tree.indexOfRowElement(rowOne)).item());
        assertEquals("and an element that is not a row answers -1", -1, tree.indexOfRowElement(tree));
    }

    // ── What it inherits from ListView ──────────────────────────────────────

    /**
     * <b>Virtualisation is inherited, not re-implemented.</b>
     *
     * <p>Expanding a node with a huge subtree must not realise it. This is the single most valuable
     * property of building the tree on the list, and the only one worth re-asserting here — everything
     * else it inherits is covered by {@code ListViewTest}.</p>
     */
    @Test
    public void expandingAHugeSubtreeDoesNotRealiseIt() {
        TreeDataSource<String> big = new TreeDataSource<>() {
            @Override
            public List<String> roots() {
                return List.of("root");
            }

            @Override
            public List<String> children(String parent) {
                List<String> out = new ArrayList<>(20_000);
                for (int i = 0; i < 20_000; i++) out.add("n" + i);
                return out;
            }

            @Override
            public boolean hasChildren(String item) {
                return "root".equals(item);
            }
        };
        TreeView<String> huge = new TreeView<>(big);
        huge.setItemHeight(10f);
        huge.layout(l -> l.width(100).height(100));
        huge.setRenderer(new TreeRenderer<String>() {
            @Override
            public UIElement createTemplate() {
                return new UIElement();
            }

            @Override
            public void bind(String item, TreeRow<String> row, int index, UIElement template) {
            }
        });
        UIElement root = new UIElement().layout(l -> l.width(100).height(100));
        root.append(huge);
        document.append(root);
        for (int i = 0; i < 4; i++) frame();

        huge.setExpanded("root", true);
        for (int i = 0; i < 4; i++) frame();

        assertEquals("20,001 visible nodes", 20_001, huge.visibleRows().size());
        assertTrue("but only a windowful realised, was " + huge.realisedCount(),
                huge.realisedCount() < 20);
    }

    /** Selection is the list's, over flattened indices — so it works, and collapsing simply removes rows
     * that were selected. Worth pinning because "selection survives a re-flatten" is not obvious. */
    @Test
    public void collapsingDropsSelectionsThatNoLongerExist() {
        build();
        tree.setSelectionMode(SelectionMode.MULTIPLE);
        tree.setExpanded("a", true);
        tree.select(1);          // a1
        tree.toggle(2);          // a2
        assertEquals(java.util.Set.of(1, 2), tree.getSelectedIndices());

        tree.setExpanded("a", false);
        settle();

        assertEquals("the tree is three rows now, so nothing past index 2 can be selected",
                3, tree.visibleRows().size());
        for (int index : tree.getSelectedIndices()) {
            assertTrue("stale index " + index, index < 3);
        }
    }

    /**
     * <b>Expanding a node ABOVE the selection must not select a second row.</b>
     *
     * <p>{@code refresh} remembers the selected <em>items</em> and restores them after the re-flatten,
     * which is right — indices do not survive one. What was missing is the clear in between: {@code
     * ListView}'s clamp only discards indices that are now <em>out of range</em>, and an index that is
     * still in range survives pointing at a different row. Restoring on top of that leaves both.</p>
     *
     * <p>Collapsing hid it, because the list shrinks and the stale index usually falls off the end.
     * Expanding is where it bites: everything below moves down, every old index stays valid, and each
     * re-flatten leaves one more row selected. It surfaced as the file tree gaining a selected row on every
     * flip of the search mode — nothing was additive, the selection simply grew by one each time.</p>
     */
    @Test
    public void expandingAboveTheSelectionDoesNotSelectASecondRow() {
        build();
        tree.setSelectionMode(SelectionMode.MULTIPLE);
        settle();

        // a, b, c — with c selected.
        tree.select(2);
        settle();
        assertEquals(java.util.Set.of(2), tree.getSelectedIndices());

        // a, a1, a2, b, c — c has moved to 4, and index 2 is now a2.
        tree.setExpanded("a", true);
        settle();

        assertEquals("expanding above the selection left the old index selected too",
                1, tree.getSelectedIndices().size());
        assertEquals("and the row that stayed selected is not the one that was",
                "c", tree.rowAt(tree.getSelectedIndices().iterator().next()).item());
    }

    // ── Activation folds ────────────────────────────────────────────────────

    /**
     * <b>A double-click on a branch folds it, and the tree owns that.</b>
     *
     * <p>Five consumers wrote this for themselves and no two spelled it the same way — two of them from
     * inside the press, which re-flattens under the element being dispatched through. The Hierarchy panel
     * connected the signal to a fold and nothing ever raised it, which is what made a tree behave like a
     * picture of one.</p>
     */
    @Test
    public void aDoubleClickOnABranchFoldsIt() {
        build();
        tree.setExpanded("a", true);
        settle();
        assertEquals(List.of("a", "a1", "a2", "b", "c"), visible());

        doubleClickRow(0);
        assertEquals("the branch never folded", List.of("a", "b", "c"), visible());

        doubleClickRow(0);
        assertEquals("and it does not open again", List.of("a", "a1", "a2", "b", "c"), visible());
    }

    /**
     * <b>A third click does not open it again.</b>
     *
     * <p>{@code ButtonState} counts a click run without bound, so a triple-click is detail 3 — and the
     * obvious {@code detail >= 2} activates on every press from the second onwards. Folding is a toggle,
     * so that is a branch that shuts on the second click and reopens on the third.</p>
     */
    @Test
    public void athirdClickDoesNotUnfoldIt() {
        build();
        tree.setExpanded("a", true);
        settle();

        UIElement row = tree.realisedRows().get(0);
        press(row, 1);
        press(row, 2);
        press(row, 3);
        settle();

        assertEquals("the third click of the run folded it back open", List.of("a", "b", "c"), visible());

        press(row, 4);
        settle();
        assertEquals("nor does a fourth", List.of("a", "b", "c"), visible());
    }

    /** Enter is the keyboard half of the same gesture, and always was. */
    @Test
    public void enterOnABranchFoldsItToo() {
        build();
        tree.setExpanded("a", true);
        settle();

        tree.setFocusedIndex(0);
        settle();
        key(CgKeyCodes.KEY_RETURN);

        assertEquals(List.of("a", "b", "c"), visible());
    }

    /**
     * <b>A leaf's activation is the consumer's.</b>
     *
     * <p>A file tree opens a file from it; swallowing it here would make every such tree inert to the
     * mouse.</p>
     */
    @Test
    public void activatingALeafIsLeftAlone() {
        build();
        List<Integer> activated = new ArrayList<>();
        tree.onRowActivated.connect(activated::add);

        doubleClickRow(2); // "c" — a leaf
        assertEquals("the leaf's activation never reached its consumer", List.of(2), activated);
        assertEquals("and nothing folded", List.of("a", "b", "c"), visible());
    }

    /** Off, for a tree where activating a branch means something else. */
    @Test
    public void aTreeMayDeclineToFoldOnActivation() {
        build();
        tree.setFoldsOnActivate(false);
        tree.setExpanded("a", true);
        settle();

        doubleClickRow(0);
        assertEquals(List.of("a", "a1", "a2", "b", "c"), visible());
    }

    /** Two presses on the realised row, the second carrying the detail that makes it a double-click. */
    private void doubleClickRow(int index) {
        UIElement row = tree.realisedRows().get(index);
        assertNotNull("row " + index + " is not realised", row);
        press(row, 1);
        press(row, 2);
        settle();
    }

    private void press(UIElement row, int detail) {
        document.input().send(row, new com.crystalgui.ui.event.MouseEvent.Down(
                row, new com.crystalgui.core.data.ReadOnlyVec2f(new org.joml.Vector2f()), 0, detail));
    }

    /**
     * <b>A refresh does not announce a selection the person did not make.</b>
     *
     * <p>Putting a selection back across a rebuild means taking it apart — clear whatever the clamp
     * left, then restore the remembered items one at a time. Announced as they happened, those were
     * several events saying things that were never true, and a listener writing the selection somewhere
     * else wrote each of them: the row highlighted in the tree and the thing beside it named different
     * items, and neither was what had been clicked.</p>
     *
     * @see com.crystalgui.widget.collection.list.ListView#withoutAnnouncing
     */
    @Test
    public void refreshingDoesNotAnnounceASelectionNobodyChose() {
        build();
        tree.setExpanded("a", true);
        settle();
        tree.select(indexOf("a1"));
        settle();

        List<Set<Integer>> announced = new ArrayList<>();
        tree.onSelectionChanged.connect(announced::add);

        tree.refresh();
        settle();

        assertTrue("a refresh that changed nothing announced " + announced, announced.isEmpty());
        assertEquals("and the selection itself survived",
                Set.of(indexOf("a1")), tree.getSelectedIndices());
    }

    /** And when a rebuild really does move it, that is ONE announcement rather than several. */
    @Test
    public void aRebuildThatMovesTheSelectionAnnouncesItOnce() {
        build();
        tree.setExpanded("a", true);
        settle();
        tree.select(indexOf("a2"));
        settle();

        List<Set<Integer>> announced = new ArrayList<>();
        tree.onSelectionChanged.connect(announced::add);

        // The selected row is gone from the model, which a refresh has to say.
        children.put("a", List.of("a1"));
        tree.refresh();
        settle();

        assertEquals("a rebuild announced " + announced.size() + " times: " + announced,
                1, announced.size());
    }

    /** A fold hides the selection without dropping it, as VS Code's tree does: nothing is announced. */
    @Test
    public void aFoldKeepsTheSelectionItHides() {
        build();
        tree.setExpanded("a", true);
        settle();
        tree.select(indexOf("a2"));
        settle();

        List<Set<Integer>> announced = new ArrayList<>();
        tree.onSelectionChanged.connect(announced::add);
        tree.setExpanded("a", false);
        settle();
        assertTrue("a fold announced " + announced, announced.isEmpty());

        tree.setExpanded("a", true);
        settle();
        assertTrue("unfolded, the row is selected again", tree.getSelectedIndices().contains(indexOf("a2")));
    }

    private int indexOf(String item) {
        List<TreeRow<String>> rows = tree.visibleRows();
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).item().equals(item)) return i;
        }
        throw new AssertionError("no row for " + item);
    }

    /**
     * <b>An explicit {@code setExpanded} beats a toggle queued in the same frame.</b>
     *
     * <p>A queued fold is a request made <em>before</em> the decision, and it applies by flipping
     * whatever it finds — so left in the queue it undoes the set on the next frame rather than agreeing
     * with it. That is what made creating a file in a folder open it and then shut it again a frame
     * later, reported as the new file folding the folder.</p>
     */
    @Test
    public void anExplicitExpandDropsAToggleQueuedInTheSameFrame() {
        tree = build();
        assertFalse(tree.isExpanded("a"));

        // The press that folded it, queued during dispatch as a renderer's twisty does it...
        tree.requestToggle("a");
        // ...and then something decides, in the same frame, that it must be open.
        tree.setExpanded("a", true);
        for (int i = 0; i < 4; i++) frame();

        assertTrue("the queued toggle must not undo the explicit set", tree.isExpanded("a"));
    }

    /** The other direction holds too: a set to CLOSED is not re-opened by a stale queued toggle. */
    @Test
    public void anExplicitCollapseAlsoWins() {
        tree = build();
        tree.setExpanded("a", true);
        for (int i = 0; i < 4; i++) frame();

        tree.requestToggle("a");
        tree.setExpanded("a", false);
        for (int i = 0; i < 4; i++) frame();

        assertFalse(tree.isExpanded("a"));
    }

    /** A queue with nothing competing still works — the drop must not break ordinary folding. */
    @Test
    public void aQueuedToggleStillFoldsOnItsOwn() {
        tree = build();
        tree.setExpanded("a", true);
        for (int i = 0; i < 4; i++) frame();

        tree.requestToggle("a");
        for (int i = 0; i < 4; i++) frame();

        assertFalse("a queued toggle alone still applies", tree.isExpanded("a"));
    }
}
