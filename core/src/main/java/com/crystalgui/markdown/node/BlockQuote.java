// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.node;

/**
 * A block quote, e.g.:
 *
 * <pre>
 * &gt; Some quoted text
 * </pre>
 *
 * <p>Note that child nodes are themselves blocks, e.g. {@link Paragraph}, {@link ListBlock} etc.
 *
 * @see <a href="https://spec.commonmark.org/0.31.2/#block-quotes">CommonMark Spec</a>
 */
public class BlockQuote extends Block {

    @Override
    public void accept(Visitor visitor) {
        visitor.visit(this);
    }
}
