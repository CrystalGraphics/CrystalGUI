package com.crystalgui.style.sheet;

import com.crystalgui.style.sheet.syntax.CssSyntax;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * An {@code @keyframes} rule of a sheet, readable and editable from Java: the web's {@code CSSKeyframesRule}.
 *
 * <pre>{@code
 * KeyframesRule pulse = sheet.keyframes("pulse");
 * pulse.appendRule("50% { transform: scale(1.2); animation-timing-function: ease-out; }");
 * KeyframesRule.Frame half = pulse.findRule("50%");
 * half.setProperty("opacity", "0.5");
 * pulse.deleteRule("100%");
 * }</pre>
 *
 * <p>An edit lands at once: the animations running {@code pulse} follow it, as they do an edited stylesheet.
 * A hot reload of the sheet's file puts back what the file says.</p>
 */
public final class KeyframesRule {

    private final StyleSheet sheet;
    private final String name;
    private final List<Frame> rules = new ArrayList<>();

    KeyframesRule(StyleSheet sheet, String name) {
        this.sheet = sheet;
        this.name = name;
    }

    /** One keyframe block of it: the web's {@code CSSKeyframeRule}. */
    public final class Frame {
        private String keyText;
        private final Map<String, String> style = new LinkedHashMap<>();

        Frame(String keyText) {
            this.keyText = normalized(keyText);
        }

        /** {@code 50%}; {@code from} and {@code to} read as {@code 0%} and {@code 100%}. */
        public String keyText() {
            return keyText;
        }

        public void keyText(String text) {
            this.keyText = normalized(text);
            changed();
        }

        /** Its declarations, property to value, as written. A copy: change it with {@link #setProperty}. */
        public Map<String, String> style() {
            return Collections.unmodifiableMap(new LinkedHashMap<>(style));
        }

        public void setProperty(String property, String value) {
            style.put(named(property), value);
            changed();
        }

        public void removeProperty(String property) {
            if (style.remove(named(property)) != null) changed();
        }

        public String cssText() {
            StringBuilder out = new StringBuilder(keyText).append(" {");
            style.forEach((property, value) -> out.append(' ').append(property).append(": ").append(value).append(';'));
            return out.append(" }").toString();
        }
    }

    private static String normalized(String key) {
        String text = key.trim().toLowerCase(Locale.ROOT);
        if (text.equals("from")) return "0%";
        if (text.equals("to")) return "100%";
        return text;
    }

    public String name() {
        return name;
    }

    /** The keyframe blocks, in the order written. */
    public List<Frame> rules() {
        return Collections.unmodifiableList(rules);
    }

    /**
     * Adds {@code 50% { opacity: 0.5; }}, after the others.
     *
     * @throws IllegalArgumentException when it is no keyframe block
     */
    public Frame appendRule(String css) {
        List<CssSyntax.Rule> read = CssSyntax.rules(css);
        if (read.size() != 1 || read.get(0).atRule() != null || read.get(0).selectors().size() != 1) {
            throw new IllegalArgumentException("'" + css + "' is not one keyframe block, such as '50% { opacity: 0.5; }'");
        }
        CssSyntax.Rule block = read.get(0);
        String key = normalized(block.selectors().get(0).text());
        if (StyleSheet.keyOf(key) == null) {
            throw new IllegalArgumentException("'" + key + "' is no keyframe: from, to, a percentage or a timeline range and a percentage");
        }
        Frame frame = new Frame(key);
        for (CssSyntax.Declaration each : block.declarations()) {
            if (!each.important() && keeps(each.name())) frame.style.put(named(each.name()), each.value());
        }
        rules.add(frame);
        changed();
        return frame;
    }

    /** Removes the last block whose key is {@code keyText}; nothing if there is none. */
    public void deleteRule(String keyText) {
        String key = normalized(keyText);
        for (int i = rules.size() - 1; i >= 0; i--) {
            if (rules.get(i).keyText.equals(key)) {
                rules.remove(i);
                changed();
                return;
            }
        }
    }

    /** The last block whose key is {@code keyText}, or null: the one that wins. */
    @Nullable
    public Frame findRule(String keyText) {
        String key = normalized(keyText);
        for (int i = rules.size() - 1; i >= 0; i--) if (rules.get(i).keyText.equals(key)) return rules.get(i);
        return null;
    }

    public String cssText() {
        StringBuilder out = new StringBuilder("@keyframes ").append(name).append(" {");
        for (Frame each : rules) out.append("\n  ").append(each.cssText());
        return out.append("\n}").toString();
    }

    /** A keyframe takes no {@code animation-*} but how it eases and composes, as on the web. */
    private static boolean keeps(String property) {
        String name = property.toLowerCase(Locale.ROOT);
        return !(name.equals("animation") || name.startsWith("animation-"))
                || name.equals("animation-timing-function") || name.equals("animation-composition");
    }

    /** A property's name is any case, a variable's the one it was given. */
    private static String named(String property) {
        return property.startsWith("--") ? property : property.toLowerCase(Locale.ROOT);
    }

    private void changed() {
        sheet.keyframesEdited(this);
    }

    /** A rule for {@code name} made from the at-rule's text, or null when it holds no block. */
    @Nullable
    static KeyframesRule parse(StyleSheet sheet, String name, String atRuleText) {
        int open = atRuleText.indexOf('{'), close = atRuleText.lastIndexOf('}');
        if (open < 0 || close <= open) return null;
        KeyframesRule out = new KeyframesRule(sheet, name);
        for (CssSyntax.Rule block : CssSyntax.rules(atRuleText.substring(open + 1, close))) {
            for (CssSyntax.Selector selector : block.selectors()) {
                String key = normalized(selector.text());
                if (StyleSheet.keyOf(key) == null) continue;
                Frame frame = out.new Frame(key);
                for (CssSyntax.Declaration each : block.declarations()) {
                    if (!each.important() && keeps(each.name())) frame.style.put(named(each.name()), each.value());
                }
                out.rules.add(frame);
            }
        }
        return out;
    }
}
