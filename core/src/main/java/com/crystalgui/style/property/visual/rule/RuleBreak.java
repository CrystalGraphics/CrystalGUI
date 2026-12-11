package com.crystalgui.style.property.visual.rule;

/**
 * CSS {@code column-rule-break} and {@code row-rule-break}: whether a gap's rule is cut where it meets another gap.
 *
 * <pre>{@code
 * .grid { display: grid; column-rule: 2px solid gold; row-rule: 2px solid gold; rule-break: intersection; }
 * }</pre>
 *
 * <p>{@code normal} is {@code intersection} in a grid and {@code none} in a flex or multi-column container.</p>
 */
public enum RuleBreak { NONE, NORMAL, INTERSECTION }
