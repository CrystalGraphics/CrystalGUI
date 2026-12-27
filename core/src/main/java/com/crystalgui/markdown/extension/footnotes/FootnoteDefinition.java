// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.extension.footnotes;

import com.crystalgui.markdown.node.CustomBlock;

/**
 * A footnote definition, e.g.:
 *
 * <pre><code>
 * [^foo]: This is the footnote text
 * </code></pre>
 *
 * The {@link #getLabel() label} is the text in brackets after {@code ^}, so {@code foo} in the
 * example. The contents of the footnote are child nodes of the definition, a {@link
 * com.crystalgui.markdown.node.Paragraph} in the example.
 *
 * <p>Footnote definitions are parsed even if there's no corresponding {@link FootnoteReference}.
 */
public class FootnoteDefinition extends CustomBlock {

    private String label;

    public FootnoteDefinition(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
