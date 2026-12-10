package com.crystalgui.style.animation;

import com.crystalgui.style.sheet.StyleRule;

import java.util.List;

/**
 * One {@code @keyframes}: its frames by offset, 0 to 1, lowest first.
 *
 * <pre>{@code
 * @keyframes pulse { from { opacity: 1; } 50% { opacity: 0.4; } to { opacity: 1; } }
 * }</pre>
 */
public record Keyframes(String name, List<Frame> frames) {

    public record Frame(float offset, List<StyleRule.Declaration> declarations) {
    }
}
