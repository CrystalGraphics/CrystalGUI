package com.crystalgui.text.collab;

import com.crystalgui.text.ChangeSet;

/** One accepted edit of a shared text, and which writer made it. */
public record Update(String writer, ChangeSet changes) {
}
