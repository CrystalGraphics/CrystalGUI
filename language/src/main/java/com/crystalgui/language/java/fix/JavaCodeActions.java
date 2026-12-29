package com.crystalgui.language.java.fix;

import com.crystalgui.text.lang.ProjectSources;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgui.core.trace.UiTrace;
import com.crystalgui.language.engine.bridge.Analysis;
import com.crystalgui.language.java.classpath.TypeIndex;
import com.crystalgui.text.lang.CodeAction;
import com.crystalgui.text.lang.CodeActionProvider;
import com.crystalgui.text.lang.Versioned;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The engine's half of {@link CodeActionProvider} — everything Java can offer about a problem.
 *
 * <p>A supplier rather than the analysis itself, for the reason {@code JavaCompletionProvider} already
 * records: {@code current} is swapped on every compile, so a provider holding an instance would answer
 * from whichever analysis existed when it was built and go silently stale after the first edit.</p>
 *
 * <h3>Answered from the analysis's version, not the buffer's</h3>
 *
 * <p>The request carries the version its offsets address; the answer carries the version the fixes were
 * <em>built</em> against, which is the analysis's and may lag it. Those are deliberately allowed to
 * differ: the caller compares them and drops the answer, rather than this having to decide what a fix for
 * a document nobody is looking at any more is worth. It is the same arrangement
 * {@code onDiagnostics} uses, and the reason {@link CodeAction#isApplicableTo} exists.</p>
 *
 * <p>Synchronous despite the callback shape, because the analysis is already in hand — there is nothing to
 * wait for. The callback is the contract rather than the mechanism, and keeping it means a future band
 * that has to cross a thread does not change this interface.</p>
 */
public final class JavaCodeActions implements CodeActionProvider,
        com.crystalgui.language.engine.bridge.CodeActionContext {

    private final Supplier<Analysis> analysis;

    /**
     * The classpath index, for the one fix that needs to know what is out there.
     *
     * <p>Held on this side of the bridge rather than passed across it. The syntax tree knows which name
     * failed to resolve and where an import may legally go; only an index of the classpath can say what
     * that name could be, and it is shared between every document on the same classpath — so it belongs
     * with the services rather than with a parse that is thrown away on the next keystroke.</p>
     */
    private final TypeIndex types;
    private final ProjectSources project;

    public JavaCodeActions(Supplier<Analysis> analysis, TypeIndex types, ProjectSources project) {
        this.analysis = analysis;
        this.types = types;
        this.project = project;
    }

    /**
     * Every qualified name that could satisfy {@code simpleName} — an EXACT match, not a prefix one.
     *
     * <p>{@code TypeIndex.matching} is completion's query and is deliberately generous: it takes a prefix
     * and then falls back to a scattered match, which is right when someone is typing and wrong here.
     * Importing {@code Listener} because the unresolved name was {@code List} would be a fix that
     * compiles and is not what anyone asked for.</p>
     */
    @Override
    public List<String> importCandidates(String simpleName) {
        if (types == null || simpleName == null || simpleName.isEmpty()) return List.of();
        List<String> found = new ArrayList<>();
        for (TypeIndex.Entry entry : types.matching(simpleName, project).entries()) {
            if (entry.simpleName().equals(simpleName)) found.add(entry.qualifiedName());
        }
        return found;
    }

    /** The near misses, ranked by the index — the "did you mean" half of the same split. */
    @Override
    public List<String> similarTypeNames(String simpleName) {
        return types == null ? List.of() : types.similar(simpleName, project);
    }

    @Override
    public void actionsAt(Request request, Consumer<Versioned<List<CodeAction>>> answer) {
        Analysis current = analysis.get();
        if (current == null) {
            answer.accept(Versioned.of(request.version(), List.of()));
            return;
        }
        // ON THE CALLING THREAD, which for the gutter bulb is a PAINT. Measured at 24.8ms for the first
        // ask against a freshly opened 1,980-line unit and ~200us for every ask after it, which is the
        // signature of forcing work the analysis had left lazy rather than of the catalog itself.
        long timed = CgTrace.stamp(UiTrace.FLOW);
        List<CodeAction> found = current.codeActionsIn(request.from(), request.to(), this);
        CgTrace.spanDone(UiTrace.FLOW, "java.codeActionsIn " + request.from() + ".." + request.to()
                + " -> " + found.size(), timed);
        answer.accept(Versioned.of(current.version(), found));
    }
}
