package com.crystalgui.widget.texteditor;

/**
 * A button in a {@link TextEditor}'s gutter, beside one row, such as the arrow that runs a class.
 *
 * <pre>{@code
 * editor.setGutterMarks(source -> List.of(
 *         new GutterMark(4, "run", "Run Orrery.main()", () -> run(file))));
 * }</pre>
 *
 * <pre>{@code
 * .editor-gutter-mark:state(run) { overlay: icon("crystalgui:actions/play"); }
 * }</pre>
 *
 * @param row     the document row, counted from 0
 * @param state   the state a sheet draws it by
 * @param tooltip what pressing it does
 * @param onPress run on the frame thread
 */
public record GutterMark(int row, String state, String tooltip, Runnable onPress) {
}
