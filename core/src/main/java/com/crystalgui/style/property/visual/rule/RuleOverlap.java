package com.crystalgui.style.property.visual.rule;

/**
 * CSS {@code rule-overlap}: which direction's rules paint on top where a row's meets a column's.
 *
 * <pre>{@code
 * .grid { row-rule: 4px solid red; column-rule: 4px solid blue; rule-overlap: column-over-row; }
 * }</pre>
 */
public enum RuleOverlap { ROW_OVER_COLUMN, COLUMN_OVER_ROW }
