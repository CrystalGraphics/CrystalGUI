package com.crystalgui.html.parser;

import com.crystalgui.html.tree.HtmlAttribute;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** How SVG's and MathML's names are spelt, which HTML reads in lower case, and which tags leave them. */
final class HtmlForeign {

    private static final Map<String, String> TAGS = spelt("altGlyph altGlyphDef altGlyphItem animateColor animateMotion "
            + "animateTransform clipPath feBlend feColorMatrix feComponentTransfer feComposite feConvolveMatrix "
            + "feDiffuseLighting feDisplacementMap feDistantLight feDropShadow feFlood feFuncA feFuncB feFuncG feFuncR "
            + "feGaussianBlur feImage feMerge feMergeNode feMorphology feOffset fePointLight feSpecularLighting feSpotLight "
            + "feTile feTurbulence foreignObject glyphRef linearGradient radialGradient textPath");
    private static final Map<String, String> SVG = spelt("attributeName attributeType baseFrequency baseProfile calcMode "
            + "clipPathUnits diffuseConstant edgeMode filterUnits glyphRef gradientTransform gradientUnits kernelMatrix "
            + "kernelUnitLength keyPoints keySplines keyTimes lengthAdjust limitingConeAngle markerHeight markerUnits "
            + "markerWidth maskContentUnits maskUnits numOctaves pathLength patternContentUnits patternTransform patternUnits "
            + "pointsAtX pointsAtY pointsAtZ preserveAlpha preserveAspectRatio primitiveUnits refX refY repeatCount repeatDur "
            + "requiredExtensions requiredFeatures specularConstant specularExponent spreadMethod startOffset stdDeviation "
            + "stitchTiles surfaceScale systemLanguage tableValues targetX targetY textLength viewBox viewTarget "
            + "xChannelSelector yChannelSelector zoomAndPan");
    private static final Set<String> PREFIXED = words("xlink:actuate xlink:arcrole xlink:href xlink:role xlink:show "
            + "xlink:title xlink:type xml:lang xml:space xmlns:xlink");
    private static final Set<String> LEAVES = words("b big blockquote body br center code dd div dl dt em embed h1 h2 h3 h4 h5 "
            + "h6 head hr i img li listing menu meta nobr ol p pre ruby s small span strong strike sub sup table tt u ul var");

    private HtmlForeign() {
    }

    private static Set<String> words(String all) {
        Set<String> out = new HashSet<>();
        for (String each : all.split(" ")) out.add(each);
        return out;
    }

    private static Map<String, String> spelt(String all) {
        Map<String, String> out = new HashMap<>();
        for (String each : words(all)) out.put(each.toLowerCase(Locale.ROOT), each);
        return out;
    }

    static String svgTag(String name) {
        return TAGS.getOrDefault(name, name);
    }

    static void svgAttributes(List<HtmlAttribute> attributes) {
        attributes.replaceAll(each -> {
            String name = SVG.get(each.name());
            return name == null ? each : new HtmlAttribute(name, each.value());
        });
    }

    static void mathAttributes(List<HtmlAttribute> attributes) {
        attributes.replaceAll(each -> each.name().equals("definitionurl") ? new HtmlAttribute("definitionURL", each.value()) : each);
    }

    static void prefixes(List<HtmlAttribute> attributes) {
        attributes.replaceAll(each -> {
            if (!PREFIXED.contains(each.name())) return each;
            int colon = each.name().indexOf(':');
            return new HtmlAttribute(each.name().substring(0, colon), each.name().substring(colon + 1), each.value());
        });
    }

    /** Whether a start tag is HTML's alone, and so ends the SVG or MathML it is written in. */
    static boolean leaves(HtmlToken token) {
        return LEAVES.contains(token.name) || token.name.equals("font")
                && (token.attribute("color") != null || token.attribute("face") != null || token.attribute("size") != null);
    }
}
