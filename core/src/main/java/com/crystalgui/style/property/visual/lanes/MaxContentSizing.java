package com.crystalgui.style.property.visual.lanes;

/**
 * CSS {@code max-content-sizing} (Chromium's, behind a flag; explainers-by-googlers/css-shrink-to-fit): with
 * {@code shrink-to-fit}, a box sized by {@code fit-content} or {@code max-content} is as wide as the widest line its text
 * wrapped to. A property of block and flex containers, not of grid lanes.
 *
 * <pre>
 *   .tip { width: fit-content; max-width: 320px; max-content-sizing: shrink-to-fit; }
 * </pre>
 */
public enum MaxContentSizing { AUTO, SHRINK_TO_FIT }
