package com.crystalgui.app.frameprofiler;

import com.crystalgraphics.easing.CgCubicBezier;
import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.app.AppWindow;
import com.crystalgui.desktop.app.AppWindows;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.style.Styleable;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationEffect;
import com.crystalgui.style.animation.GroupEffect;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.SequenceEffect;
import com.crystalgui.style.transition.CssTimingFunction;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.text.UIText;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Every animation running in one document, after Chrome DevTools' Animations panel: what made each one (a CSS
 * animation, a transition, Java), where it is, scrubbing, and that document's pause and slow motion.
 *
 * <pre>{@code
 * AnimationsTab tab = new AnimationsTab();
 * tabs.addTab("Animations").content().append(tab);   // it follows by itself while it shows
 * }</pre>
 *
 * <p>Its targets are the documents it can reach: on a desktop, the shell's and each running application's (each
 * application runs in a document of its own); elsewhere, its own. Each target is read on its own thread, as a
 * snapshot of plain values, and every scrub, pause and speed is posted to that thread.</p>
 *
 * <ul>
 *   <li>Dragging a row's slider pauses that animation where it is dropped; <b>Play</b> on the row resumes it.</li>
 *   <li>Pause and the speeds act on the target document's time, as DevTools' act on the page.</li>
 *   <li>When it inspects its own document, its own window's animations are left out.</li>
 *   <li>A transition that interrupted another shows the speeds it carried; a spring shows its bounce.</li>
 * </ul>
 */
public class AnimationsTab extends UIElement {

    public static final Name NAME = Name.of("animationstab");

    public static final String TOOLBAR_CLASS = "animation-toolbar";
    public static final String TARGETS_CLASS = "animation-targets";
    public static final String CHOSEN_STATE = "chosen";
    public static final String COUNT_CLASS = "animation-count";
    public static final String ROW_CLASS = "animation-row";
    public static final String HEAD_CLASS = "animation-head";
    public static final String NAME_CLASS = "animation-name";
    public static final String META_CLASS = "animation-meta";
    public static final String CARRY_CLASS = "animation-carried";
    public static final String EMPTY_CLASS = "animations-empty";

    /** DevTools' three speeds. */
    private static final double[] SPEEDS = {1, 0.25, 0.1};
    /** How often it reads its target again, in seconds of the host's time. */
    private static final float EVERY = 0.1f;

    /** A document it can inspect, and what to call it. */
    public record Target(String label, UIDocument document) {
    }

    /** What one animation is, read on its document's thread. */
    record Entry(Animation key, String title, String details, String carries, double progress, double end,
                 boolean paused) {
    }

    /** A target's animations and time, read on its thread. */
    record Snapshot(UIDocument document, List<Entry> entries, boolean paused, double rate) {
    }

    private final UIElement targetBar = new UIElement().addClass(TARGETS_CLASS);
    private final Button pause = new Button("Pause all");
    private final List<Button> speeds = new ArrayList<>();
    private final UIText count = new UIText("");
    private final ScrollerView list = new ScrollerView();
    private final UIText empty = new UIText("Nothing is animating.");
    private final Map<Animation, Row> rows = new IdentityHashMap<>();
    private final Map<UIElement, Row> byElement = new IdentityHashMap<>();
    private List<Target> targets = List.of();
    @Nullable
    private UIDocument chosen;
    private float since = EVERY;
    /** The target a read is in flight from; dropped with it if it closes, so a closed app cannot wedge the tab. */
    @Nullable
    private UIDocument readingFrom;

    public AnimationsTab() {
        super(NAME);
        UIElement toolbar = new UIElement().addClass(TOOLBAR_CLASS);
        pause.onPressed.connect(this::togglePause);
        toolbar.append(pause);
        for (double speed : SPEEDS) {
            Button button = new Button(Math.round(speed * 100) + "%");
            button.onPressed.connect(() -> setSpeed(speed));
            speeds.add(button);
            toolbar.append(button);
        }
        toolbar.append(count.addClass(COUNT_CLASS));
        append(targetBar, toolbar);
        empty.addClass(EMPTY_CLASS);
        list.append(empty);
        append(list);
        // While it shows: hooks run whatever its document's time does, so a paused document still lists
        whileConnected(() -> document().scheduler().every(this, delta -> {
            since += delta;
            if (box() == null || since < EVERY) return;
            since = 0;
            refresh();
        }));
    }

    /** The documents it can inspect now. */
    public List<Target> targets() {
        return targets;
    }

    /** The document it shows: its own until another is chosen. */
    @Nullable
    public UIDocument chosen() {
        return chosen != null ? chosen : document();
    }

    /** Shows {@code document}'s animations. */
    public void choose(UIDocument document) {
        chosen = document;
        readingFrom = null;
        clearRows();
        refresh();
    }

    /** Pause all / Play all: what a scripted run presses. */
    public Button pauseButton() {
        return pause;
    }

    /** The speed buttons, 100%, 25% and 10%. */
    public List<Button> speedButtons() {
        return List.copyOf(speeds);
    }

    /** The target buttons, in {@link #targets()}'s order. */
    public List<Button> targetButtons() {
        List<Button> out = new ArrayList<>();
        for (UIElement each : targetBar.children()) if (each instanceof Button button) out.add(button);
        return out;
    }

    /** The rows now shown, in the document's order: what a scripted run reads. */
    public List<Row> rows() {
        List<Row> out = new ArrayList<>();
        for (UIElement child : list.children()) {
            Row row = byElement.get(child);
            if (row != null) out.add(row);
        }
        return out;
    }

    /**
     * Reads the targets and the chosen one's animations again: posted to each document's thread, the answers posted
     * back here. On one thread, as in a test, it is done when it returns.
     */
    public void refresh() {
        UIDocument own = document();
        if (own == null) return;
        listTargets(own);
        UIDocument target = chosen();
        if (target == null || readingFrom == target) return;
        UIElement exclude = target == own ? ownWindow() : null;
        readingFrom = target;
        target.execute(() -> {
            Snapshot snapshot = read(target, exclude);
            own.execute(() -> {
                if (readingFrom == target) readingFrom = null;
                show(snapshot);
            });
        });
    }

    private void listTargets(UIDocument own) {
        Desktop desktop = desktopOf();
        UIDocument shell = desktop == null ? null : desktop.home();
        if (shell == null) {
            setTargets(List.of(new Target("This document", own)));
            return;
        }
        shell.execute(() -> {
            List<Target> found = new ArrayList<>();
            found.add(new Target("Desktop", shell));
            for (Application app : desktop.applications().running()) {
                AppWindow main = DesktopApplicationHost.mainOf(app);
                UIDocument document = main == null ? null : main.applicationDocument();
                if (document != null) found.add(new Target(main.title(), document));
            }
            own.execute(() -> setTargets(found));
        });
    }

    @Nullable
    private Desktop desktopOf() {
        AppContext app = AppContext.of(this);
        if (app == null) return null;
        try {
            return AppWindows.of(app).desktop();
        } catch (IllegalStateException noDesktop) {
            // An application no desktop shows: only its own document
            return null;
        }
    }

    private void setTargets(List<Target> found) {
        boolean same = found.size() == targets.size();
        for (int i = 0; same && i < found.size(); i++) {
            same = found.get(i).document() == targets.get(i).document()
                    && found.get(i).label().equals(targets.get(i).label());
        }
        if (!same) {
            targets = List.copyOf(found);
            targetBar.removeAll();
            for (Target target : targets) {
                Button button = new Button(target.label());
                button.onPressed.connect(() -> choose(target.document()));
                targetBar.append(button);
            }
        }
        if (readingFrom != null && targets.stream().noneMatch(each -> each.document() == readingFrom)) readingFrom = null;
        if (chosen != null && targets.stream().noneMatch(each -> each.document() == chosen)) {
            chosen = null;
            clearRows();
        }
        List<Button> buttons = targetButtons();
        UIDocument showing = chosen();
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).setState(CHOSEN_STATE, targets.get(i).document() == showing);
        }
        targetBar.setDisplayed(targets.size() > 1);
    }

    /** On {@code document}'s thread: its animations as plain values. */
    private static Snapshot read(UIDocument document, @Nullable UIElement exclude) {
        List<Entry> entries = new ArrayList<>();
        for (Animation animation : document.getAnimationsWithParts()) {
            if (animation.playState() == Animation.PlayState.IDLE) continue;
            if (exclude != null && animation.target() instanceof UIElement target && inside(target, exclude)) continue;
            entries.add(entry(animation));
        }
        return new Snapshot(document, entries, document.timeline().paused(), document.timeline().playbackRate());
    }

    private static Entry entry(Animation animation) {
        double end = 0;
        // A group's own timing has no length: its children's counts
        double total = animation.effect().computedTiming().endTime();
        boolean endless = Double.isInfinite(total);
        Double progress = animation.overallProgress();
        if (progress != null) {
            if (Double.isFinite(total) && total > 0) end = total;
        }
        double time = animation.currentTime();
        String state = animation.playState().name().toLowerCase(Locale.ROOT);
        String timing = !endless ? String.format(Locale.ROOT, "%.0f / %.0f ms", time, end)
                : String.format(Locale.ROOT, "%.0f ms, no end", time);
        String title = animation.effect() instanceof GroupEffect group
                ? kind(animation) + "  " + label(animation) + ":  " + children(group)
                : kind(animation) + "  " + label(animation) + "  on " + describe(animation.target());
        String details = state + "  ·  " + timing + "  ·  " + curve(animation.easing())
                + (animation.waitingForPresent() ? "  ·  compositor, waiting for its present"
                : animation.onCompositor() ? "  ·  compositor" : "");
        StringBuilder carries = new StringBuilder();
        List<Animation.Carried> carried = animation.carried();
        for (int i = 0; i < carried.size(); i++) {
            Animation.Carried each = carried.get(i);
            carries.append(i == 0 ? "carried: " : ";  ").append(each.from()).append(" → ").append(each.to())
                    .append(String.format(Locale.ROOT, " at %.2f", each.velocity()));
        }
        return new Entry(animation, title, details, carries.toString(), progress == null ? Double.NaN : progress, end,
                animation.playState() == Animation.PlayState.PAUSED);
    }

    private void show(Snapshot snapshot) {
        if (snapshot.document() != chosen()) return;
        pause.setText(snapshot.paused() ? "Play all" : "Pause all");
        for (int i = 0; i < SPEEDS.length; i++) speeds.get(i).setState(CHOSEN_STATE, snapshot.rate() == SPEEDS[i]);
        Map<Animation, Entry> now = new IdentityHashMap<>();
        for (Entry entry : snapshot.entries()) now.put(entry.key(), entry);
        rows.entrySet().removeIf(each -> {
            if (now.containsKey(each.getKey())) return false;
            list.remove(each.getValue().element);
            byElement.remove(each.getValue().element);
            return true;
        });
        List<Entry> entries = snapshot.entries();
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            Row row = rows.computeIfAbsent(entry.key(), key -> {
                Row made = new Row(key, snapshot.document());
                byElement.put(made.element, made);
                return made;
            });
            if (list.indexOf(row.element) != i + 1) list.insertAt(i + 1, row.element);
            row.show(entry);
        }
        empty.setDisplayed(entries.isEmpty());
        count.setText(entries.size() == 1 ? "1 animation" : entries.size() + " animations");
    }

    private void clearRows() {
        for (Row row : rows.values()) list.remove(row.element);
        rows.clear();
        byElement.clear();
    }

    private void togglePause() {
        UIDocument target = chosen();
        if (target == null) return;
        target.execute(() -> {
            if (target.timeline().paused()) target.timeline().play();
            else target.timeline().pause();
        });
        refresh();
    }

    private void setSpeed(double speed) {
        UIDocument target = chosen();
        if (target == null) return;
        target.execute(() -> target.timeline().playbackRate(speed));
        refresh();
    }

    @Nullable
    private UIElement ownWindow() {
        for (UINode at = parent(); at != null; at = at.parent()) {
            if (at instanceof WindowFrame frame) return frame;
        }
        return null;
    }

    private static boolean inside(UIElement element, UIElement container) {
        for (UINode at = element; at != null; at = at.parent()) if (at == container) return true;
        return false;
    }

    private static String kind(Animation animation) {
        return switch (animation.origin()) {
            case CSS_ANIMATION -> "CSS animation";
            case CSS_TRANSITION -> "transition";
            case SCRIPT -> "Java";
        };
    }

    private static String label(Animation animation) {
        if (animation.effect() instanceof GroupEffect group) {
            return (group instanceof SequenceEffect ? "sequence of " : "group of ") + group.children().size();
        }
        if (animation.animationName() != null) return animation.animationName();
        if (animation.transitionProperty() != null) return animation.transitionProperty();
        return animation.id().isEmpty() ? "animate()" : animation.id();
    }

    /** A group's children, in order, nested groups in brackets: the tree in one line. */
    private static String children(GroupEffect group) {
        StringBuilder out = new StringBuilder();
        for (AnimationEffect child : group.children()) {
            if (out.length() > 0) out.append(", ");
            if (child instanceof GroupEffect inner) out.append('[').append(children(inner)).append(']');
            else out.append(describe(((KeyframeEffect) child).target()));
        }
        return out.toString();
    }

    private static String curve(@Nullable CgEasing easing) {
        if (easing == null) return "linear";
        if (easing instanceof CssTimingFunction css) return css.css();
        if (easing instanceof CgCubicBezier bezier) {
            return String.format(Locale.ROOT, "cubic-bezier(%.2f, %.2f, %.2f, %.2f)", bezier.getX1(), bezier.getY1(),
                    bezier.getX2(), bezier.getY2());
        }
        return easing.toString();
    }

    private static String describe(@Nullable Styleable target) {
        if (!(target instanceof UIElement element)) return "nothing";
        StringBuilder out = new StringBuilder(element.name().toString());
        String id = element.getId();
        if (id != null && !id.isEmpty()) out.append('#').append(id);
        for (String each : element.getClasses()) out.append('.').append(each);
        return out.toString();
    }

    /** One animation's row: what it is, where it is, and a slider to scrub it. */
    public static final class Row {

        private final Animation animation;
        private final UIElement element = new UIElement().addClass(ROW_CLASS);
        private final UIText name = new UIText("");
        private final UIText meta = new UIText("");
        private final UIText carried = new UIText("");
        private final Slider scrub = new Slider();
        private final Button play = new Button("Play");
        /** Its whole length in ms, as last read; 0 with no end. */
        private double end;
        /** Set while the row writes the slider itself, so only a person's drag seeks. */
        private boolean writing;
        private boolean dragged;

        Row(Animation animation, UIDocument home) {
            this.animation = animation;
            UIElement head = new UIElement().addClass(HEAD_CLASS);
            head.append(name.addClass(NAME_CLASS), play);
            element.append(head, meta.addClass(META_CLASS), scrub, carried.addClass(CARRY_CLASS));
            scrub.setRange(0, 1);
            scrub.onDragging.connect(on -> dragged = on);
            scrub.onValueChanged.connect(value -> {
                if (writing || end <= 0) return;
                double ms = value * end;
                home.execute(() -> {
                    animation.pause();
                    animation.currentTime(ms);
                });
            });
            play.onPressed.connect(() -> home.execute(animation::play));
        }

        /** The animation it shows: touch it only on its own document's thread. */
        public Animation animation() {
            return animation;
        }

        public UIElement element() {
            return element;
        }

        /** The row's first line: what made it, its name and what it animates. */
        public String title() {
            return name.getText();
        }

        /** Its state, time and curve. */
        public String details() {
            return meta.getText();
        }

        /** The speeds it carried, or empty. */
        public String carries() {
            return carried.getText();
        }

        public Slider slider() {
            return scrub;
        }

        void show(Entry entry) {
            end = entry.end();
            setIfChanged(name, entry.title());
            setIfChanged(meta, entry.details());
            setIfChanged(carried, entry.carries());
            carried.setDisplayed(!entry.carries().isEmpty());
            play.setDisplayed(entry.paused());
            scrub.setDisplayed(end > 0);
            if (!Double.isNaN(entry.progress()) && !dragged) {
                writing = true;
                try {
                    scrub.setValue((float) entry.progress());
                } finally {
                    writing = false;
                }
            }
        }

        private static void setIfChanged(UIText text, String value) {
            if (!value.equals(text.getText())) text.setText(value);
        }
    }
}
