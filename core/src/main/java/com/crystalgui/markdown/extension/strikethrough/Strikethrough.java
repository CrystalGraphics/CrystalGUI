// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.extension.strikethrough;

import com.crystalgui.markdown.node.CustomNode;
import com.crystalgui.markdown.node.Delimited;

/** A strikethrough node containing text and other inline nodes as children. */
public class Strikethrough extends CustomNode implements Delimited {

    private String delimiter;

    public Strikethrough(String delimiter) {
        this.delimiter = delimiter;
    }

    @Override
    public String getOpeningDelimiter() {
        return delimiter;
    }

    @Override
    public String getClosingDelimiter() {
        return delimiter;
    }
}
