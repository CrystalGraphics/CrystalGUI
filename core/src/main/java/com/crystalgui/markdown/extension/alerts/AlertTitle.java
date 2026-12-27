// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.extension.alerts;

import com.crystalgui.markdown.node.CustomNode;

/**
 * Inline content container for the optional custom title of an {@link Alert}.
 *
 * <p>When present, an {@code AlertTitle} is always the first child of an {@link Alert}. Its own
 * children are the parsed inline nodes of the title (i.e., the text after the {@code [!TYPE]}
 * marker on the same line). For example, in
 *
 * <pre>{@code
 * > [!NOTE] Custom _title_
 * > Body text
 * }</pre>
 *
 * the {@code AlertTitle} contains a {@code Text} node ({@code "Custom "}) followed by an {@code
 * Emphasis} node wrapping {@code "title"}.
 *
 * @see AlertsExtension.Builder#allowCustomTitles(boolean)
 */
public class AlertTitle extends CustomNode {}
