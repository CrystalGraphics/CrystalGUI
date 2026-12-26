package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.property.StyleValue;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The value of CSS {@code counter-reset}, {@code counter-increment} and {@code counter-set}: names with a number each.
 *
 * <pre>{@code
 * list  { counter-reset: quest; }
 * text  { counter-increment: quest; }          // by 1
 * text::before { content: counter(quest) ". "; }
 * }</pre>
 *
 * {@code reversed()} is not read.
 */
public record CounterChanges(List<Change> changes) {

    public record Change(String name, int value) {
    }

    public static final CounterChanges NONE = new CounterChanges(List.of());

    /** @param unsaid the number of a name written without one: 1 for an increment, 0 otherwise */
    @Nullable
    public static CounterChanges parse(String raw, int unsaid) {
        String value = raw.trim();
        if (value.equalsIgnoreCase("none")) return NONE;
        String[] words = value.split("\\s+");
        List<Change> out = new ArrayList<>();
        for (int i = 0; i < words.length; i++) {
            String name = words[i];
            if (!name.matches("-?[A-Za-z_][\\w-]*|--[\\w-]*") || name.matches("(?i)none|inherit|initial|unset|revert|revert-layer|default")) return null;
            int number = unsaid;
            if (i + 1 < words.length && words[i + 1].matches("[+-]?\\d{1,9}")) number = Integer.parseInt(words[++i]);
            out.add(new Change(name, number));
        }
        return out.isEmpty() ? null : new CounterChanges(List.copyOf(out));
    }

    @Override
    public String toString() {
        if (changes.isEmpty()) return "none";
        StringBuilder out = new StringBuilder();
        for (Change change : changes) {
            if (!out.isEmpty()) out.append(' ');
            out.append(change.name()).append(' ').append(change.value());
        }
        return out.toString();
    }

    public static final class Value extends StyleValue<CounterChanges> {
        private final int unsaid;

        public Value(String raw, int unsaid) {
            super(raw);
            this.unsaid = unsaid;
        }

        @Override
        @Nullable
        protected CounterChanges doCompute(String raw) {
            return CounterChanges.parse(raw, unsaid);
        }
    }
}
