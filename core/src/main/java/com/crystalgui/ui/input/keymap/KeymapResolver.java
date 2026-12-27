package com.crystalgui.ui.input.keymap;

import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.signal.Signal;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Matches a keystroke against the keymaps along the focus path, and holds pending-chord state.
 *
 * <h3>Innermost first</h3>
 * <p>The walk goes from the focused element outward to the root, and the <b>first</b> scope with a match
 * wins. That is the same order events bubble, and it is the right answer for the conflict that actually
 * occurs: a text field's {@code Mod+A} must beat the window's {@code Mod+A} without either knowing the
 * other exists.</p>
 *
 * <h3>Where this runs</h3>
 * <p>After {@code KeyboardEvent.Down} has finished bubbling and was not {@code preventDefault()}ed —
 * exactly how a browser applies its own shortcuts, with page handlers getting first refusal. Resolving
 * ahead of dispatch would let an application-wide binding steal a keystroke from a control that wanted
 * it, with no way for the control to object.</p>
 */
public final class KeymapResolver {

    /**
     * How long a half-entered chord waits for its next stroke.
     *
     * <p>A value, not a constant of nature: VS Code waits indefinitely, Emacs waits indefinitely, Blender
     * has no sequences. Indefinite is hostile here — a stray {@code Mod+K} would silently swallow the
     * next keystroke minutes later with nothing on screen to explain it. Five seconds is long enough to
     * think and short enough that a forgotten prefix expires before it can surprise anybody.</p>
     */
    private static final long CHORD_TIMEOUT_MILLIS = 5_000L;

    private final Commands commands;

    /** Strokes accepted so far toward a longer chord. Empty whenever nothing is pending. */
    private final List<KeyStroke> pending = new ArrayList<>();
    private long pendingSinceMillis;

    /**
     * Fires whenever the pending prefix changes — with the prefix, or null when it clears.
     *
     * <p>Exists because a chord with no feedback is indistinguishable from a dead keyboard. VS Code puts
     * "(Ctrl+K) was pressed, waiting for second key" in its status bar, and anything less leaves the user
     * unable to tell that the application is waiting for them.</p>
     */
    public final Signal.Value<KeyChord> onPendingChanged = new Signal.Value<>();

    public KeymapResolver(Commands commands) {
        this.commands = commands;
    }

    /** The prefix entered so far, or null when nothing is pending. */
    @Nullable
    public KeyChord pending() {
        return pending.isEmpty() ? null : new KeyChord(pending);
    }

    /**
     * Abandons any half-entered chord.
     *
     * <p>Must be called on focus changes as well as on a non-matching key: a prefix entered in one panel
     * has no business completing in another, and the surviving state would fire the wrong command in the
     * wrong scope.</p>
     */
    public void cancelPending() {
        if (pending.isEmpty()) return;
        pending.clear();
        onPendingChanged.emit(null);
    }

    /**
     * @return true if a binding matched — either firing a command or accepting a chord prefix — in which
     *         case the caller must treat the key as consumed and not fall through to Tab traversal or
     *         Space/Enter activation.
     */
    /**
     * Whether a stroke is safe to fire while a text control has focus.
     *
     * <p>The guard exists so an application binding cannot steal a keystroke somebody is typing. Two
     * things make a stroke unable to type: a real modifier (Ctrl/Alt/Super -- <b>not</b> Shift, which just
     * makes a capital), or a key that produces no character at all.</p>
     *
     * <p>The second half was missing, and it is not an edge case: it meant <b>no {@code Shift+F<n>}
     * binding could fire while an editor had focus</b>, which is the only place anybody presses one.
     * IntelliJ runs on Shift+F10 from inside the editor; ours resolved to nothing and read as a dead key
     * -- the search went to a harness debug binding twice before landing here.</p>
     *
     * <p>Function keys are the whole of the gap in practice: the other non-typing keys (arrows, Home,
     * Enter, Escape) are consumed by the focused control before the keymap is ever asked.</p>
     */
    private static boolean escapesTypingGuard(KeyStroke stroke) {
        return stroke.hasNonShiftModifier() || stroke.isFunctionKey();
    }

    public boolean resolve(@Nullable KeymapScope focused, KeyStroke stroke, KeyEventType type,
                           long nowMillis) {
        return resolve(focused, stroke, type, nowMillis, false);
    }

    /**
     * @param repeat the platform's auto-repeat flag. Only a command that asked to runs again — see {@link Command#repeats}.
     */
    public boolean resolve(@Nullable KeymapScope focused, KeyStroke stroke, KeyEventType type,
                           long nowMillis, boolean repeat) {
        if (focused == null) return false;

        // A bare modifier press is not a stroke. Ctrl going down is a real key event whose key IS Ctrl,
        // and it can never match a binding — but before this guard it fell all the way through and
        // cancelled any pending chord, so `Mod+K` then `Mod+S` only completed while Ctrl was held
        // without interruption. Release and re-press Ctrl between the two and the prefix was gone.
        //
        // Returning the pending state rather than plain false keeps the key marked as consumed while a
        // chord is in flight, so Tab traversal does not get a look at it mid-chord.
        if (stroke.isBareModifier()) return !pending.isEmpty();

        // Auto-repeat only reaches a command that asked for it, and this is not merely a preference.
        //
        // Holding Mod+K made every repeat try to extend the chord with a SECOND Mod+K. Nothing starts
        // with `Mod+K Mod+K`, so each repeat cancelled the prefix and the next one re-armed it — the
        // pending line visibly flickered between "waiting" and idle many times a second, and the chord
        // could only be completed by holding the first stroke down.
        //
        // Ignoring repeats is also the right default independently: a shortcut is an event, not a state.
        // Nobody wants Mod+S to fire thirty times because they leaned on the key.
        if (repeat) {
            if (!pending.isEmpty()) return true;
            KeyBinding held = type == KeyEventType.PRESS ? heldBinding(focused, stroke) : null;
            Command command = held == null ? null : commands.get(held.getCommandId());
            return command != null && command.isRepeating() && fire(held, focused);
        }

        // A RELEASE never touches chord state. It cannot start a chord, cannot continue one, and — the
        // bug this guard exists for — must not CANCEL one: letting go of Mod+K used to wipe the prefix
        // via the fall-through at the bottom of this method, so the only way to complete `Mod+K Mod+S`
        // was to keep the first stroke held down. Chords are sequences of presses, everywhere that has
        // them.
        if (type == KeyEventType.RELEASE) {
            return resolveRelease(focused, stroke);
        }

        if (!pending.isEmpty() && nowMillis - pendingSinceMillis > CHORD_TIMEOUT_MILLIS) {
            cancelPending();
        }

        List<KeyStroke> attempt = new ArrayList<>(pending);
        attempt.add(stroke);

        if (TRACE) trace(focused, stroke, focused.consumesTextInput());

        int found = match(focused, attempt, true);
        if (found == FIRED) {
            cancelPending();
            return true;
        }
        if (found == PREFIX) {
            pending.clear();
            pending.addAll(attempt);
            pendingSinceMillis = nowMillis;
            onPendingChanged.emit(new KeyChord(pending));
            return true;
        }
        // Nothing matched. Any pending prefix is now dead — the user typed something that no chord
        // continues, and silently keeping it would swallow their next keystroke too.
        cancelPending();
        return false;
    }

    /**
     * The presses that {@link #resolve} would consume from {@code focused} now, without firing anything: every
     * stroke that continues a bound chord whose command is enabled, or that extends one still in the running.
     *
     * <pre>{@code
     * Set<KeyStroke> ours = resolver.claimedStrokes(focusedElement);   // what the host must not act on
     * }</pre>
     */
    public Set<KeyStroke> claimedStrokes(@Nullable KeymapScope focused) {
        Set<KeyStroke> out = new HashSet<>();
        if (focused == null) return out;
        int next = pending.size();
        for (KeymapScope scope = focused; scope != null; scope = scope.commandParent()) {
            Keymap keymap = scope.keymapOrNull();
            if (keymap != null) collectNext(keymap.bindings(), next, out);
        }
        collectNext(commands.declaredBindings().bindings(), next, out);
        out.removeIf(stroke -> {
            List<KeyStroke> attempt = new ArrayList<>(pending);
            attempt.add(stroke);
            return match(focused, attempt, false) == NONE;
        });
        return out;
    }

    private void collectNext(List<KeyBinding> bindings, int next, Set<KeyStroke> out) {
        for (KeyBinding binding : bindings) {
            KeyChord chord = binding.getChord();
            if (binding.getEventType() == KeyEventType.PRESS && chord.length() > next && chord.startsWith(pending)) {
                out.add(chord.at(next));
            }
        }
    }

    private static final int NONE = 0, PREFIX = 1, FIRED = 2;

    /** What {@code stroke} by itself runs from {@code focused}: the one its first press ran, while that is enabled. */
    @Nullable
    private KeyBinding heldBinding(KeymapScope focused, KeyStroke stroke) {
        found = null;
        match(focused, List.of(stroke), false);
        return found;
    }

    /** What {@link #match} last answered {@link #FIRED} for. */
    @Nullable
    private KeyBinding found;

    /**
     * The one walk both {@link #resolve} and {@link #claimedStrokes} take: scopes innermost first, then the
     * declared defaults. With {@code fire} false an enabled full match counts as {@link #FIRED} and nothing runs.
     */
    private int match(KeymapScope focused, List<KeyStroke> attempt, boolean fire) {
        KeyStroke stroke = attempt.get(attempt.size() - 1);
        // Typing guard, evaluated once for the whole walk. Deliberately keyed on the FOCUSED element
        // rather than on each scope: what matters is whether this keystroke is currently being typed
        // into something, not which ancestor happens to own the binding.
        boolean typing = focused.consumesTextInput();
        boolean prefixMatched = false;
        // Which commands some scope has bound EXPLICITLY. A command that anything in the chain has
        // deliberately bound does not also answer to the default it declared for itself -- otherwise
        // remapping is impossible: rebinding undo to Mod+U would leave Mod+Z working as well, and the
        // old chord could never be taken away. VS Code spells the same idea with a "-command" entry.
        Set<String> userBound = new HashSet<>();
        for (KeymapScope scope = focused; scope != null; scope = scope.commandParent()) {
            Keymap keymap = scope.keymapOrNull();
            if (keymap == null) continue;

            for (KeyBinding binding : keymap.bindings()) {
                userBound.add(binding.getCommandId());
            }
            for (KeyBinding binding : keymap.bindings()) {
                if (binding.getEventType() != KeyEventType.PRESS) continue;
                if (!binding.getChord().startsWith(attempt)) continue;
                if (typing && !binding.isAllowedWhileTyping() && !escapesTypingGuard(stroke)) continue;

                if (binding.getChord().length() > attempt.size()) {
                    // A longer chord is still in the running: remember the prefix, but keep scanning in
                    // case some scope has a binding that completes on this very stroke. A complete match
                    // must always beat a partial one, or `Mod+K` alone could never be bound while
                    // `Mod+K Mod+S` exists.
                    prefixMatched = true;
                    continue;
                }
                if (fire ? fire(binding, focused) : applicable(binding, focused)) {
                    found = binding;
                    return FIRED;
                }
                // Bound but disabled. Keep walking: an outer scope may have its own binding for this
                // chord that IS applicable, which is what lets a disabled editor command fall through to
                // an application-wide one.
            }
        }
        if (prefixMatched) return PREFIX;

        // No SCOPE claimed it. Fall back to the defaults commands declared for themselves, which are
        // application-wide by construction -- see Commands.declaredBindings(). Last, so an
        // element-scoped binding always wins and one chord can still mean different things in different
        // widgets.
        for (KeyBinding binding : commands.declaredBindings().bindings()) {
            if (userBound.contains(binding.getCommandId())) continue;
            if (binding.getEventType() != KeyEventType.PRESS) continue;
            if (!binding.getChord().startsWith(attempt)) continue;
            if (typing && !binding.isAllowedWhileTyping() && !escapesTypingGuard(stroke)) continue;
            if (binding.getChord().length() > attempt.size()) {
                prefixMatched = true;
                continue;
            }
            if (fire ? fire(binding, focused) : applicable(binding, focused)) {
                found = binding;
                return FIRED;
            }
        }
        return prefixMatched ? PREFIX : NONE;
    }

    /**
     * Set {@code -Dcrystalgui.keymap.trace=true} to log every keystroke and every binding it was offered.
     *
     * <p>"My shortcut does nothing" has four indistinguishable causes from outside — the key arrived as a
     * different code, no scope in the chain holds the binding, the binding is there but disabled, or the
     * typing guard suppressed it — and no amount of reading the source separates them. This prints all
     * four in one line each.</p>
     */
    private static final boolean TRACE = Boolean.getBoolean("crystalgui.keymap.trace");

    private static void trace(KeymapScope focused, KeyStroke stroke, boolean typing) {
        StringBuilder offered = new StringBuilder();
        for (KeymapScope scope = focused; scope != null; scope = scope.commandParent()) {
            Keymap keymap = scope.keymapOrNull();
            if (keymap == null) continue;
            for (KeyBinding binding : keymap.bindings()) {
                if (offered.length() > 0) offered.append(", ");
                offered.append(scope.getClass().getSimpleName()).append(':').append(binding.getChord())
                        .append("->").append(binding.getCommandId());
            }
        }
        CrystalGuiCore.LOGGER.info("[keymap] stroke={} key={} mods={} focused={} typing={} | visible: {}",
                stroke, stroke.key(), stroke.modifiers(), focused.getClass().getSimpleName(), typing, offered);
    }

    /**
     * Release bindings only — a flat walk with no chord handling at all.
     *
     * <p>Kept separate rather than folded into the main path so that "a release never touches pending
     * state" is a property of the structure instead of a condition somebody has to keep re-checking.</p>
     */
    private boolean resolveRelease(KeymapScope focused, KeyStroke stroke) {
        boolean typing = focused.consumesTextInput();
        for (KeymapScope scope = focused; scope != null; scope = scope.commandParent()) {
            Keymap keymap = scope.keymapOrNull();
            if (keymap == null) continue;
            for (KeyBinding binding : keymap.bindings()) {
                if (binding.getEventType() != KeyEventType.RELEASE) continue;
                // Single strokes only. A multi-stroke release binding would need its own pending state,
                // and nothing has ever wanted one — space-to-pan is the whole use case.
                if (binding.getChord().length() != 1) continue;
                if (!binding.getChord().at(0).equals(stroke)) continue;
                if (typing && !binding.isAllowedWhileTyping() && !escapesTypingGuard(stroke)) continue;
                if (fire(binding, focused)) return true;
            }
        }
        return false;
    }

    private boolean applicable(KeyBinding binding, KeymapScope source) {
        Command command = commands.get(binding.getCommandId());
        return command != null && command.isEnabled(new CommandContext(source, binding.getArgs()));
    }

    private boolean fire(KeyBinding binding, KeymapScope source) {
        Command command = commands.get(binding.getCommandId());
        if (command == null) {
            // Real, because keymaps and registries are edited separately and a sheet can name a command
            // that no longer exists. Warn rather than throw: one stale entry must not take down every
            // other binding on the same keystroke.
            CrystalGuiCore.LOGGER.warn("Binding {} names command '{}', which is not registered",
                    binding.getChord(), binding.getCommandId());
            return false;
        }
        return command.execute(new CommandContext(source, binding.getArgs()));
    }
}
