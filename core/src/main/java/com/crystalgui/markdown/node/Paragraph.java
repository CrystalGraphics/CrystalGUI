// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.node;

/**
 * A paragraph block, contains inline nodes such as {@link Text}
 *
 * @see <a href="https://spec.commonmark.org/0.31.2/#paragraphs">CommonMark Spec</a>
 */
public class Paragraph extends Block {

    @Override
    public void accept(Visitor visitor) {
        visitor.visit(this);
    }
}
