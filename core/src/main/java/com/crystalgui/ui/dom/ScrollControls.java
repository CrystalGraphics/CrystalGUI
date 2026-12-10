package com.crystalgui.ui.dom;

import com.crystalgui.style.HighlightStyle;
import com.crystalgui.style.PseudoClasses;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.scroll.ScrollMarkerGroup;
import com.crystalgui.style.property.visual.scroll.ScrollTargetGroup;
import com.crystalgui.style.property.visual.text.GeneratedContent;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.box.ScrollSnap;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgui.ui.event.KeyboardEvent;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.input.FocusPolicy;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The carousel controls of CSS Overflow 5 on one element: its {@code ::scroll-marker-group}, its
 * {@code ::scroll-button()}s, and the links of a {@code scroll-target-group}.
 *
 * <p>Made while the element's style asks for any of them, and brought up to date once a frame from the last layout.
 * The group and the buttons are generated elements laid out as the element's siblings, which is why the box tree asks
 * for {@link #before} and {@link #after}.</p>
 */
public final class ScrollControls {

    public static final String MARKER = "::scroll-marker";
    public static final String GROUP = "::scroll-marker-group";
    private static final String[] BUTTONS = {"up", "left", "right", "down"};
    /** How much of the view one press of a button scrolls, as browsers do. */
    private static final float PAGE = 0.85f;

    private final UIElement owner;
    private @Nullable UIElement group;
    private final UIElement[] buttons = new UIElement[BUTTONS.length];
    private final List<UIElement> before = new ArrayList<>(), after = new ArrayList<>();

    /** The markers in order, and what each one scrolls to. */
    private final List<UIElement> markers = new ArrayList<>(), targets = new ArrayList<>();
    private final List<UIElement> found = new ArrayList<>();

    /** The marker last pressed, which stays current while the scroll is still where pressing it sent it. */
    private @Nullable UIElement pressed;
    private float pressedLeft, pressedTop;
    private boolean running = true;
    /** Whether the content runs further across than down. */
    private boolean across;

    private ScrollControls(UIElement owner) {
        this.owner = owner;
    }

    /** Makes, changes or drops {@code owner}'s controls as its style now says. */
    static @Nullable ScrollControls update(UIElement owner, @Nullable ScrollControls had) {
        if (owner.document() == null || owner.generatedName() != null) return had;
        boolean grouped = owner.isScrollContainer()
                && owner.computedStyle().get(StylePropertyRegistry.SCROLL_MARKER_GROUP).generates();
        boolean linked = owner.computedStyle().get(StylePropertyRegistry.SCROLL_TARGET_GROUP) == ScrollTargetGroup.AUTO;
        boolean buttoned = false;
        if (owner.isScrollContainer()) {
            for (String direction : BUTTONS) buttoned |= buttonContent(owner, direction) != null;
        }
        if (!grouped && !linked && !buttoned) {
            if (had != null) had.drop();
            return null;
        }
        ScrollControls controls = had;
        if (controls == null) {
            controls = new ScrollControls(owner);
            // Again on every attach: a detach drops the frame hook
            owner.onConnected(controls::watch);
        }
        controls.arrange();
        return controls;
    }

    /** What is laid out just before the element. */
    public List<UIElement> before() {
        return before;
    }

    /** What is laid out just after it. */
    public List<UIElement> after() {
        return after;
    }

    private void watch() {
        if (running) owner.document().animation().every(owner, delta -> frame());
    }

    private boolean frame() {
        if (!running) return false;
        Box box = owner.box();
        if (box == null) return true;
        collect();
        boolean runs = box.maxScrollLeft() > box.maxScrollTop();
        if (runs != across) {
            across = runs;
            arrange();
        }
        for (int i = 0; i < BUTTONS.length; i++) {
            if (buttons[i] == null) continue;
            buttons[i].set(Attribute.ENABLED, canScroll(box, BUTTONS[i]));
            buttons[i].setPagesAlong(across ? i == 1 || i == 2 : i == 0 || i == 3);
        }
        mark();
        return true;
    }

    private void drop() {
        running = false;
        for (UIElement marker : markers) release(marker);
        markers.clear();
        targets.clear();
        for (int i = 0; i < buttons.length; i++) {
            if (buttons[i] != null) owner.removeControl(buttons[i]);
            buttons[i] = null;
        }
        if (group != null) owner.removeControl(group);
        group = null;
        before.clear();
        after.clear();
        owner.structureChanged();
    }

    private void arrange() {
        ScrollMarkerGroup wanted = owner.computedStyle().get(StylePropertyRegistry.SCROLL_MARKER_GROUP);
        boolean grouped = owner.isScrollContainer() && wanted.generates();
        List<UIElement> wasBefore = new ArrayList<>(before), wasAfter = new ArrayList<>(after);
        if (grouped && group == null) {
            group = new UIElement();
            owner.addControl(group, GROUP);
        } else if (!grouped && group != null) {
            for (UIElement marker : markers) release(marker);
            markers.clear();
            targets.clear();
            owner.removeControl(group);
            group = null;
        }
        before.clear();
        after.clear();
        if (group != null) (wanted.before() ? before : after).add(group);
        for (int i = 0; i < BUTTONS.length; i++) {
            String content = owner.isScrollContainer() ? buttonContent(owner, BUTTONS[i]) : null;
            if (content == null) {
                if (buttons[i] != null) owner.removeControl(buttons[i]);
                buttons[i] = null;
                continue;
            }
            if (buttons[i] == null) buttons[i] = button(BUTTONS[i]);
            if (buttons[i] == null) continue;
            ((GeneratedBox) buttons[i]).generate(content);
            before.add(buttons[i]);
        }
        if (!before.equals(wasBefore) || !after.equals(wasAfter)) owner.structureChanged();
    }

    private @Nullable UIElement button(String direction) {
        UIElement button = GeneratedBox.create(false);
        if (button == null) return null;
        owner.addControl(button, "::scroll-button(" + direction + ")");
        button.setFocusPolicy(FocusPolicy.CLICK);
        onPress(button, () -> {
            Box box = owner.box();
            if (box == null || !button.isEnabled()) return;
            float x = direction.equals("left") ? -1f : direction.equals("right") ? 1f : 0f;
            float y = direction.equals("up") ? -1f : direction.equals("down") ? 1f : 0f;
            owner.scrollBy(x * box.clientWidth() * PAGE, y * box.clientHeight() * PAGE);
        });
        return button;
    }

    private static @Nullable String buttonContent(UIElement owner, String direction) {
        for (String name : new String[] {"::scroll-button(" + direction + ")", "::scroll-button(*)"}) {
            String content = content(owner, name);
            if (content != null) return content;
        }
        // `prev` and `next` are the ways along the axis the content runs further
        Box box = owner.box();
        boolean across = box != null && box.maxScrollLeft() > box.maxScrollTop();
        if (direction.equals(across ? "left" : "up")) return content(owner, "::scroll-button(prev)");
        if (direction.equals(across ? "right" : "down")) return content(owner, "::scroll-button(next)");
        return null;
    }

    private static @Nullable String content(UIElement element, String pseudo) {
        if (element.document() == null) return null;
        HighlightStyle style = element.document().styles().highlightStyle(element, pseudo);
        if (style.isEmpty()) return null;
        GeneratedContent content = style.get(StylePropertyRegistry.CONTENT, GeneratedContent.NONE);
        if (content.picture() != null) return content.picture();
        if (!content.counts()) return content.text(element::attributeText);
        // The counter walk's answer, empty until it has been round
        return element.countedMarker == null ? "" : element.countedMarker;
    }

    private boolean canScroll(Box box, String direction) {
        float left = owner.scrollState().aimLeft(), top = owner.scrollState().aimTop();
        return switch (direction) {
            case "left" -> left > 0.5f;
            case "up" -> top > 0.5f;
            case "right" -> left < box.maxScrollLeft() - 0.5f;
            default -> top < box.maxScrollTop() - 0.5f;
        };
    }

    // ── Markers ─────────────────────────────────────────────────────────────────

    /** Brings the markers up to the content: the group's own, or the links of a target group. */
    private void collect() {
        found.clear();
        if (group != null) {
            gather(owner);
            List<UIElement> next = new ArrayList<>(found.size());
            for (UIElement item : found) next.add(markerFor(item));
            if (!next.equals(markers)) {
                for (UIElement marker : markers) {
                    if (!next.contains(marker)) release(marker);
                }
                for (int i = 0; i < next.size(); i++) group.insertAt(i, next.get(i));
                markers.clear();
                markers.addAll(next);
                targets.clear();
                targets.addAll(found);
            }
            for (int i = 0; i < markers.size(); i++) {
                String content = content(targets.get(i), MARKER);
                if (content != null) ((GeneratedBox) markers.get(i)).generate(content);
            }
        } else if (owner.computedStyle().get(StylePropertyRegistry.SCROLL_TARGET_GROUP) == ScrollTargetGroup.AUTO) {
            markers.clear();
            targets.clear();
            for (UIElement link : owner.composedSubtree()) {
                String href = link == owner ? "" : link.get(Attribute.HREF);
                if (!href.startsWith("#")) continue;
                UIElement target = owner.document().getElementById(href.substring(1));
                if (target == null) continue;
                if (link.followsLink()) {
                    if (!link.focusPolicy().isFocusable()) link.setFocusPolicy(FocusPolicy.CLICK);
                    onPress(link, () -> reveal(link, target));
                }
                markers.add(link);
                targets.add(target);
            }
        }
    }

    private void gather(UIElement in) {
        for (UIElement child : in.composedChildren()) {
            if (child.generatedName() != null) continue;
            if (content(child, MARKER) != null) found.add(child);
            // A carousel inside keeps its own
            if (!child.computedStyle().get(StylePropertyRegistry.SCROLL_MARKER_GROUP).generates()) gather(child);
        }
    }

    private UIElement markerFor(UIElement item) {
        UIElement marker = item.scrollMarker;
        if (marker == null || marker.parent() != group) {
            marker = GeneratedBox.create(false);
            marker.generatedOrigin = item;
            marker.pseudoName = MARKER;
            marker.setFocusPolicy(FocusPolicy.CLICK);
            item.scrollMarker = marker;
            UIElement made = marker;
            onPress(marker, () -> reveal(made, item));
            onArrow(made);
        }
        return marker;
    }

    private void release(UIElement marker) {
        if (marker.generatedOrigin == null) {
            marker.setTarget(null);
            return;
        }
        marker.generatedOrigin.scrollMarker = null;
        if (group != null && marker.parent() == group) group.remove(marker);
    }

    private void reveal(UIElement marker, UIElement target) {
        Box box = target.box();
        if (box == null) return;
        Box scroller = box.host();
        while (scroller != null && !scroller.isScrollContainer()) scroller = scroller.host();
        if (scroller == null) return;
        float[] to = ScrollSnap.offsetOf(scroller, box);
        scroller.node().scrollTo(to[0], to[1]);
        pressed = marker;
        pressedLeft = scroller.node().scrollState().aimLeft();
        pressedTop = scroller.node().scrollState().aimTop();
    }

    /** Which marker is current: the one pressed, or the last whose target the scroll has reached. */
    private void mark() {
        int current = -1;
        for (int i = 0; i < markers.size(); i++) {
            Box box = targets.get(i).box();
            if (box == null) continue;
            Box scroller = box.host();
            while (scroller != null && !scroller.isScrollContainer()) scroller = scroller.host();
            if (scroller == null) continue;
            UIElement view = scroller.node();
            if (markers.get(i) == pressed && view.scrollState().aimLeft() == pressedLeft
                    && view.scrollState().aimTop() == pressedTop) {
                current = i;
                break;
            }
            float[] to = ScrollSnap.offsetOf(scroller, box);
            if (current < 0 || to[0] <= view.scrollLeft() + 1f && to[1] <= view.scrollTop() + 1f) current = i;
        }
        for (int i = 0; i < markers.size(); i++) {
            UIElement marker = markers.get(i);
            marker.setTarget(i == current ? PseudoClasses.TARGET_CURRENT
                    : i < current ? PseudoClasses.TARGET_BEFORE : PseudoClasses.TARGET_AFTER);
            // A group is one tab stop, at its current marker; the arrows reach the rest
            if (group != null) marker.setFocusPolicy(i == current ? FocusPolicy.CLICK : FocusPolicy.CLICK_NOT_TABBABLE);
        }
    }

    /** Arrows, Home and End move through the group, each scrolling to what it lands on. */
    private void onArrow(UIElement marker) {
        marker.events.getGroup(KeyboardEvent.Down.class).attachListener((el, event) -> {
            int at = markers.indexOf(marker), count = markers.size();
            if (at < 0 || event.getModifiers() != 0) return;
            int next = switch (event.getKeyCode()) {
                case CgKeyCodes.KEY_LEFT, CgKeyCodes.KEY_UP -> (at + count - 1) % count;
                case CgKeyCodes.KEY_RIGHT, CgKeyCodes.KEY_DOWN -> (at + 1) % count;
                case CgKeyCodes.KEY_HOME -> 0;
                case CgKeyCodes.KEY_END -> count - 1;
                default -> -1;
            };
            if (next < 0) return;
            UIElement to = markers.get(next);
            reveal(to, targets.get(next));
            mark();
            owner.document().focus().requestFocus(to);
            event.preventDefault();
            event.stopPropagation();
        }, false, false);
    }

    private static void onPress(UIElement element, Runnable action) {
        element.events.getGroup(MouseEvent.Up.class).attachListener((el, event) -> {
            if (event.isWasPressTarget() && event.getButtonId() == 0) action.run();
        }, false, true);
    }
}
