package com.crystalgui.harness.scene;

import com.crystalgraphics.svg.element.SvgText;
import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgraphics.svg.element.SvgForeignObject;
import com.crystalgraphics.svg.element.SvgGroup;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

/**
 * SVG as elements: shapes styled by CSS inside an {@code svg}, drawn in its {@code viewBox}: fills and strokes, a
 * dashed ring, round caps and joins, a group faded as one, a turned shape, a path of curves and an arc.
 *
 * <p>Captures {@code svg}; {@code -Dcrystalgui.harness.svg.exit=true} ends the run after it.
 * {@code -Dcrystalgui.harness.svg.page=2} shows structure, text, animation and {@code url(#id)} on boxes instead, captured
 * as {@code svg2-a}, {@code svg2-b} and {@code svg2-c} half a second apart.</p>
 */
public class CgUiSvgScene extends UiDocumentScene {

    private static final String STYLES = """
            * { box-sizing: border-box; }
            .row { color: #FFFFFF; display: flex; flex-direction: row; flex-wrap: wrap; align-content: flex-start; gap: 16px; padding: 16px; }
            .cell { display: flex; flex-direction: column; gap: 6px; }
            .cell text { color: #E0E0E0; }
            .cell > svg { width: 160px; height: 160px; background-color: #202830; }
            .fill { fill-color: #F0C040; }
            .ring { fill-color: transparent; stroke-color: #60C0FF; stroke-width: 8px; stroke-dasharray: 30 14;
                    stroke-dashoffset: 10px; stroke-linecap: round; }
            .soft { fill-color: #FF6070; opacity: 0.6; }
            .stroked { fill-color: #204060; stroke-color: #FFFFFF; stroke-width: 6px; stroke-linejoin: round; }
            .turn { fill-color: #80E080; transform: rotate(20deg); }
            .curve { fill-color: transparent; stroke-color: #FFA040; stroke-width: 5px; stroke-linecap: round; }
            .arc { fill-color: #C080FF; fill-rule: evenodd; }
            .mirror { width: 100px; height: 60px; background-image: linear-gradient(#ff8040, #ffd060); border-radius: 8px;
                      -webkit-box-reflect: below 4px linear-gradient(transparent 30%, rgba(255, 255, 255, 0.5)); }
            """;

    private static final boolean SECOND = Integer.getInteger("crystalgui.harness.svg.page", 1) == 2;

    private static final String BOX_STYLES = """
            .card { width: 100px; height: 100px; background-image: linear-gradient(135deg, #ff8040, #6040ff); }
            .file { width: 160px; height: 160px; background-color: #202830;
                    background-image: url(cgui_harness:svg/running.svg); }
            #clipped { clip-path: url(#hex); }
            #masked { mask: url(#fade); }
            #filtered { width: 70px; height: 70px; filter: url(#soften); }
            """;

    @Override
    protected void style(StyleEngine styles) {
        styles.addStylesheet(StyleSheet.parse(BOX_STYLES, "the svg scene's boxes"));
        styles.addStylesheet(StyleSheet.DEFAULT);
        styles.addStylesheet(StyleSheet.parse(STYLES, "the svg scene"));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        UIElement row = new UIElement().addClass("row");
        row.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        if (SECOND) return second(row);
        row.append(cell("Fill and ring", shapes(cls(SvgShape.rect(15, 15, 70, 70), "fill"),
                cls(SvgShape.circle(50, 50, 38), "ring"))));
        row.append(cell("A group at 60%", group()));
        row.append(cell("Stroked polygon", shapes(cls(SvgShape.polygon(50, 8, 92, 40, 76, 90, 24, 90, 8, 40),
                "stroked"))));
        row.append(cell("Turned rect", shapes(cls(SvgShape.rect(30, 30, 40, 40), "turn"))));
        row.append(cell("Curves and arcs", shapes(
                cls(SvgShape.path("M10 80 C 30 10, 70 10, 90 80"), "curve"),
                cls(SvgShape.path("M20 90 L40 60 A15 15 0 1 1 70 70 Z"), "arc"))));
        row.append(cell("Parsed, with a symbol", SvgElement.parse(PARSED)));
        row.append(cell("Gradients", SvgElement.parse(GRADIENTS)));
        row.append(cell("Clip and mask", SvgElement.parse(CLIPS)));
        row.append(cell("Markers", SvgElement.parse(MARKERS)));
        row.append(cell("Filters", SvgElement.parse(FILTERS)));
        row.append(cell("Filter graph", SvgElement.parse(GRAPH)));
        row.append(cell("Noise and lights", SvgElement.parse(SHADED)));
        row.append(cell("Subregions and tiles", SvgElement.parse(TILED)));
        row.append(cell("Patterns", SvgElement.parse(PATTERNS)));
        row.append(cell("Text", SvgElement.parse(TEXTS)));
        row.append(cell("SMIL", SvgElement.parse(SMIL)));
        row.append(cell("Box reflect", new UIElement().addClass("mirror")));
        row.append(cell("Text on a path", SvgElement.parse(TEXTPATH)));
        row.append(cell("foreignObject", foreign()));
        return row;
    }

    private static UIElement second(UIElement row) {
        row.append(cell("use hands down", SvgElement.parse(INHERIT)));
        row.append(cell("Focal gradients", SvgElement.parse(FOCAL)));
        row.append(cell("Viewport and context", SvgElement.parse(VIEWPORT)));
        row.append(cell("feImage of a shape", SvgElement.parse(FEIMAGE)));
        row.append(cell("Vertical and pathed text", SvgElement.parse(VERTICAL)));
        row.append(cell("Animation", SvgElement.parse(ANIMATED)));
        row.append(SvgElement.parse(DEFS));
        row.append(cell("Box clip-path url()", card("clipped")));
        row.append(cell("Box mask url()", card("masked")));
        row.append(cell("Box filter url()", card("filtered")));
        row.append(cell("A .svg file that runs", new UIElement().addClass("file")));
        row.append(cell("Selected text", selected()));
        return row;
    }

    private static UIElement selected() {
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 160 160'>"
                + "<text id='s' x='12' y='60' font-size='26' fill='#f0c040'>Select me</text>"
                + "<text x='80' y='110' font-size='22' fill='#60c0ff' text-anchor='middle' rotate='0 8 16 24'>turned</text></svg>");
        return svg.selectSubString((SvgText) svg.find("s"), 3, 5);
    }

    private static UIElement card(String id) {
        UIElement card = new UIElement().addClass("card");
        card.setId(id);
        return card;
    }

    private static final String DEFS = """
            <svg xmlns="http://www.w3.org/2000/svg" width="0" height="0">
              <clipPath id="hex"><polygon points="25,0 75,0 100,50 75,100 25,100 0,50"/></clipPath>
              <linearGradient id="ramp" x1="0" x2="1"><stop offset="0" stop-color="white"/><stop offset="1" stop-color="black"/></linearGradient>
              <mask id="fade"><rect width="100" height="100" fill="url(#ramp)"/></mask>
              <filter id="soften"><feGaussianBlur stdDeviation="3"/></filter>
            </svg>
            """;

    private static final String INHERIT = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <defs><g id="pair"><rect width="26" height="26"/><circle cx="50" cy="13" r="13" fill="#60c0ff"/></g></defs>
              <use href="#pair" x="10" y="12" fill="#ffd060"/>
              <use href="#pair" x="10" y="52" fill="#ff6080" stroke="white" stroke-width="3"/>
            </svg>
            """;

    private static final String FOCAL = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <radialGradient id="lit" fx="0.3" fy="0.3"><stop offset="0" stop-color="white"/><stop offset="1" stop-color="#3060c0"/></radialGradient>
              <radialGradient id="ring" fr="0.2" fx="0.65" fy="0.5"><stop offset="0" stop-color="#ffd060"/><stop offset="1" stop-color="#602060"/></radialGradient>
              <circle cx="27" cy="50" r="23" fill="url(#lit)"/>
              <circle cx="73" cy="50" r="23" fill="url(#ring)"/>
            </svg>
            """;

    private static final String VIEWPORT = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <marker id="m" viewBox="0 0 10 10" refX="5" refY="5" markerWidth="3" markerHeight="3">
                <circle cx="5" cy="5" r="5" fill="context-stroke"/></marker>
              <svg x="10" y="8" width="80" height="34" viewBox="0 0 10 10" preserveAspectRatio="none">
                <circle cx="5" cy="5" r="7" fill="#40c080"/></svg>
              <path d="M12 75 L50 55 L88 75" fill="none" stroke="#ffd060" stroke-width="4" marker-start="url(#m)" marker-mid="url(#m)"/>
              <path d="M12 92 L88 92" fill="none" stroke="#ff6080" stroke-width="4" marker-end="url(#m)" marker-start="url(#m)"/>
            </svg>
            """;

    private static final String FEIMAGE = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <defs><circle id="dot" cx="62" cy="58" r="28" fill="#40a0ff"/>
                <filter id="over" x="0" y="0" width="100" height="100" filterUnits="userSpaceOnUse">
                  <feImage href="#dot" result="dot"/>
                  <feMerge><feMergeNode in="SourceGraphic"/><feMergeNode in="dot"/></feMerge></filter></defs>
              <rect x="10" y="10" width="55" height="55" fill="#ff8040" filter="url(#over)"/>
            </svg>
            """;

    private static final String VERTICAL = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <line x1="80" y1="4" x2="80" y2="96" stroke="#445" stroke-width="0.5"/>
              <text x="80" y="8" font-size="13" fill="#ffd060" writing-mode="tb">縦書き Down</text>
              <line x1="58" y1="4" x2="58" y2="96" stroke="#445" stroke-width="0.5"/>
              <text x="58" y="50" font-size="11" fill="#80e0ff" writing-mode="tb" text-anchor="middle">centred</text>
              <text font-size="10" fill="#c0ff80"><textPath path="M6 90 C 10 40, 30 20, 48 16">own path</textPath></text>
            </svg>
            """;

    private static final String ANIMATED = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <rect x="8" y="8" width="30" height="24" fill="#600000">
                <animate attributeName="fill" by="#00a0a0" dur="2s" repeatCount="indefinite"/></rect>
              <path d="M50 30 L70 10 L90 30" fill="none" stroke="#80ff90" stroke-width="3">
                <animate attributeName="d" values="M50 30 L70 10 L90 30;M50 10 L70 30 L90 10;M50 30 L70 10 L90 30" dur="2s" repeatCount="indefinite"/></path>
              <path d="M-8 -5 L8 0 L-8 5 Z" fill="#ffd060">
                <animateMotion path="M15 70 C 35 40, 65 100, 85 65" dur="2s" rotate="auto-reverse" repeatCount="indefinite"/></path>
              <path d="M15 70 C 35 40, 65 100, 85 65" fill="none" stroke="#335"/>
            </svg>
            """;

    private static final String GRADIENTS = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <defs>
                <linearGradient id="sky" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0" stop-color="#ff5050"/><stop offset="0.5" stop-color="gold"/>
                  <stop offset="1" stop-color="#2050ff" stop-opacity="0.5"/>
                </linearGradient>
                <radialGradient id="ball" cx="40%" cy="35%" r="60%">
                  <stop offset="0" stop-color="white"/><stop offset="1" stop-color="#3060c0"/>
                </radialGradient>
                <linearGradient id="turn" gradientTransform="rotate(90 0.5 0.5)">
                  <stop offset="0" stop-color="#ffffff"/><stop offset="1" stop-color="#ff40a0"/></linearGradient>
                <linearGradient id="bars" x1="0" x2="0.25" spreadMethod="repeat">
                  <stop offset="0" stop-color="#40e0a0"/><stop offset="1" stop-color="#104030"/>
                </linearGradient>
              </defs>
              <rect x="5" y="5" width="40" height="55" fill="url(#sky)"/>
              <circle cx="72" cy="30" r="22" fill="url(#ball)"/>
              <rect x="10" y="68" width="80" height="22" fill="none" stroke="url(#bars)" stroke-width="8"/>
              <rect x="48" y="5" width="12" height="55" fill="url(#turn)"/>
            </svg>
            """;

    private static final String CLIPS = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <defs>
                <clipPath id="two"><circle cx="30" cy="30" r="22"/><rect x="40" y="10" width="45" height="30" transform="rotate(20 60 25)"/></clipPath>
                <clipPath id="half" clipPathUnits="objectBoundingBox"><circle cx="0.5" cy="0.5" r="0.5"/></clipPath>
                <linearGradient id="fade" x1="0" x2="1"><stop offset="0" stop-color="white"/><stop offset="1" stop-color="black"/></linearGradient>
                <mask id="m"><rect x="0" y="72" width="100" height="24" fill="url(#fade)"/></mask>
              </defs>
              <rect width="100" height="50" fill="#f06040" clip-path="url(#two)"/>
              <rect x="10" y="52" width="18" height="18" fill="#40c0f0" style="clip-path: url(#half)"/>
              <rect x="0" y="72" width="100" height="24" fill="#80e060" mask="url(#m)"/>
            </svg>
            """;

    private static final String MARKERS = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <defs>
                <marker id="arrow" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="4" markerHeight="4" orient="auto">
                  <path d="M0 0 L10 5 L0 10 z" fill="#ff7050"/></marker>
                <marker id="dot" viewBox="0 0 10 10" refX="5" refY="5" markerWidth="3" markerHeight="3">
                  <circle cx="5" cy="5" r="5" fill="#ffe060"/></marker>
              </defs>
              <path d="M10 80 L40 30 C50 10 70 10 80 40 L90 85" fill="none" stroke="#80c0ff" stroke-width="4"
                    marker-start="url(#dot)" marker-mid="url(#dot)" marker-end="url(#arrow)"/>
              <line x1="10" y1="95" x2="90" y2="95" stroke="#60e0a0" stroke-width="3" marker-end="url(#arrow)"/>
            </svg>
            """;

    private static final String FILTERS = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <defs>
                <filter id="soft"><feGaussianBlur stdDeviation="2.5"/></filter>
                <filter id="gray"><feColorMatrix type="saturate" values="0"/></filter>
                <filter id="shadow"><feDropShadow dx="3" dy="3" stdDeviation="2" flood-color="black" flood-opacity="0.8"/></filter>
                <filter id="warm"><feComponentTransfer><feFuncR type="linear" slope="1.4"/><feFuncB type="linear" slope="0.4"/></feComponentTransfer></filter>
              </defs>
              <circle cx="25" cy="25" r="15" fill="#ff6040" filter="url(#soft)"/>
              <circle cx="70" cy="25" r="15" fill="#ff6040" filter="url(#gray)"/>
              <rect x="12" y="55" width="30" height="30" fill="#60a0ff" filter="url(#shadow)"/>
              <rect x="58" y="55" width="30" height="30" fill="#60a0c0" filter="url(#warm)"/>
            </svg>
            """;

    private static final String PATTERNS = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <defs>
                <pattern id="dots" width="12" height="12" patternUnits="userSpaceOnUse">
                  <circle cx="6" cy="6" r="3.5" fill="#ffd060"/></pattern>
                <pattern id="grid" width="0.25" height="0.25" viewBox="0 0 10 10">
                  <rect width="10" height="10" fill="#203a5a"/><path d="M0 0 L10 10 M10 0 L0 10" stroke="#60a0ff" stroke-width="1.5"/></pattern>
                <pattern id="slant" width="6" height="6" patternUnits="userSpaceOnUse" patternTransform="rotate(40)">
                  <rect width="3" height="6" fill="#ff80c0"/></pattern>
              </defs>
              <circle cx="30" cy="30" r="24" fill="url(#dots)" stroke="#ffd060"/>
              <rect x="50" y="8" width="44" height="40" fill="url(#grid)"/>
              <path d="M12 62 L50 92 L88 62 Z" fill="url(#dots)" fill-opacity="0.5" stroke="url(#slant)" stroke-width="9" stroke-linejoin="round"/>
            </svg>
            """;

    private static final String TEXTS = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <line x1="50" y1="0" x2="50" y2="100" stroke="#445" stroke-width="0.5"/>
              <text x="50" y="20" font-size="14" style="fill: linear-gradient(to right, #ffd060, #ff5080)" text-anchor="middle">Middle</text>
              <text x="50" y="40" font-size="12" fill="white" text-anchor="end">End</text>
              <text x="8" y="60" font-size="11" fill="#80e0ff">Start <tspan fill="#ff8080" dy="-5" font-size="8">up</tspan><tspan dy="5" fill="#c0a0ff"> down</tspan></text>
              <text x="50" y="72" font-size="12" fill="#c0ff80" text-anchor="middle" dominant-baseline="central" transform="rotate(-10 50 72)">Turned</text>
              <text x="4" y="96" font-size="16" fill-color="transparent" stroke-color="#ff90ff" stroke-width="1.2px" style="font-weight: bold">Outline</text>
            </svg>
            """;

    private static final String SMIL = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <circle cx="25" cy="25" r="8" fill="#ffd060">
                <animate attributeName="r" values="8;18;8" dur="2s" repeatCount="indefinite"/>
                <animate attributeName="fill-color" values="#ffd060;#ff6080;#ffd060" dur="2s" repeatCount="indefinite"/></circle>
              <rect x="60" y="15" width="24" height="24" fill="#60c0ff">
                <animateTransform attributeName="transform" type="rotate" values="0 72 27;360 72 27" dur="4s" repeatCount="indefinite"/></rect>
              <path d="M10 80 L30 60 L50 80 L70 60 L90 80" fill="none" stroke="#80ff90" stroke-width="3">
                <animate attributeName="d" values="M10 80 L30 60 L50 80 L70 60 L90 80;M10 60 L30 80 L50 60 L70 80 L90 60;M10 80 L30 60 L50 80 L70 60 L90 80" dur="3s" repeatCount="indefinite"/></path>
            </svg>
            """;

    private static final String TEXTPATH = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <path id="arc" d="M8 70 C 20 10, 80 10, 92 70" fill="none" stroke="#335" stroke-width="1"/>
              <text font-size="10" fill="#ffd060"><textPath href="#arc" startOffset="6%">Words along a curve</textPath></text>
            </svg>
            """;

    private static final String GRAPH = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <defs>
                <filter id="classic">
                  <feGaussianBlur in="SourceAlpha" stdDeviation="2" result="blur"/>
                  <feOffset in="blur" dx="3" dy="3" result="off"/>
                  <feFlood flood-color="#101030" flood-opacity="0.9" result="color"/>
                  <feComposite in="color" in2="off" operator="in" result="shadow"/>
                  <feMerge><feMergeNode in="shadow"/><feMergeNode in="SourceGraphic"/></feMerge>
                </filter>
                <filter id="outline">
                  <feMorphology in="SourceAlpha" operator="dilate" radius="2" result="fat"/>
                  <feFlood flood-color="#ffffff" result="white"/>
                  <feComposite in="white" in2="fat" operator="in" result="rim"/>
                  <feMerge><feMergeNode in="rim"/><feMergeNode in="SourceGraphic"/></feMerge>
                </filter>
                <filter id="tint">
                  <feFlood flood-color="#ff40a0" result="pink"/>
                  <feBlend in="SourceGraphic" in2="pink" mode="multiply"/>
                </filter>
              </defs>
              <circle cx="28" cy="28" r="16" fill="#60c0ff" filter="url(#classic)"/>
              <circle cx="72" cy="28" r="14" fill="#c04040" filter="url(#outline)"/>
              <rect x="14" y="58" width="72" height="28" fill="#80ff80" filter="url(#tint)"/>
            </svg>
            """;

    private static final String SHADED = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <defs>
                <filter id="noise" x="0" y="0" width="1" height="1"><feTurbulence baseFrequency="0.06" numOctaves="3" type="fractalNoise"/></filter>
                <filter id="cloud" x="0" y="0" width="1" height="1"><feTurbulence baseFrequency="0.05" numOctaves="2"/>
                  <feColorMatrix type="matrix" values="0 0 0 0 0.4  0 0 0 0 0.7  0 0 0 0 1  0 0 0 1 0"/></filter>
                <filter id="lit" x="-0.1" y="-0.1" width="1.2" height="1.2">
                  <feGaussianBlur in="SourceAlpha" stdDeviation="2" result="h"/>
                  <feSpecularLighting in="h" surfaceScale="4" specularConstant="1" specularExponent="20" lighting-color="#ffffff" result="s">
                    <feDistantLight azimuth="225" elevation="45"/></feSpecularLighting>
                  <feComposite in="s" in2="SourceAlpha" operator="in" result="sIn"/>
                  <feComposite in="SourceGraphic" in2="sIn" operator="arithmetic" k1="0" k2="1" k3="1" k4="0"/>
                </filter>
                <filter id="warp" x="0" y="0" width="1" height="1">
                  <feTurbulence baseFrequency="0.04" numOctaves="1" result="n"/>
                  <feDisplacementMap in="SourceGraphic" in2="n" scale="12" xChannelSelector="R" yChannelSelector="G"/></filter>
                <filter id="posterize"><feComponentTransfer>
                  <feFuncR type="discrete" tableValues="0 0.5 1"/><feFuncG type="discrete" tableValues="0 0.5 1"/><feFuncB type="gamma" amplitude="1" exponent="2" offset="0"/>
                </feComponentTransfer></filter>
                <filter id="sharp"><feConvolveMatrix order="3" kernelMatrix="0 -1 0 -1 5 -1 0 -1 0"/></filter>
              </defs>
              <rect x="3" y="3" width="30" height="30" fill="#888" filter="url(#noise)"/>
              <rect x="37" y="3" width="30" height="30" fill="#888" filter="url(#cloud)"/>
              <circle cx="82" cy="18" r="13" fill="#d05050" filter="url(#lit)"/>
              <rect x="3" y="40" width="30" height="24" fill="#40c080" filter="url(#warp)"/>
              <rect x="37" y="40" width="30" height="24" fill="#c0a040" filter="url(#posterize)"/>
              <circle cx="82" cy="52" r="11" fill="#60a0ff" filter="url(#sharp)"/>
            </svg>
            """;

    private static final String TILED = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <defs>
                <filter id="tile" x="0" y="0" width="1" height="1" color-interpolation-filters="sRGB">
                  <feFlood flood-color="#ff8040" x="0" y="0" width="10" height="10" result="a"/>
                  <feOffset in="a" dx="5" dy="5" result="b" x="0" y="0" width="20" height="20"/>
                  <feTile in="b"/></filter>
                <filter id="linear" x="0" y="0" width="1" height="1">
                  <feFlood flood-color="#808080"/></filter>
                <filter id="srgb" x="0" y="0" width="1" height="1" color-interpolation-filters="sRGB">
                  <feFlood flood-color="#808080"/></filter>
              </defs>
              <rect x="4" y="4" width="50" height="50" fill="black" filter="url(#tile)"/>
              <rect x="60" y="4" width="16" height="30" fill="black" filter="url(#linear)"/>
              <rect x="80" y="4" width="16" height="30" fill="black" filter="url(#srgb)"/>
            </svg>
            """;

    private static final String PARSED = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <defs>
                <symbol id="star" viewBox="0 0 10 10">
                  <polygon points="5,0 6.2,3.8 10,3.8 7,6.2 8,10 5,7.8 2,10 3,6.2 0,3.8 3.8,3.8" fill="gold"/>
                </symbol>
              </defs>
              <use href="#star" x="5" y="5" width="40" height="40"/>
              <use href="#star" x="50" y="25" width="45" height="45"/>
              <rect x="30" y="75" width="60" height="16" fill="#44AAFF" transform="skewX(-20)"/>
            </svg>
            """;

    private static SvgElement foreign() {
        SvgElement svg = new SvgElement().viewBox(0, 0, 100, 100);
        svg.append(cls(SvgShape.rect(5, 5, 90, 90), "stroked"));
        SvgForeignObject object = new SvgForeignObject().at(12, 20, 76, 60);
        svg.append(object);
        svg.element(object).append(new Button("A real button"));
        return svg;
    }

    private static SvgShape cls(SvgShape shape, String name) {
        shape.addClass(name);
        return shape;
    }

    private static SvgElement shapes(SvgShape... shapes) {
        SvgElement svg = new SvgElement().viewBox(0, 0, 100, 100);
        for (SvgShape shape : shapes) svg.append(shape);
        return svg;
    }

    private static SvgElement group() {
        SvgElement svg = new SvgElement().viewBox(0, 0, 100, 100);
        SvgGroup group = new SvgGroup();
        group.addClass("soft");
        group.append(SvgShape.circle(38, 50, 26));
        group.append(SvgShape.circle(62, 50, 26));
        svg.append(group);
        return svg;
    }

    private static UIElement cell(String title, UIElement picture) {
        UIElement cell = new UIElement().addClass("cell");
        cell.append(new UIText(title));
        cell.append(picture);
        return cell;
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        long n = frame.getFrameNumber();
        if (SECOND) {
            if (n == 75) ctx.getArtifactService().requestCapture("svg2-a");
            if (n == 105) ctx.getArtifactService().requestCapture("svg2-b");
            if (n == 135) ctx.getArtifactService().requestCapture("svg2-c");
            if (n == 145 && Boolean.getBoolean("crystalgui.harness.svg.exit")) finish();
            return;
        }
        if (n == 75) ctx.getArtifactService().requestCapture("svg");
        if (n == 85 && Boolean.getBoolean("crystalgui.harness.svg.exit")) finish();
    }
}
