package com.crystalgui.application.state;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import com.crystalgraphics.net.object.CgNetType;

/**
 * One state of an application: a name its document reads it by, and the networked type it holds. A type is its own
 * key, named by its path, so most applications never make one; two states of one type take a key each.
 *
 * <pre>{@code
 * ApplicationKind.define("mymod:pet").state(PetApp.PET)...build();                // the type is its own key: "pet"
 *
 * public static final StateKey<PetData> MOTHER = StateKey.of("mother", PetApp.PET);
 * public static final StateKey<PetData> FATHER = StateKey.of("father", PetApp.PET);
 * ApplicationKind.define("mymod:breeding").state(MOTHER).state(FATHER)...build();
 * Replica<PetData> mother = app.state(MOTHER);                                  // a document reads mother.name
 * }</pre>
 *
 * <ul>
 *   <li>A key's name is unique within its application, and is what a document's paths start with.</li>
 *   <li>Two keys are equal when their names and types are.</li>
 * </ul>
 */
public final class StateKey<T> {

    private static final Map<CgNetType<?>, StateKey<?>> OWN = new ConcurrentHashMap<>();

    private final String name;
    private final CgNetType<T> type;

    private StateKey(String name, CgNetType<T> type) {
        this.name = name;
        this.type = type;
    }

    /** A key named {@code name} for a state of {@code type}. */
    public static <T> StateKey<T> of(String name, CgNetType<T> type) {
        if (name.isEmpty() || name.indexOf('.') >= 0) throw new IllegalArgumentException("a state's name is one word, not '" + name + "'");
        return new StateKey<>(name, Objects.requireNonNull(type, "type"));
    }

    /** {@code type} as its own key, named by the last part of its path: {@code mymod:pets/pet} is {@code pet}. */
    @SuppressWarnings("unchecked")
    public static <T> StateKey<T> of(CgNetType<T> type) {
        return (StateKey<T>) OWN.computeIfAbsent(type, t -> {
            String path = t.name().substring(t.name().indexOf(':') + 1);
            return new StateKey<>(path.substring(path.lastIndexOf('/') + 1), (CgNetType<Object>) t);
        });
    }

    public String name() {
        return name;
    }

    public CgNetType<T> type() {
        return type;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof StateKey<?> k && k.name.equals(name) && k.type == type;
    }

    @Override
    public int hashCode() {
        return name.hashCode() * 31 + type.hashCode();
    }

    @Override
    public String toString() {
        return "StateKey[" + name + " " + type.name() + "]";
    }
}
