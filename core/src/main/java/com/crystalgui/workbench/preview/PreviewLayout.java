package com.crystalgui.workbench.preview;

import com.crystalgui.core.command.ActionIcons;

/** What a tab with a preview shows. */
public enum PreviewLayout {

    TEXT("Editor", ActionIcons.TEXT_ONLY),
    BOTH("Editor and Preview", ActionIcons.TEXT_AND_PREVIEW),
    PREVIEW("Preview", ActionIcons.PREVIEW_ONLY);

    private final String label;
    private final String icon;

    PreviewLayout(String label, String icon) {
        this.label = label;
        this.icon = icon;
    }

    public String label() {
        return label;
    }

    public String icon() {
        return icon;
    }

    public static PreviewLayout labelled(String label) {
        for (PreviewLayout each : values()) if (each.label.equals(label)) return each;
        return BOTH;
    }
}
