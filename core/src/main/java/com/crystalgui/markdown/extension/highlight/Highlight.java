package com.crystalgui.markdown.extension.highlight;

import com.crystalgui.markdown.node.CustomNode;
import com.crystalgui.markdown.node.Delimited;

/** Marked words, {@code ==so==}: a {@code <mark>}. */
public final class Highlight extends CustomNode implements Delimited {

    @Override
    public String getOpeningDelimiter() {
        return "==";
    }

    @Override
    public String getClosingDelimiter() {
        return "==";
    }
}
