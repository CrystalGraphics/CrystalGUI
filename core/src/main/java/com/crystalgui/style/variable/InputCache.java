package com.crystalgui.style.variable;

import org.jetbrains.annotations.Nullable;

/**
 * What one {@link VarText} comes to, by the values of the variables it names. Two environments that agree on those
 * share one result, whatever else they differ in; a lookup that finds one allocates nothing.
 *
 * <p>The last few combinations are kept. The same inputs answer the same instance while theirs is, and an equal one
 * after, which is no changed style. Safe from any thread, as a worker resolves values ahead of the style pass.</p>
 */
final class InputCache<R> {

    /** Each is one combination of the values its text names; a theme and a few scopes make a handful. */
    private static final int MAX = 16;

    /** What turns substituted text into a result. */
    @FunctionalInterface
    interface Maker<R> {
        /** What {@code text}, with its variables filled in, comes to; null when it is not valid. */
        @Nullable
        R make(String text);
    }

    /** {@code screen} is what a text that asks {@code media()} was worked out on, else null. */
    private record Entry(String[] inputs, @Nullable String screen, @Nullable Object result) {
    }

    private static final Entry[] NONE = new Entry[0];

    private final VarText text;
    private final Maker<R> maker;
    /** Newest first. Replaced whole, never written into. */
    private volatile Entry[] entries = NONE;

    InputCache(VarText text, Maker<R> maker) {
        this.text = text;
        this.maker = maker;
    }

    @Nullable
    @SuppressWarnings("unchecked")
    R get(StyleEnvironment environment) {
        String screen = text.readsScreen() ? Conditions.screenKey() : null;
        Entry found = find(entries, environment, screen);
        return (R) (found != null ? found : add(environment, screen)).result();
    }

    private synchronized Entry add(StyleEnvironment environment, @Nullable String screen) {
        Entry[] had = entries;
        Entry found = find(had, environment, screen);
        if (found != null) return found;
        String[] inputs = new String[text.nameCount()];
        for (int i = 0; i < inputs.length; i++) inputs[i] = environment.get(text.name(i));
        String said = text.substitute(environment::get);
        Entry made = new Entry(inputs, screen, said == null ? null : maker.make(said));
        Entry[] next = new Entry[Math.min(had.length + 1, MAX)];
        next[0] = made;
        System.arraycopy(had, 0, next, 1, next.length - 1);
        entries = next;
        return made;
    }

    @Nullable
    private Entry find(Entry[] among, StyleEnvironment environment, @Nullable String screen) {
        for (Entry entry : among) {
            if (java.util.Objects.equals(entry.screen(), screen) && matches(entry.inputs(), environment)) return entry;
        }
        return null;
    }

    private boolean matches(String[] inputs, StyleEnvironment environment) {
        for (int i = 0; i < inputs.length; i++) {
            String now = environment.get(text.name(i));
            if (now == null ? inputs[i] != null : now != inputs[i] && !now.equals(inputs[i])) return false;
        }
        return true;
    }
}
