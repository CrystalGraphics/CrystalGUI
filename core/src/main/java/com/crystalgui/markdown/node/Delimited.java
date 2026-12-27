// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.node;

/** A node that uses delimiters in the source form (e.g. <code>*bold*</code>). */
public interface Delimited {

    /**
     * @return the opening (beginning) delimiter, e.g. <code>*</code>
     */
    String getOpeningDelimiter();

    /**
     * @return the closing (ending) delimiter, e.g. <code>*</code>
     */
    String getClosingDelimiter();
}
