package com.crystalgui.style;

import com.crystalgui.core.async.Published;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.style.variable.StyleEnvironment;
import com.crystalgui.style.variable.VarText;
import com.crystalgui.style.variable.VariableTable;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * The theme every document's cascade reads: its variables, and the theme's and the editor scheme's own rules. One
 * immutable generation of it is published; a theme switch builds the next, and a document adopts it at its next frame.
 *
 * <pre>{@code
 * // A document installs the stack once, and adopts each new generation on its own sequence
 * document.styles().addStylesheet(StyleSheet.DEFAULT);
 * document.styles().addStylesheet(StyleContext.THEME);
 * document.styles().addStylesheet(StyleContext.SCHEME);
 *
 * // Anyone, any thread: what the theme says now
 * String accent = StyleContext.current().variables().get("--accent");
 * }</pre>
 *
 * <p>{@link #THEME} and {@link #SCHEME} are slots, not sheets: {@link #resolve} answers this generation's rules for
 * them. Any other sheet is the same in every generation; what its {@code var()}s come to is each element's.</p>
 */
public final class StyleContext {

    /** The stack's slot for the active theme's own rules, installed between the user-agent sheet and the schemes. */
    public static final StyleSheet THEME = StyleSheet.parse("", "the theme's rules");

    /** The stack's slot for the active editor scheme's rules. */
    public static final StyleSheet SCHEME = StyleSheet.parse("", "the editor scheme's rules");

    /** The published generations. Updated by the style service; read from any thread. */
    public static final Published<StyleContext> PUBLISHED = Published.of("style", new StyleContext(VariableTable.EMPTY,
            StyleSheet.parse(""), StyleSheet.parse(""), null, null, false));

    private final StyleEnvironment environment;
    private final StyleSheet theme;
    private final StyleSheet scheme;
    @Nullable
    private final String themeId;
    @Nullable
    private final String schemeId;
    private final boolean light;

    /**
     * @param variables the theme's, every definition worked out
     * @param theme     the rules the active theme and its ancestors add
     * @param scheme    the same for the editor scheme
     * @param light     whether the theme draws on a light ground, which decides which file-type icons are drawn
     */
    public StyleContext(VariableTable variables, StyleSheet theme, StyleSheet scheme,
                        @Nullable String themeId, @Nullable String schemeId, boolean light) {
        this.environment = StyleEnvironment.of(variables);
        this.theme = theme;
        this.scheme = scheme;
        this.themeId = themeId;
        this.schemeId = schemeId;
        this.light = light;
    }

    /** The generation this thread reads: the one its frame pinned, else the latest. */
    public static StyleContext current() {
        return PUBLISHED.current();
    }

    /** The generation's number: a document that adopted this one has nothing to do until it changes. */
    public static long number() {
        return PUBLISHED.generation().number();
    }

    /** The theme's variables, worked out. */
    public Map<String, String> variables() {
        return environment.theme().values();
    }

    /** What an element has when no rule has defined a variable on it or above it. */
    public StyleEnvironment environment() {
        return environment;
    }

    @Nullable
    public String themeId() {
        return themeId;
    }

    @Nullable
    public String schemeId() {
        return schemeId;
    }

    /** Whether the theme draws on a light ground. */
    public boolean light() {
        return light;
    }

    /** The sheet the cascade reads for {@code base} in this generation: itself, unless it is a slot. */
    public StyleSheet resolve(StyleSheet base) {
        if (base == THEME) return theme;
        return base == SCHEME ? scheme : base;
    }

    /**
     * Parses, on the job pool, what this theme makes of the values in every sheet a document is likely to have, so
     * the documents that adopt it find them ready.
     */
    public StyleContext prepared() {
        Map<String, VarText> userAgent = StyleSheet.DEFAULT.rootVariables();
        StyleEnvironment root = environment.atThemeRoot(userAgent, userAgent.keySet());
        StyleSheet.DEFAULT.warmValues(root);
        for (StyleSheet sheet : StyleSheetRegistry.loaded()) sheet.warmValues(root);
        return this;
    }

    /** A new generation with the same content, for a change that is in the sheets' text: a hot reload. */
    public StyleContext renewed() {
        return new StyleContext(environment.theme(), theme, scheme, themeId, schemeId, light);
    }
}
