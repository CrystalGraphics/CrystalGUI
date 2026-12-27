package com.crystalgui.markdown.syntax;

import com.crystalgui.text.syntax.Language;
import com.crystalgui.text.syntax.LanguageRegistry;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** The languages a fence can name. */
public final class FenceLanguages {

    private FenceLanguages() {
    }

    /** What {@code ```name} means, by its name or its files' extension; null for one that nothing here colours. */
    @Nullable
    public static Language of(@Nullable String name) {
        if (name == null || name.isEmpty()) return null;
        String lower = name.toLowerCase(Locale.ROOT);
        String extension = switch (lower) {
            case "javascript" -> "js";
            case "typescript" -> "ts";
            case "python" -> "py";
            case "kotlin" -> "kt";
            case "bash", "shell", "zsh" -> "sh";
            case "markdown" -> "md";
            case "yaml" -> "yml";
            case "jsonc", "json5" -> "json";
            default -> lower;
        };
        String file = "code." + extension;
        return LanguageRegistry.isKnown(file) ? LanguageRegistry.forFileName(file).language() : null;
    }
}
