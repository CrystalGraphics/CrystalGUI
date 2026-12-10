package com.crystalgui.style.property.visual;

/**
 * CSS {@code mask-mode}: what of a mask image says how much shows. {@code luminance} reads its brightness, times its
 * opacity; {@code match-source} is {@code alpha} for every image here, there being no SVG {@code <mask>}.
 */
public enum MaskMode {
    MATCH_SOURCE, ALPHA, LUMINANCE
}
