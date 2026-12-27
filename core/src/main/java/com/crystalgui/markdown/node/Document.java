// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.node;

/** The root block of a document, containing the top-level blocks. */
public class Document extends Block {

    @Override
    public void accept(Visitor visitor) {
        visitor.visit(this);
    }
}
