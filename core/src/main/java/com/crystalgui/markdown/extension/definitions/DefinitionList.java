package com.crystalgui.markdown.extension.definitions;

import com.crystalgui.markdown.node.CustomBlock;

/** Terms and what each means: a {@code <dl>}. Its children are {@link Term}s and {@link Definition}s. */
public final class DefinitionList extends CustomBlock {

    /** What is defined: the line above the first {@code :}. */
    public static final class Term extends CustomBlock {
    }

    /** What it means: the words after a {@code :}, and any blocks under them. */
    public static final class Definition extends CustomBlock {
    }
}
