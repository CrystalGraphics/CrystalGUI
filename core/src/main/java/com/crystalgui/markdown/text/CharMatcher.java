// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.text;

/**
 * Matcher interface for {@code char} values.
 *
 * <p>Note that because this matches on {@code char} values only (as opposed to {@code int} code
 * points), this only operates on the level of code units and doesn't support supplementary
 * characters (see {@link Character#isSupplementaryCodePoint(int)}).
 */
public interface CharMatcher {

    boolean matches(char c);
}
