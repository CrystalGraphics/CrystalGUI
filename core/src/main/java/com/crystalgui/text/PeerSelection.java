package com.crystalgui.text;

import java.util.List;

/**
 * Where somebody else editing the same text has their carets.
 *
 * @param id         the writer; one peer per id
 * @param name       shown beside the caret
 * @param color      which of the {@link #COLORS} peer colours
 * @param selections empty when they are gone
 */
public record PeerSelection(String id, String name, int color, List<Selection> selections) {

    public static final int COLORS = 8;
}
