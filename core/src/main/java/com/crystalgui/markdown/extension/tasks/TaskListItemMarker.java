// From commonmark-java 0.33.0 (BSD-2-Clause, Copyright (c) 2015 Atlassian Pty Ltd), modified: THIRD-PARTY.md
package com.crystalgui.markdown.extension.tasks;

import com.crystalgui.markdown.node.CustomNode;

/** A marker node indicating that a list item contains a task. */
public class TaskListItemMarker extends CustomNode {

    private final boolean checked;

    public TaskListItemMarker(boolean checked) {
        this.checked = checked;
    }

    public boolean isChecked() {
        return checked;
    }
}
