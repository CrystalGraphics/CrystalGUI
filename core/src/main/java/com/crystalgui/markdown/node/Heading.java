// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.node;

/**
 * A heading, e.g.:
 *
 * <pre>
 * First heading
 * =============
 *
 * ## Another heading
 * </pre>
 *
 * @see <a href="https://spec.commonmark.org/0.31.2/#atx-headings">CommonMark Spec: ATX headings</a>
 * @see <a href="https://spec.commonmark.org/0.31.2/#setext-headings">CommonMark Spec: Setext
 *     headings</a>
 */
public class Heading extends Block {

    private int level;

    @Override
    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }
}
