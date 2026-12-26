package com.crystalgui.style.property.visual.shadow;

import com.crystalgui.style.CssMath;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleValue;

import javax.annotation.Nullable;

/**
 * A shadow declaration, parsed once and resolved per element, since its lengths may be {@code em}.
 *
 * <pre>
 *   text-shadow: 0 0 0.5em currentcolor   -&gt; 5px blur at 10px, 8px at 16px, per matched element
 * </pre>
 */
public class ShadowValue extends StyleValue<ShadowList> implements FontRelative<ShadowList> {

    private final ShadowGrammar grammar;
    @Nullable
    private final ShadowParser.Parsed parsed;
    /** {@code em} inside a {@code calc()}, which folds only once the font size is known. */
    private final boolean foldedLate;

    public ShadowValue(String rawValue, ShadowGrammar grammar) {
        super(rawValue);
        this.grammar = grammar;
        ShadowParser.Parsed written = ShadowParser.parse(rawValue, grammar);
        this.foldedLate = written == null && FontRelative.mentionsEm(rawValue);
        this.parsed = foldedLate ? folded(rawValue, REFERENCE_FONT_SIZE) : written;
    }

    @Nullable
    private ShadowParser.Parsed folded(String raw, float fontSize) {
        return ShadowParser.parse(CssMath.fold(FontRelative.inPixels(raw, fontSize)), grammar);
    }

    @Override
    protected @Nullable ShadowList doCompute(String rawValue) {
        return parsed == null ? null : parsed.resolve(REFERENCE_FONT_SIZE);
    }

    @Override
    public boolean isFontRelative() {
        return parsed != null && (foldedLate || parsed.isFontRelative());
    }

    @Override
    public ShadowList resolveAgainst(float fontSize) {
        ShadowParser.Parsed at = foldedLate ? folded(rawValue, fontSize) : parsed;
        return (at != null ? at : parsed).resolve(fontSize);
    }

    public ShadowGrammar grammar() {
        return grammar;
    }
}
