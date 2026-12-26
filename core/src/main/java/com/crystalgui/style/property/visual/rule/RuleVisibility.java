package com.crystalgui.style.property.visual.rule;

/**
 * CSS {@code column-rule-visibility-items} and {@code row-rule-visibility-items}: which gaps get a rule.
 *
 * <pre>{@code
 * .tabs { display: flex; column-rule: 1px solid gray; column-rule-visibility-items: between; }
 * }</pre>
 *
 * <p>{@code all}: every gap, empty ones too. {@code around}: a gap with an item on at least one side.
 * {@code between}: a gap with items on both sides. {@code normal}: {@code between} in a flex or multi-column container,
 * {@code around} in a grid.</p>
 */
public enum RuleVisibility { ALL, AROUND, BETWEEN, NORMAL }
