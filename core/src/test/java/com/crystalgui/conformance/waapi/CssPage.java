package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.crystalgui.style.animation.AnimationEvent;
import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.style.sheet.DeclarationParser;
import com.crystalgui.style.sheet.ElementDeclarations;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

/**
 * A page of {@code css-animations} or {@code css-transitions}: {@link WaapiPage}, with the page's stylesheet and the
 * {@code element.style} its script writes.
 *
 * <pre>{@code
 * css("@keyframes anim { to { margin-left: 100px } }", () -> {
 *     UIElement div = addDiv("animation", "anim 100s");
 *     div.getAnimations().get(0).pause();
 *     style(div, "animation", "");      // element.style.animation = ''
 * });
 * }</pre>
 */
abstract class CssPage extends WaapiPage {

    private final String css;
    /** The page's own stylesheet, to edit as {@code document.styleSheets[0]}. */
    StyleSheet sheet;
    private final Map<UIElement, List<AnimationEvent>> events = new IdentityHashMap<>();

    CssPage(String path, String css) {
        super(path);
        this.css = css;
    }

    final void css(String name, Body body) {
        test(name, () -> {
            events.clear();
            sheet = StyleSheet.parse(css);
            document.styles().addStylesheet(sheet);
            body.run();
        });
    }

    /** {@code addDiv(t)}, then {@code element.style[property] = value} for each pair; its events are kept. */
    final UIElement addDiv(String... declarations) {
        return addTo(null, declarations);
    }

    final UIElement addTo(UIElement parent, String... declarations) {
        UIElement div = new UIElement();
        List<AnimationEvent> heard = new ArrayList<>();
        events.put(div, heard);
        div.onAnimation.connect(heard::add);
        if (parent == null) document.append(div);
        else parent.append(div);
        for (int i = 0; i < declarations.length; i += 2) style(div, declarations[i], declarations[i + 1]);
        return div;
    }

    /** {@code element.style[property] = value}; {@code ""} takes it off. */
    final void style(UIElement element, String property, String value) {
        if (property.startsWith("--")) {
            element.setVariable(property, value.isEmpty() ? null : value);
            return;
        }
        // Taken off, it is its initial value again, nothing else setting these
        ElementDeclarations.inline(element,
                DeclarationParser.parseBlock(property + ": " + (value.isEmpty() ? "initial" : value)));
    }

    /** {@code getComputedStyle(element)[property]} read by a script, which styles and samples first. */
    final String styleOf(UIElement element, String property) {
        frame(0);
        return computed(element, property);
    }

    /** {@code watcher.wait_for(names)}: within two frames, exactly these have arrived. */
    final void waitFor(UIElement element, AnimationPhase... phases) {
        frame(16);
        frame(16);
        List<AnimationEvent> heard = events.get(element);
        assertTrue("heard " + heard, heard.size() >= phases.length);
        for (int i = 0; i < phases.length; i++) {
            assertTrue("heard " + heard, heard.get(0).phase() == phases[i]);
            heard.remove(0);
        }
    }

    /**
     * Two frames on, everything heard on {@code element} since the last call, and no more: each a phase's name and the
     * active time it happened at in seconds, as {@code "START 0"}.
     */
    final void events(UIElement element, String... expected) {
        frame(16);
        frame(16);
        List<AnimationEvent> heard = events.get(element);
        List<String> said = new ArrayList<>();
        for (AnimationEvent each : heard) said.add(each.phase() + " " + Math.round(each.elapsedTime()) / 1000.0);
        heard.clear();
        List<String> wanted = new ArrayList<>();
        for (String each : expected) {
            String[] part = each.split(" ");
            wanted.add(part[0] + " " + Math.round(Double.parseDouble(part[1]) * 1000) / 1000.0);
        }
        assertEquals(wanted, said);
    }

    final List<AnimationEvent> heard(UIElement element) {
        return events.get(element);
    }

    /** The transition events {@code element} says from here on, each as {@code "END left 100"}, the time in seconds. */
    static List<String> transitions(UIElement element) {
        List<String> said = new ArrayList<>();
        element.onTransition.connect(event -> {
            double seconds = Math.round(event.elapsedTime()) / 1000.0;
            said.add(event.phase() + " " + event.property() + " "
                    + (seconds == (long) seconds ? String.valueOf((long) seconds) : String.valueOf(seconds))
                    + (event.pseudoElement() == null ? "" : " " + event.pseudoElement()));
        });
        return said;
    }
}
