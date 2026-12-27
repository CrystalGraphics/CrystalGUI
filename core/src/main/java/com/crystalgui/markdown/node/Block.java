// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.node;

/** Block nodes such as paragraphs, list blocks, code blocks etc. */
public abstract class Block extends Node {

    @Override
    public Block getParent() {
        return (Block) super.getParent();
    }

    @Override
    protected void setParent(Node parent) {
        if (!(parent instanceof Block)) {
            throw new IllegalArgumentException(
                    "Parent of block must also be block (can not be inline)");
        }
        super.setParent(parent);
    }
}
