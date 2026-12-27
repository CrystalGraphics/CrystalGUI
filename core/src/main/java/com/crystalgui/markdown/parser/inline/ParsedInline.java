// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.parser.inline;

import java.util.Objects;
import com.crystalgui.markdown.parser.internal.inline.ParsedInlineImpl;
import com.crystalgui.markdown.node.Node;

/**
 * The result of a single inline parser. Use the static methods to create instances.
 *
 * <p><em>This interface is not intended to be implemented by clients.</em>
 */
public interface ParsedInline {

    static ParsedInline none() {
        return null;
    }

    static ParsedInline of(Node node, Position position) {
        Objects.requireNonNull(node, "node must not be null");
        Objects.requireNonNull(position, "position must not be null");
        return new ParsedInlineImpl(node, position);
    }
}
