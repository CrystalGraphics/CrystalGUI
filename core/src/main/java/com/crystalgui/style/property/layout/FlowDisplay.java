package com.crystalgui.style.property.layout;

/** Whether {@code display} asked for a {@code flow-root}. */
public enum FlowDisplay {
    NONE,
    FLOW_ROOT,
    /** No box of its own: its children are laid out in its parent. */
    CONTENTS
}
