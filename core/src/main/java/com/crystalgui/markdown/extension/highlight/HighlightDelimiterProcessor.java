// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.extension.highlight;

import com.crystalgui.markdown.node.Node;
import com.crystalgui.markdown.node.Nodes;
import com.crystalgui.markdown.node.SourceSpans;
import com.crystalgui.markdown.node.Text;
import com.crystalgui.markdown.parser.delimiter.DelimiterProcessor;
import com.crystalgui.markdown.parser.delimiter.DelimiterRun;

/** {@code ==marked==}, which IntelliJ has and GitHub does not: always two of them. */
public final class HighlightDelimiterProcessor implements DelimiterProcessor {

    @Override
    public char getOpeningCharacter() {
        return '=';
    }

    @Override
    public char getClosingCharacter() {
        return '=';
    }

    @Override
    public int getMinLength() {
        return 2;
    }

    @Override
    public int process(DelimiterRun openingRun, DelimiterRun closingRun) {
        if (openingRun.length() == closingRun.length() && openingRun.length() == 2) {
            Text opener = openingRun.getOpener();

            Node highlight = new Highlight();

            SourceSpans sourceSpans = new SourceSpans();
            sourceSpans.addAllFrom(openingRun.getOpeners(openingRun.length()));

            for (Node node : Nodes.between(opener, closingRun.getCloser())) {
                highlight.appendChild(node);
                sourceSpans.addAll(node.getSourceSpans());
            }

            sourceSpans.addAllFrom(closingRun.getClosers(closingRun.length()));
            highlight.setSourceSpans(sourceSpans.getSourceSpans());

            opener.insertAfter(highlight);

            return openingRun.length();
        } else {
            return 0;
        }
    }
}
