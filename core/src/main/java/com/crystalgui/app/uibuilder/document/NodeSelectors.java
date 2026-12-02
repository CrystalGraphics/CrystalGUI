package com.crystalgui.app.uibuilder.document;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.crystalgui.ui.dom.ClassNames;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;

/**
 * A selector a sheet can use to reach a node — what the Hierarchy's <b>Copy Selector</b> puts on the clipboard.
 *
 * <pre>{@code
 * NodeSelectors.cssPath(saveButton, document.root());   // "#header > button.primary"
 * NodeSelectors.cssPath(title, document.root());        // "#title"
 * NodeSelectors.cssPath(secondRow, document.root());    // "#list > element:nth-child(2)", when classes can't tell
 * }</pre>
 *
 * <p>Ported from Chromium DevTools' {@code DOMPath.ts} ({@code cssPathStep}, BSD-3-Clause), optimised form: steps
 * from the node up, ending at the first node with an id or at {@code root}. A step is the type, with the node's classes
 * when a sibling of the same type needs telling apart, or {@code :nth-child(n)} when classes can't do it.</p>
 *
 * <ul>
 *   <li>Engine state classes ({@code __selected__}, {@code __labelled__}) are left out: a sheet does not
 *       write them and they come and go.</li>
 *   <li>A type of CrystalGUI's own is written bare ({@code button}). A mod's type has no CSS spelling, so its step is
 *       {@code *}, and its classes or position pick it out.</li>
 *   <li>{@code root} is where the walk stops, never above it — the canvas is not part of the document.</li>
 * </ul>
 */
public final class NodeSelectors {

    private NodeSelectors() {
    }

    /** The selector for {@code node}, walking no higher than {@code root}. */
    public static String cssPath(UIElement node, UIElement root) {
        List<String> steps = new ArrayList<>();
        for (UIElement at = node; at != null; at = at.parentElement()) {
            if (!at.id().isEmpty()) {
                steps.add(0, "#" + at.id());
                break;
            }
            if (at == root || at.parentElement() == null) {
                steps.add(0, type(at));
                break;
            }
            steps.add(0, step(at));
        }
        return String.join(" > ", steps);
    }

    /** The type as a sheet spells it. */
    private static String type(UIElement node) {
        Name name = node.name();
        return name.namespace().equals(Name.DEFAULT_NAMESPACE) ? name.local() : "*";
    }

    private static String step(UIElement node) {
        Set<String> own = authoredClasses(node);
        boolean needsClasses = false;
        boolean needsNthChild = false;
        int ownIndex = -1;
        // The children CSS counts, so the number is the one :nth-child() reads
        List<UIElement> siblings = node.parentElement().styledChildren();
        for (int i = 0; i < siblings.size() && (ownIndex == -1 || !needsNthChild); i++) {
            UIElement sibling = siblings.get(i);
            if (sibling == node) {
                ownIndex = i;
                continue;
            }
            if (needsNthChild || !sibling.tagName().equals(node.tagName())) continue;
            needsClasses = true;
            // Classes it shares with this sibling tell nothing apart
            Set<String> left = new LinkedHashSet<>(own);
            if (left.isEmpty()) {
                needsNthChild = true;
                continue;
            }
            for (String name : authoredClasses(sibling)) {
                if (left.remove(name) && left.isEmpty()) {
                    needsNthChild = true;
                    break;
                }
            }
        }
        StringBuilder step = new StringBuilder(type(node));
        // The engine's own nodes, such as resize handles, have no position CSS counts
        if (needsNthChild && ownIndex >= 0) {
            step.append(":nth-child(").append(ownIndex + 1).append(')');
        } else if (needsClasses) {
            for (String name : own) step.append('.').append(name);
        }
        return step.toString();
    }

    private static Set<String> authoredClasses(UIElement node) {
        return new LinkedHashSet<>(ClassNames.authored(node.getClasses()));
    }
}
