package com.crystalgui.style.property.general.enums;

import java.util.Locale;

import com.crystalgui.style.property.StyleProperty;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.Collections;
import java.util.List;

@Accessors(chain = true)
public class EnumProperty<T extends Enum<T>> extends StyleProperty<T> {
    @Setter
    private List<T> candidates;

    public EnumProperty(String name, Class<T> clazz, T initialValue) {
        this(name, clazz, initialValue, List.of(clazz.getEnumConstants()));
    }

    public EnumProperty(String name, Class<T> clazz, T initialValue, List<T> candidates) {
        super(name, clazz, initialValue, EnumValue.of(clazz));
        this.candidates = Collections.unmodifiableList(candidates);
        // The CSS keyword, not the Java constant: space-between, never SPACE_BETWEEN. A writer, so a property whose
        // keyword is not its constant's name can state another
        setWriter(value -> value.name().toLowerCase(Locale.ROOT).replace('_', '-'));
    }

}
