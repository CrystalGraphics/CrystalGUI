package com.crystalgui.language.js.rhino;

import java.util.concurrent.ConcurrentHashMap;
import com.crystalgui.text.lang.ProjectSources;
import com.crystalgui.language.engine.bridge.JsSourceAnalyzer;
import com.crystalgui.language.engine.bridge.LiveScopeSnapshot;
import com.crystalgui.language.engine.bridge.MemberNameMapper;
import com.crystalgui.language.engine.bridge.SourceAnalyzer;
import com.crystalgui.text.diagnostic.Diagnostic;
import com.crystalgui.text.diagnostic.DiagnosticSeverity;
import com.crystalgui.text.diagnostic.DiagnosticTag;
import com.crystalgui.language.engine.bridge.CodeActionContext;
import com.crystalgui.text.lang.CodeAction;
import com.crystalgui.text.lang.SymbolInfo;
import com.crystalgui.text.lang.TypeRef;
import com.crystalgui.text.syntax.SyntaxToken;

import javax.annotation.Nullable;

import org.mozilla.javascript.CompilerEnvirons;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Parser;
import org.mozilla.javascript.ast.AstNode;
import org.mozilla.javascript.ast.AstRoot;
import org.mozilla.javascript.ast.Name;
import org.mozilla.javascript.ast.ErrorCollector;
import org.mozilla.javascript.ast.IfStatement;
import org.mozilla.javascript.ast.KeywordLiteral;
import org.mozilla.javascript.ast.ParseProblem;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import com.crystalgui.language.engine.bridge.Analysis;
import com.crystalgui.language.js.rhino.exec.RhinoGlobals;
import com.crystalgui.language.js.rhino.fix.JsQuickFixes;
import com.crystalgui.language.js.rhino.fix.JsRewrites;
import com.crystalgui.language.js.rhino.resolve.InteropResolver;
import com.crystalgui.language.js.rhino.resolve.LineIndex;
import com.crystalgui.language.js.rhino.resolve.RhinoResolution;

/**
 * Rhino's parser, driven — the JavaScript engine's side of the analysis bridge.
 *
 * <h3>IDE mode, and what each of its four switches buys</h3>
 *
 * <p>{@link CompilerEnvirons#setRecoverFromErrors} plus an {@link ErrorCollector} is what makes this an
 * <em>editor's</em> parser rather than a compiler's: every problem is collected and a tree comes back
 * anyway, where the default throws on the first. {@code setIdeMode} keeps the positions and the
 * structure a tool needs and the compiler discards. {@code setRecordingComments} and
 * {@code setRecordingLocalJsDocComments} attach each doc comment to the declaration it precedes, which
 * is where JavaScript keeps the only type information it has.</p>
 *
 * <p>All four matter because <b>a file is broken most of the time somebody is typing in it</b>. An
 * analyser that answered only for well-formed input would answer exactly when it is not needed — the
 * same argument {@code Resolver} makes about ECJ's binding recovery, and the reason both engines are
 * driven this way.</p>
 *
 * <h3>What is here, and what is not</h3>
 *
 * <p>The parse, the problems ({@link RhinoProblemPolicy}), the scopes ({@link RhinoScopes}), the colours
 * they justify ({@link RhinoSemanticTokens}), the four resolution tiers ({@link RhinoResolution}) and the
 * fix catalog ({@link JsQuickFixes}) — every question {@link com.crystalgui.language.engine.bridge.Analysis}
 * asks, answered from the one parse this holds. What crosses the bridge is the answer; the tree never
 * does.</p>
 */
public final class RhinoSourceAnalyzer implements JsSourceAnalyzer {

    /** Public no-argument, because {@code EngineHost.adapter} instantiates this reflectively. */
    public RhinoSourceAnalyzer() {
    }

    /**
     * The Java engine behind the interop tier, or null when this build has none.
     *
     * <p>One per process, like the analyser itself: the probe cache is keyed by class name and a Java
     * class means the same thing in every open document, so sharing it is what makes the second file to
     * mention {@code java.util.ArrayList} free.</p>
     */
    /**
     * One resolver per project, since each caches what it resolved by class name. The plain one, for no
     * project, stands for whether there is a Java engine at all.
     */
    private final Map<ProjectSources, InteropResolver> interop = new ConcurrentHashMap<>();
    private volatile JavaEngineUse java;

    private record JavaEngineUse(SourceAnalyzer analyzer, List<String> classpath, int releaseLevel) {
    }

    /** Null without a Java engine. */
    private InteropResolver interopFor(ProjectSources project) {
        JavaEngineUse use = java;
        if (use == null) return null;
        return interop.computeIfAbsent(project, each -> {
            InteropResolver opened = new InteropResolver(use.analyzer().inProject(each), use.classpath(),
                    use.releaseLevel(), each);
            opened.restrictTo(allowsClass);
            opened.restrictMembersTo(allowsMember);
            opened.useMemberNames(memberNames);
            return opened;
        });
    }

    /**
     * Measured against this band's own parser, once. @see JsKeywords
     *
     * <p>Through {@link RhinoThread} like every other entry, and through the same {@code CompilerEnvirons}
     * an ordinary analysis uses — a keyword that parses under different settings than the editor's would be
     * offered and then reported as an error on the line it was inserted into.</p>
     */
    @Override
    public List<String> keywords() {
        // THE OFFERABLE SET, not the measured one: `template` is measured because an intention must not
        // rewrite code into a form the band refuses, and it is not a keyword anybody can accept from a
        // popup. @see JsKeywords#NOT_OFFERED
        return JsKeywords.offerableBy(RhinoSourceAnalyzer::parses);
    }

    /** Whether this engine parses {@code snippet} with no errors at all. */
    private static boolean parses(String snippet) {
        return RhinoThread.with(() -> {
            ErrorCollector problems = new ErrorCollector();
            try {
                new Parser(environs(), problems).parse(snippet, "keyword-probe.js", 1);
            } catch (RuntimeException refused) {
                return Boolean.FALSE;
            }
            return problems.getErrors().isEmpty();
        });
    }

    /** The engine's own global names — @see JsSourceAnalyzer#globals */
    @Override
    public List<String> globals() {
        return List.copyOf(RhinoGlobals.names());
    }

    /** What the host puts in scope, by name and declared type. @see JsSourceAnalyzer#useHostBindings */
    @Override
    public void useHostBindings(Map<String, String> nameToTypeName) {
        hostBindings = nameToTypeName == null || nameToTypeName.isEmpty()
                ? Map.of() : Map.copyOf(nameToTypeName);
    }

    private volatile Map<String, String> hostBindings = Map.of();

    @Override
    public void useJavaEngine(SourceAnalyzer java, List<String> classpath, int releaseLevel) {
        this.java = java == null ? null : new JavaEngineUse(java, classpath, releaseLevel);
        for (InteropResolver previous : interop.values()) previous.close();
        interop.clear();
    }

    /** What a script may reach, or null for everything. @see JsSourceAnalyzer#restrictTo */
    private volatile Predicate<String> allowsClass;

    /** Which members it may see. @see JsSourceAnalyzer#restrictMembersTo */
    private volatile BiPredicate<String, String> allowsMember;

    /** How member names are shown. @see JsSourceAnalyzer#useMemberNames */
    private volatile MemberNameMapper memberNames = MemberNameMapper.IDENTITY;

    @Override
    public void useMemberNames(MemberNameMapper mapper) {
        memberNames = mapper == null ? MemberNameMapper.IDENTITY : mapper;
        for (InteropResolver current : interop.values()) current.useMemberNames(memberNames);
    }

    @Override
    public void restrictMembersTo(BiPredicate<String, String> policy) {
        this.allowsMember = policy;
        for (InteropResolver current : interop.values()) current.restrictMembersTo(policy);
    }

    @Override
    public void restrictTo(Predicate<String> policy) {
        this.allowsClass = policy;
        for (InteropResolver current : interop.values()) current.restrictTo(policy);
    }

    @Override
    public Analysis analyze(String sourceName, String source, long version) {
        return analyze(sourceName, source, version, LiveScopeSnapshot.EMPTY);
    }

    @Override
    public Analysis analyze(String sourceName, String source, long version,
                            LiveScopeSnapshot liveScope) {
        return analyze(sourceName, source, version, liveScope, ProjectSources.NONE);
    }

    @Override
    public Analysis analyze(String sourceName, String source, long version,
                            LiveScopeSnapshot liveScope, ProjectSources project) {
        // THE ENGINE LOADER, ON THE THREAD, BEFORE ANY RHINO CLASS IS TOUCHED. This is not the class
        // that evaluates regular expressions and it is still the one that usually initialises `Context`
        // first -- an editor analyses on every keystroke and runs a script rarely -- so whichever
        // adapter gets there first decides whether regexes work for the life of the loader.
        // @see RhinoThread, which is where that whole argument lives.
        return RhinoThread.with(() -> parse(sourceName, source, version,
                liveScope == null ? LiveScopeSnapshot.EMPTY : liveScope,
                project == null ? ProjectSources.NONE : project));
    }

    private Analysis parse(String sourceName, String source, long version,
                           LiveScopeSnapshot liveScope, ProjectSources project) {
        String text = source == null ? "" : source;
        String name = sourceName == null || sourceName.isEmpty() ? "script.js" : sourceName;

        // THE SAME BLANKING THE EXECUTOR DOES, from the same method, for the same reason: `import` is a
        // reserved word in Rhino and the parser refuses a script carrying one. Blanking is
        // length-preserving, so every offset below -- diagnostics, semantic tokens, resolution, folds --
        // is an offset into the document the author is looking at, with no mapping layer anywhere.
        //
        // ONE METHOD, TWO CALLERS, which is the point rather than tidiness: an analyser and an executor
        // that blanked differently would disagree about what the script says, and the editor would be
        // describing a file the runtime never compiled.
        JsImports.Scanned scanned = JsImports.scan(text);
        String forParser = scanned.source();

        CompilerEnvirons environs = environs();

        ErrorCollector problems = new ErrorCollector();
        AstRoot root = null;
        try {
            root = new Parser(environs, problems).parse(forParser, name, 1);
        } catch (RuntimeException fatal) {
            // RECOVERY IS NOT TOTAL. `setRecoverFromErrors` covers the errors the parser has a rule for;
            // a few shapes still unwind (a runaway string, some malformed regexes). The collected
            // problems are still the useful answer, so this keeps them and reports the throw as one more
            // -- losing the lot would blank the editor's squiggles for exactly the file that has most.
            problems.getErrors().add(new ParseProblem(ParseProblem.Type.Error,
                    messageOf(fatal), name, 0, Math.max(0, text.length())));
        }

        LineIndex lines = new LineIndex(text);
        RhinoScopes scopes = RhinoScopes.of(root);
        List<Diagnostic> reported = policy().apply(problems.getErrors(), text, lines);

        // UNUSED NAMES ARE THE ANALYSER'S, NOT THE PARSER'S. Rhino reports nothing about them -- it has
        // no reason to -- so this is the first problem in the file that came from having resolved the
        // scopes rather than from having read the syntax. It is also the one warning a JavaScript author
        // gets before running anything, which in a language with no compiler is worth a good deal.
        //
        // ONLY WHEN THE FILE PARSED. A broken file has half a tree, so a name whose only use is inside
        // the part that failed to parse looks unused -- and a warning that appears while you are
        // mid-edit and vanishes when you finish is worse than no warning. Same rule the Java engine
        // states as `optionalProblemsAnalysed`, arrived at from the same direction.
        boolean parsed = root != null && !hasError(reported);
        if (parsed) {
            reported = withUnusedWarnings(reported, scopes, lines);
            reported = withUnusedImports(reported, scanned.statements(), scopes, lines);
            reported = withConstantConditions(reported, root, text, lines);
            // AND WHAT AN OLDER HOST WOULD REFUSE, if one has been named. Gated on the same `parsed`
            // flag as the other two and for a sharper reason than theirs: this reports constructs THIS
            // engine accepted, so on a file it could not parse the question is not merely unreliable,
            // it is unanswerable. @see JsCompatibility
            List<Diagnostic> incompatible = JsCompatibility.warningsIn(root, text, lines,
                    refusedByTarget, targetLabel);
            if (!incompatible.isEmpty()) {
                List<Diagnostic> merged = new ArrayList<>(reported);
                merged.addAll(incompatible);
                reported = merged;
            }
        }

        // THE IMPORTS JOIN THE HOST'S BINDINGS, which is what they are: a name in scope that the file
        // never declared, carrying a Java type. Merging rather than adding a second channel means every
        // consumer already handles them -- resolution, the free-name pass that decides `variable.global`
        // from `variable.unresolved`, and completion's list of what is in scope. A separate list would be
        // a second thing each of those had to remember to ask.
        //
        // THE FILE'S OWN, LAST: a script that imports a name the host already provides means the import.
        Map<String, String> bindings = hostBindings;
        if (!scanned.isEmpty()) {
            bindings = new LinkedHashMap<>(hostBindings);
            bindings.putAll(scanned.imported());
        }
        RhinoResolution resolution = new RhinoResolution(root, scopes, text, lines, liveScope, interopFor(project), project,
                name, JsKeywords.measuredBy(RhinoSourceAnalyzer::parses), bindings,
                scanned.imported().keySet());
        return new ParsedScript(version, text, root, scopes, reported, parsed, resolution,
                new JsQuickFixes(root, scopes, new JsRewrites(text, version), resolution,
                        scanned.statements()),
                bindings.keySet(), scanned.statements());
    }

    /**
     * The parser settings — one definition, so the keyword probe and the editor cannot disagree.
     *
     * <p>Built per call rather than shared: {@code CompilerEnvirons} is mutable and Rhino writes to it
     * during a parse, so one instance handed to two parsers is a race with no symptom worth naming.</p>
     */
    /**
     * Visible so {@code JsExports} parses a module exactly as this parses a document.
     *
     * <p>Two parsers configured differently would disagree about what a file says, which is the same
     * argument the blanking above makes for having one {@code JsImports.scan}.</p>
     */
    public static CompilerEnvirons environs() {
        CompilerEnvirons environs = new CompilerEnvirons();
        environs.setLanguageVersion(Context.VERSION_ES6);
        environs.setRecoverFromErrors(true);
        environs.setIdeMode(true);
        environs.setRecordingComments(true);
        environs.setRecordingLocalJsDocComments(true);
        // NEVER STRICT-BY-DEFAULT. Rhino's strict mode turns a pile of style opinions into warnings --
        // trailing commas, missing semicolons, `==` against null -- and which of those are worth showing
        // is `RhinoProblemPolicy`'s decision at M10.3, made per message id. Turning them all on here
        // would decide it by accident, in the wrong file.
        environs.setStrictMode(false);
        return environs;
    }

    /**
     * One policy for the process: it holds only the engine's name, which cannot change.
     *
     * <p>Built lazily because the name has to be <em>asked</em> of a live context —
     * {@code getImplementationVersion} is an instance method, which is Rhino saying the version belongs
     * to a context rather than to the jar. Naming the band's pinned version from our own build file
     * instead would be a second source of truth for the one fact a user is most likely to quote back
     * when something does not work.</p>
     */
    private static volatile RhinoProblemPolicy policy;

    private static RhinoProblemPolicy policy() {
        RhinoProblemPolicy cached = policy;
        if (cached != null) return cached;
        synchronized (RhinoSourceAnalyzer.class) {
            if (policy == null) policy = RhinoProblemPolicy.of(engineName());
            return policy;
        }
    }

    private static String engineName() {
        return RhinoThread.with(() -> {
            Context cx = Context.enter();
            try {
                String version = cx.getImplementationVersion();
                return version == null || version.isEmpty() ? "this engine" : version;
            } catch (RuntimeException unavailable) {
                return "this engine";
            } finally {
                Context.exit();
            }
        });
    }

    private static boolean hasError(List<Diagnostic> problems) {
        for (Diagnostic problem : problems) {
            if (problem.severity() == DiagnosticSeverity.ERROR) return true;
        }
        return false;
    }

    /**
     * Declared and never mentioned again.
     *
     * <p>Two exclusions, and neither is laziness.</p>
     *
     * <p><b>Parameters</b>, because a callback's signature is fixed by whoever calls it:
     * {@code function (err, data)} that ignores {@code err} is idiomatic rather than wrong, and marking
     * it would put a warning on most event handlers ever written. Both reference editors default to the
     * same exclusion for the same reason.</p>
     *
     * <p><b>Top-level declarations</b>, because a script's top level <em>is</em> its surface. Nothing in
     * the file needs to use {@code main} for the host to call it, and a binding a mod reads is written
     * once and referenced never. Warning there put "'main' is declared but never used" on the entry
     * point of the fixture this milestone is traced in — which is the clearest possible demonstration
     * that the rule was wrong. A declaration inside a function has no such excuse: nothing outside can
     * see it, so unused means unused.</p>
     */
    private static List<Diagnostic> withUnusedWarnings(List<Diagnostic> problems, RhinoScopes scopes,
                                                       LineIndex lines) {
        List<Diagnostic> out = new ArrayList<>(problems);
        for (RhinoScopes.Declaration declared : scopes.declarations()) {
            // SAID ONCE, on the declaration, because the fix catalog offers "Remove 'x'" against exactly
            // this set. @see RhinoScopes.Declaration#isReportableUnused for the two exclusions.
            if (!declared.isReportableUnused()) continue;
            out.add(new Diagnostic(lines.pointAt(declared.offset),
                    lines.pointAt(declared.offset + declared.length),
                    DiagnosticSeverity.WARNING,
                    "'" + declared.name + "' is declared but never used",
                    RhinoProblemPolicy.OWNER, null, UNNECESSARY, List.of()));
        }
        return out;
    }

    /**
     * An {@code import} nothing in the file mentions.
     *
     * <h3>{@code freeNames()} already answers this, exactly</h3>
     *
     * <p>A free name is one that resolves to nothing the file declares — which is precisely what an
     * import provides. So "is this import used" is "is its bound name free somewhere", with no walk of
     * our own and no second opinion about scoping.</p>
     *
     * <p>It gets SHADOWING right for free, and that is the case a name-matching walk would get wrong:
     * a file that imports {@code Greeter} and then declares its own {@code var Greeter} has a reference
     * which is NOT free, because it binds to the local — so the import really is unused, and both
     * reference editors say so. A walk looking for the identifier would call it used.</p>
     *
     * <p>The mark covers the qualified NAME and not the {@code import} keyword. That is what JDT reports
     * for its own unused import — {@code ImportReference} carries both a {@code declarationSourceStart},
     * which includes the keyword, and a {@code sourceStart}, which does not, and the problem is raised on
     * the second — so the two languages fade the same span in the same editor. Fading the keyword too was
     * the first version of this, and it reads as the LINE being disabled rather than as the name being
     * dead weight.</p>
     */
    private static List<Diagnostic> withUnusedImports(List<Diagnostic> problems,
                                                      List<JsImports.Imported> imports,
                                                      RhinoScopes scopes, LineIndex lines) {
        if (imports.isEmpty()) return problems;
        List<JsImports.Imported> unused = JsImports.unusedIn(imports, scopes.referencedNames());
        if (unused.isEmpty()) return problems;

        List<Diagnostic> out = new ArrayList<>(problems);
        for (JsImports.Imported each : unused) {
            out.add(new Diagnostic(lines.pointAt(each.nameStart()),
                    lines.pointAt(each.nameStart() + each.binaryName().length()),
                    DiagnosticSeverity.WARNING,
                    // THE JAVA ENGINE'S OWN WORDING. The two languages sit in one editor and one Problems
                    // panel, and a reader should not have to learn that "never used" and "unused" are the
                    // same finding reported by different engines.
                    "The import " + each.binaryName() + " is never used",
                    RhinoProblemPolicy.OWNER, null, UNNECESSARY, List.of()));
        }
        return out;
    }

    /**
     * Dead weight, faded rather than underlined.
     *
     * <p>{@code SquigglesPart} skips a diagnostic carrying this, and the editor styles the range through
     * a highlight instead. The distinction is what the mark MEANS: "nothing reads this" tells you to
     * delete something, where a warning tells you something is wrong. The Java engine has drawn its
     * unused imports and locals this way since {@code EcjProblemPolicy} was written; JavaScript's were
     * reported without it, so the same finding squiggled in one file and faded in the next.</p>
     */
    private static final Set<DiagnosticTag> UNNECESSARY = Set.of(DiagnosticTag.UNNECESSARY);


    /**
     * {@code if (false)} and {@code while (true)} — a branch whose condition cannot vary.
     *
     * <p>The JavaScript half of "unreachable code, dead branch": Rhino reports nothing about it, because a
     * parser has no reason to. It is a small walk over literal conditions and it catches the one shape
     * that is nearly always a mistake rather than a choice — a condition left behind after debugging.</p>
     *
     * <p><b>{@code while (true)} is exempt</b>, and that is the whole difficulty of the check: it is the
     * idiomatic spelling of a deliberate loop in every language that has it, and warning about it would put
     * a mark on correct code in every event loop ever written. {@code if (true)} is not exempt, because
     * nobody writes one on purpose.</p>
     */
    /**
     * What the target band refuses, and what to call it — both empty by default.
     *
     * <p>Volatile and plain fields rather than anything cleverer: this is a setting a host writes once
     * at startup and every analysis reads, which is the same shape the policy and the mappings have.</p>
     */
    private volatile Set<String> refusedByTarget = Set.of();

    private volatile String targetLabel = "older";

    @Override
    public void compatibleWith(Set<String> refused, String label) {
        this.refusedByTarget = refused == null ? Set.of() : Set.copyOf(refused);
        this.targetLabel = label == null || label.isBlank() ? "older" : label;
    }

    private static List<Diagnostic> withConstantConditions(List<Diagnostic> problems, AstRoot root,
                                                           String source, LineIndex lines) {
        List<Diagnostic> out = new ArrayList<>(problems);
        root.visit(node -> {
            AstNode condition = constantConditionOf(node);
            if (condition == null) return true;
            String literal = RhinoTokens.keywordOf(condition);
            int at = condition.getAbsolutePosition();
            out.add(new Diagnostic(lines.pointAt(at),
                    lines.pointAt(Math.min(source.length(), at + Math.max(1, condition.getLength()))),
                    DiagnosticSeverity.WARNING,
                    "'" + literal + "' is constant, so this branch is decided before it runs",
                    RhinoProblemPolicy.OWNER, null));
            return true;
        });
        return out;
    }

    /** The condition of an {@code if} whose test is a boolean literal, or null. */
    @Nullable
    private static AstNode constantConditionOf(AstNode node) {
        if (!(node instanceof IfStatement)) return null;
        AstNode condition = ((IfStatement) node).getCondition();
        if (!(condition instanceof KeywordLiteral)) return null;
        String literal = RhinoTokens.keywordOf(condition);
        return "true".equals(literal) || "false".equals(literal) ? condition : null;
    }

    private static String messageOf(RuntimeException thrown) {
        String message = thrown.getMessage();
        return message == null || message.isEmpty() ? thrown.toString() : message;
    }

    /**
     * One parse, held so the questions above the bridge can be asked of it.
     *
     * <p>The tree is retained rather than discarded after the diagnostics are read, because it is what
     * M10.4's scopes and M10.6's resolution answer from — and re-parsing per question is the shape this
     * bridge exists to avoid. {@link #close()} is what lets it go.</p>
     */
    private static final class ParsedScript implements Analysis {

        private final long version;
        private final String source;
        private final List<Diagnostic> diagnostics;
        private final boolean parsed;
        private AstRoot root;
        private RhinoScopes scopes;
        private List<SyntaxToken> tokens;
        private RhinoResolution resolution;
        private JsQuickFixes fixes;
        private final Set<String> hostBindings;

        /**
         * The file's imports, kept because <b>nothing else can describe them</b>.
         *
         * <p>They are blanked before the parser runs, so the tree has no node for them and the semantic
         * pass is the only thing that can colour the line. Without this the editor fell back to
         * tree-sitter reading {@code import a.b.C;} as a broken ES module declaration.</p>
         */
        private final List<JsImports.Imported> imports;

        ParsedScript(long version, String source, AstRoot root, RhinoScopes scopes,
                     List<Diagnostic> diagnostics, boolean parsed, RhinoResolution resolution,
                     JsQuickFixes fixes, Set<String> hostBindings, List<JsImports.Imported> imports) {
            this.imports = imports == null ? List.of() : imports;
            this.version = version;
            this.source = source;
            this.root = root;
            this.scopes = scopes;
            this.diagnostics = diagnostics;
            this.parsed = parsed;
            this.resolution = resolution;
            this.fixes = fixes;
            this.hostBindings = hostBindings;
        }

        @Override
        public long version() {
            return version;
        }

        @Override
        public List<Diagnostic> diagnostics() {
            return diagnostics;
        }

        /**
         * Whether the optional pass ran — {@code false} when the parse failed.
         *
         * <p>Same contract as the Java side, and it means the same thing: a unit the parser does not
         * trust gets no style or flow analysis, so a file with one syntax error reports that error and
         * <em>nothing else</em>. Reported rather than inferred, because "errors and no warnings" is
         * equally the shape of a file that parses fine and genuinely has none.</p>
         */
        @Override
        public boolean optionalProblemsAnalysed() {
            return parsed;
        }

        /**
         * Built on first ask and kept, not built during the parse.
         *
         * <p>An analysis is scheduled on every keystroke and its tokens are read only when a view asks
         * — so a document nobody is looking at, or one whose editor was closed while the job was in
         * flight, pays a walk it never uses. The list is small and the walk is over a tree already in
         * memory, so holding it is cheaper than recomputing per viewport query, which is the shape the
         * editor's per-row cache expects.</p>
         */
        @Override
        public List<SyntaxToken> semanticTokens() {
            if (tokens == null) {
                // WITH THE HOST'S BINDINGS, which is what `variable.global` is for. It was always handed
                // the empty set, so the capture was dead and every binding a mod offers was drawn as an
                // unresolved name -- in the one editor whose own runtime provides it.
                // AND THE RESOLVER, so a Java member is coloured for what it IS rather than for the dot
                // in front of it. Lazy like everything here, and the resolver caches per class, so a
                // file mentioning one Java type asks about it once. @see RhinoSemanticTokens#markJavaMembers
                // MARKED EVEN WITH NO TREE, because an import line is readable in a file that does not
                // parse -- and that is exactly when colour is worth most. The kind lookup is asked once
                // per import rather than per use.
                tokens = root == null
                        ? RhinoSemanticTokens.of(null, scopes, hostBindings, imports, null,
                                resolution::typeCaptureFor)
                        : RhinoSemanticTokens.of(root, scopes, hostBindings, imports,
                                resolution::memberCaptureAt, resolution::typeCaptureFor);
            }
            return tokens;
        }

        @Override
        public SymbolInfo resolveAt(int offset) {
            if (resolution == null) return null;
            // THE IMPORTS FIRST, because the tree cannot answer for them. `JsImports` blanks each import
            // statement before Rhino parses -- it has to, or Rhino reads `import a.b.C;` as an ES module
            // declaration and the error poisons the file -- so there is no node at those offsets and
            // `resolveAt` walked to nothing. The line COLOURED correctly the whole time, from these same
            // spans, which is what made it look like hovering was broken rather than absent: the editor
            // plainly understood the line and simply said nothing about it.
            SymbolInfo imported = importedTypeAt(offset);
            return imported != null ? imported : resolution.resolveAt(offset);
        }

        /**
         * The imported type whose <b>simple name</b> covers {@code offset}, or null.
         *
         * <p>The trailing segment only. Everything before the last dot is a package, and a package has no
         * symbol to describe — answering with the type there would mean hovering the {@code java} of
         * {@code java.util.ArrayList} popped up {@code ArrayList}'s documentation, which is worse than the
         * nothing it says today. {@code RhinoSemanticTokens.markImports} splits the name the same way, so
         * what hovers is exactly what is drawn in the type colour.</p>
         */
        @Nullable
        private SymbolInfo importedTypeAt(int offset) {
            for (JsImports.Imported each : imports) {
                String name = each.binaryName();
                int typeAt = each.nameStart() + name.lastIndexOf('.') + 1;
                if (offset < typeAt || offset >= each.nameStart() + name.length()) continue;
                return resolution.describeImportedType(name);
            }
            return null;
        }

        @Override
        public TypeRef expectedTypeAt(int offset) {
            return resolution == null ? null : resolution.expectedTypeAt(offset);
        }

        @Override
        public List<SymbolInfo> membersOf(TypeRef type, int contextOffset) {
            return resolution == null ? List.of() : resolution.membersOf(type, contextOffset);
        }

        @Override
        public List<SymbolInfo> symbolsInScope(int offset) {
            return resolution == null ? List.of() : resolution.symbolsInScope(offset);
        }

        /**
         * What Alt+Enter offers here.
         *
         * <p>Answered on this side of the bridge, like every other question about the tree — a host-side
         * catalog would need a node-by-node view of the AST and a crossing per node walked. The
         * {@code CodeAction}s that come back are parent-first records carrying a {@code ChangeSet}, so the
         * answer crosses and the tree never does. @see JsQuickFixes</p>
         */
        @Override
        public List<CodeAction> codeActionsIn(int from, int to, CodeActionContext context) {
            return fixes == null ? List.of() : fixes.actionsIn(from, to);
        }

        @Override
        public void close() {
            // The tree is ordinary heap, so dropping the reference is the whole of it -- there is no
            // native handle here, unlike the grammar tier's parse trees. Idempotent by construction.
            root = null;
            scopes = null;
            tokens = null;
            // THE RESOLUTION GOES, THE INTEROP CACHE STAYS. That cache belongs to the analyser and is
            // shared by every open document -- closing it here would empty it whenever any one file was
            // edited, which is a re-analysis of every Java class the next keystroke mentions.
            resolution = null;
            fixes = null;
        }
    }
}
