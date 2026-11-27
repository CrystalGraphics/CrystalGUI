package com.crystalgui.ui.contract;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.crystalgui.ui.dom.UIElement;

/**
 * A view's widget fields, each a name a convention can match to its data: what binding by name walks.
 *
 * <pre>{@code
 * for (Field f : WidgetFields.of(view.getClass(), level -> true)) match(f.getName(), (UIElement) f.get(view));
 * }</pre>
 *
 * <ul>
 *   <li>Never {@code UIElement} itself or above: its own widget-typed fields ({@code parent}, {@code opener}) are an
 *       element's plumbing, not a view's widgets.</li>
 *   <li>{@code isViewLevel} stops the walk at a class the caller knows holds no widgets of the view.</li>
 * </ul>
 */
public final class WidgetFields {

    private WidgetFields() {
    }

    /** {@code type}'s non-static {@code UIElement} fields, up the levels {@code isViewLevel} accepts. */
    public static List<Field> of(Class<?> type, Predicate<Class<?>> isViewLevel) {
        List<Field> found = new ArrayList<>();
        for (Class<?> level = type; level != null && level != Object.class
                && level != UIElement.class && isViewLevel.test(level);
                level = level.getSuperclass()) {
            for (Field field : level.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) continue;
                if (!UIElement.class.isAssignableFrom(field.getType())) continue;
                found.add(field);
            }
        }
        return found;
    }
}
