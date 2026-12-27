// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.parser.internal.inline;

import com.crystalgui.markdown.node.Node;
import com.crystalgui.markdown.parser.inline.LinkResult;
import com.crystalgui.markdown.parser.inline.Position;

public class LinkResultImpl implements LinkResult {
    @Override
    public LinkResult includeMarker() {
        includeMarker = true;
        return this;
    }

    public enum Type {
        WRAP,
        REPLACE
    }

    private final Type type;
    private final Node node;
    private final Position position;

    private boolean includeMarker = false;

    public LinkResultImpl(Type type, Node node, Position position) {
        this.type = type;
        this.node = node;
        this.position = position;
    }

    public Type getType() {
        return type;
    }

    public Node getNode() {
        return node;
    }

    public Position getPosition() {
        return position;
    }

    public boolean isIncludeMarker() {
        return includeMarker;
    }
}
