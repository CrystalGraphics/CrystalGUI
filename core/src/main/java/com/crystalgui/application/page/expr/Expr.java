package com.crystalgui.application.page.expr;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * A pure, bounded expression from a document: what a {@code bind} shows and an {@code on} passes. The grammar and the
 * rules are CEL's (Common Expression Language, Apache-2.0, {@code doc/langdef.md} of {@code google/cel-spec}), a
 * language made for input nobody trusts: no loops, no assignment, no side effects; its macros none but {@code has()}.
 *
 * <pre>{@code
 * Expr balance = Expr.parse("t('bank.balance', num(gold))");
 * String text = (String) balance.eval(env);
 * Set<String> reads = balance.names();              // {"gold"}: a binding re-runs when gold changes
 *
 * List<Expr.Action> press = Expr.parseActions("send('deposit', amount.value); push('history')");
 * }</pre>
 *
 * <h3>As CEL has it</h3>
 * <ul>
 *   <li>{@code ?:}, {@code || &&}, relations ({@code < <= > >= == != in}), {@code + -}, {@code * / %}, unary
 *       {@code ! -}, members {@code a.b}, index {@code a[i]}, calls, list {@code [..]} and map {@code {k: v}} literals.</li>
 *   <li>Integers are 64-bit and overflow is an error; {@code int + double} is no overload (convert with
 *       {@code double(x)}); comparison and equality cross int and double on one number line.</li>
 *   <li>{@code &&} and {@code ||} are commutative: an error on one side is ignored when the other decides.</li>
 *   <li>Functions: {@code size}, {@code int}, {@code double}, {@code string}, {@code has}, and on strings
 *       {@code contains}, {@code startsWith}, {@code endsWith}. Ours: {@code t(key, args…)}, {@code num(x[, decimals])}
 *       in the player's locale, {@code min}, {@code max}, {@code abs}.</li>
 * </ul>
 *
 * <ul>
 *   <li>Caps: a source of {@value #MAX_SOURCE} characters, {@value #MAX_NODES} nodes, a depth of {@value #MAX_DEPTH};
 *       {@value #MAX_STEPS} steps an evaluation; strings of {@value #MAX_STRING} characters, lists and maps of
 *       {@value #MAX_ITEMS} items. Past one, {@link ExprException#COST}.</li>
 *   <li>Immutable and thread-safe once parsed; parse once, evaluate as often as its names change.</li>
 * </ul>
 */
public final class Expr {

    public static final int MAX_SOURCE = 4096, MAX_NODES = 512, MAX_DEPTH = 32;
    public static final int MAX_STEPS = 10_000, MAX_STRING = 4096, MAX_ITEMS = 1024;

    /** The functions an expression may call. */
    public static final Set<String> FUNCTIONS = Collections.unmodifiableSet(new LinkedHashSet<>(List.of(
            "size", "int", "double", "string", "has", "contains", "startsWith", "endsWith", "t", "num", "min", "max", "abs")));

    private final String source;
    private final Node root;
    private final int nodes;

    private Expr(String source, Node root, int nodes) {
        this.source = source;
        this.root = root;
        this.nodes = nodes;
    }

    /**
     * Parses {@code source}.
     *
     * @throws ExprException {@link ExprException#SYNTAX} where it does not parse, {@link ExprException#COST} past a cap
     */
    public static Expr parse(String source) {
        Parser p = new Parser(source);
        Node root = p.expr();
        p.expectEnd();
        return new Expr(source, root, p.count);
    }

    /**
     * Parses an {@code on} handler: calls separated by {@code ;}, run in order, none waiting for the server's answer
     * (Phoenix LiveView's {@code JS} commands chained, MIT).
     *
     * @throws ExprException where it is not a list of calls
     */
    public static List<Action> parseActions(String source) {
        Parser p = new Parser(source);
        List<Action> out = new ArrayList<>();
        while (true) {
            p.skipSpace();
            if (p.atEnd()) break;
            int at = p.pos;
            String name = p.ident();
            if (name == null) throw p.error("an action is a call: name(args)");
            p.expect('(');
            List<Expr> args = new ArrayList<>();
            p.skipSpace();
            if (!p.peek(')')) {
                do {
                    int count = p.count;
                    Node arg = p.expr();
                    args.add(new Expr(source, arg, p.count - count));
                } while (p.accept(','));
            }
            p.expect(')');
            out.add(new Action(name, args, at));
            p.skipSpace();
            if (!p.accept(';')) {
                p.expectEnd();
                break;
            }
        }
        return out;
    }

    /** One action of an {@code on} handler: its name and its arguments, evaluated when it runs. */
    public record Action(String name, List<Expr> args, int position) {

        /** Its arguments' values, in order. */
        public List<Object> values(ExprEnv env) {
            List<Object> out = new ArrayList<>(args.size());
            for (Expr arg : args) out.add(arg.eval(env));
            return out;
        }
    }

    public String source() {
        return source;
    }

    /** How many nodes it parsed to. */
    public int nodes() {
        return nodes;
    }

    /** The top-level names it reads, as written: what the validator resolves and a binding watches. */
    public Set<String> names() {
        Set<String> out = new LinkedHashSet<>();
        root.names(out);
        return out;
    }

    /** The functions it calls, as written. */
    public Set<String> functions() {
        Set<String> out = new LinkedHashSet<>();
        root.functions(out);
        return out;
    }

    /** A map literal's own text keys, whatever its values read: {@code {'amount': entry.amount}} answers {@code amount}. */
    public Set<String> mapKeys() {
        Set<String> out = new LinkedHashSet<>();
        if (root instanceof MapLit map) {
            for (Node key : map.keys) if (key instanceof Lit lit && lit.value instanceof String text) out.add(text);
        }
        return out;
    }

    /** Whether it is a bare name or member chain ({@code gold}, {@code account.gold}): one a two-way binding can set. */
    public boolean isPath() {
        return root instanceof Name || root instanceof Member m && m.isPath();
    }

    /**
     * Its value over {@code env}.
     *
     * @throws ExprException {@link ExprException#NO_SUCH_FIELD}, {@link ExprException#NO_MATCHING_OVERLOAD},
     *                       {@link ExprException#OVERFLOW} or {@link ExprException#COST}
     */
    public Object eval(ExprEnv env) {
        return root.eval(new Ctx(Objects.requireNonNull(env, "env")));
    }

    @Override
    public String toString() {
        return source;
    }

    // ── Evaluation ───────────────────────────────────────────────────────────────────────────────

    private static final class Ctx {
        final ExprEnv env;
        int steps;

        Ctx(ExprEnv env) {
            this.env = env;
        }

        void step() {
            if (++steps > MAX_STEPS) throw cost("more than " + MAX_STEPS + " steps");
        }
    }

    private interface Node {
        Object eval(Ctx ctx);

        default void names(Set<String> out) {
        }

        default void functions(Set<String> out) {
        }
    }

    private record Lit(Object value) implements Node {
        public Object eval(Ctx ctx) {
            ctx.step();
            return value;
        }
    }

    private record Name(String name, int pos) implements Node {
        public Object eval(Ctx ctx) {
            ctx.step();
            Object v = ctx.env.name(name);
            if (v == ExprEnv.UNDEFINED) throw new ExprException(ExprException.NO_SUCH_FIELD, pos, "no name " + name);
            return normalize(v);
        }

        public void names(Set<String> out) {
            out.add(name);
        }
    }

    private record Member(Node target, String name, int pos) implements Node {
        public Object eval(Ctx ctx) {
            Object t = target.eval(ctx);
            ctx.step();
            Object v = member(ctx, t, name);
            if (v == ExprEnv.UNDEFINED) throw new ExprException(ExprException.NO_SUCH_FIELD, pos, "no member " + name);
            return v;
        }

        boolean isPath() {
            return target instanceof Name || target instanceof Member m && m.isPath();
        }

        public void names(Set<String> out) {
            target.names(out);
        }

        public void functions(Set<String> out) {
            target.functions(out);
        }
    }

    private record Index(Node target, Node index, int pos) implements Node {
        public Object eval(Ctx ctx) {
            Object t = target.eval(ctx), i = index.eval(ctx);
            ctx.step();
            if (t instanceof List<?> list) {
                if (!(i instanceof Long n)) throw overload(pos, "a list's index is an int");
                if (n < 0 || n >= list.size()) throw new ExprException(ExprException.NO_SUCH_FIELD, pos, "index " + n + " of " + list.size());
                return normalize(list.get((int) (long) n));
            }
            if (t instanceof Map<?, ?> map) {
                Object v = map.containsKey(i) ? map.get(i) : i == null ? ExprEnv.UNDEFINED : lookup(map, i);
                if (v == ExprEnv.UNDEFINED) throw new ExprException(ExprException.NO_SUCH_FIELD, pos, "no key " + i);
                return normalize(v);
            }
            throw overload(pos, "index of " + typeName(t));
        }

        public void names(Set<String> out) {
            target.names(out);
            index.names(out);
        }

        public void functions(Set<String> out) {
            target.functions(out);
            index.functions(out);
        }
    }

    private record ListLit(List<Node> items) implements Node {
        public Object eval(Ctx ctx) {
            ctx.step();
            List<Object> out = new ArrayList<>(items.size());
            for (Node n : items) out.add(n.eval(ctx));
            return Collections.unmodifiableList(out);
        }

        public void names(Set<String> out) {
            for (Node n : items) n.names(out);
        }

        public void functions(Set<String> out) {
            for (Node n : items) n.functions(out);
        }
    }

    private record MapLit(List<Node> keys, List<Node> values) implements Node {
        public Object eval(Ctx ctx) {
            ctx.step();
            Map<Object, Object> out = new LinkedHashMap<>();
            for (int i = 0; i < keys.size(); i++) out.put(keys.get(i).eval(ctx), values.get(i).eval(ctx));
            return Collections.unmodifiableMap(out);
        }

        public void names(Set<String> out) {
            for (Node n : keys) n.names(out);
            for (Node n : values) n.names(out);
        }

        public void functions(Set<String> out) {
            for (Node n : keys) n.functions(out);
            for (Node n : values) n.functions(out);
        }
    }

    private record Unary(char op, Node operand, int pos) implements Node {
        public Object eval(Ctx ctx) {
            Object v = operand.eval(ctx);
            ctx.step();
            if (op == '!') {
                if (v instanceof Boolean b) return !b;
                throw overload(pos, "!" + typeName(v));
            }
            if (v instanceof Long n) {
                if (n == Long.MIN_VALUE) throw new ExprException(ExprException.OVERFLOW, pos, "-" + n);
                return -n;
            }
            if (v instanceof Double d) return -d;
            throw overload(pos, "-" + typeName(v));
        }

        public void names(Set<String> out) {
            operand.names(out);
        }

        public void functions(Set<String> out) {
            operand.functions(out);
        }
    }

    private record Cond(Node test, Node then, Node otherwise, int pos) implements Node {
        public Object eval(Ctx ctx) {
            Object t = test.eval(ctx);
            ctx.step();
            if (!(t instanceof Boolean b)) throw overload(pos, "?: of " + typeName(t));
            return b ? then.eval(ctx) : otherwise.eval(ctx);
        }

        public void names(Set<String> out) {
            test.names(out);
            then.names(out);
            otherwise.names(out);
        }

        public void functions(Set<String> out) {
            test.functions(out);
            then.functions(out);
            otherwise.functions(out);
        }
    }

    private record Logic(boolean and, Node left, Node right, int pos) implements Node {
        public Object eval(Ctx ctx) {
            ctx.step();
            // CEL's commutative logic: an error on one side is ignored when the other decides
            ExprException leftError = null;
            Object l = null;
            try {
                l = left.eval(ctx);
                if (!(l instanceof Boolean)) throw overload(pos, (and ? "&&" : "||") + " of " + typeName(l));
                if ((Boolean) l != and) return !and;
            } catch (ExprException e) {
                if (ExprException.COST.equals(e.code())) throw e;
                leftError = e;
            }
            Object r = right.eval(ctx);
            if (!(r instanceof Boolean rb)) throw overload(pos, (and ? "&&" : "||") + " of " + typeName(r));
            if (rb != and) return !and;
            if (leftError != null) throw leftError;
            return and;
        }

        public void names(Set<String> out) {
            left.names(out);
            right.names(out);
        }

        public void functions(Set<String> out) {
            left.functions(out);
            right.functions(out);
        }
    }

    private record Binary(String op, Node left, Node right, int pos) implements Node {
        public Object eval(Ctx ctx) {
            Object l = left.eval(ctx), r = right.eval(ctx);
            ctx.step();
            switch (op) {
                case "==":
                    return equal(l, r);
                case "!=":
                    return !equal(l, r);
                case "<":
                case "<=":
                case ">":
                case ">=": {
                    int c = compare(pos, l, r);
                    if (c == UNORDERED) return false;              // IEEE 754: any order with NaN is false
                    return op.equals("<") ? c < 0 : op.equals("<=") ? c <= 0 : op.equals(">") ? c > 0 : c >= 0;
                }
                case "in":
                    if (r instanceof List<?> list) {
                        for (Object item : list) if (equal(l, normalize(item))) return true;
                        return false;
                    }
                    if (r instanceof Map<?, ?> map) return lookup(map, l) != ExprEnv.UNDEFINED;
                    throw overload(pos, "in " + typeName(r));
                default:
                    return arithmetic(pos, op, l, r);
            }
        }

        public void names(Set<String> out) {
            left.names(out);
            right.names(out);
        }

        public void functions(Set<String> out) {
            left.functions(out);
            right.functions(out);
        }
    }

    private record Call(String name, Node receiver, List<Node> args, int pos) implements Node {
        public Object eval(Ctx ctx) {
            ctx.step();
            if (name.equals("has")) {
                if (receiver != null || args.size() != 1 || !(args.get(0) instanceof Member m)) {
                    throw overload(pos, "has() takes one member: has(a.b)");
                }
                Object t = m.target.eval(ctx);
                return member(ctx, t, m.name) != ExprEnv.UNDEFINED;
            }
            List<Object> values = new ArrayList<>(args.size() + 1);
            if (receiver != null) values.add(receiver.eval(ctx));
            for (Node a : args) values.add(a.eval(ctx));
            return call(ctx, name, values, pos);
        }

        public void names(Set<String> out) {
            if (receiver != null) receiver.names(out);
            for (Node a : args) a.names(out);
        }

        public void functions(Set<String> out) {
            out.add(name);
            if (receiver != null) receiver.functions(out);
            for (Node a : args) a.functions(out);
        }
    }

    // ── Values ───────────────────────────────────────────────────────────────────────────────────

    /** A host's value as an expression's: ints as {@code Long}, floats as {@code Double}. */
    static Object normalize(Object v) {
        if (v instanceof Integer || v instanceof Short || v instanceof Byte) return ((Number) v).longValue();
        if (v instanceof Float f) return (double) f;
        if (v instanceof Character c) return String.valueOf(c);
        return v;
    }

    private static Object member(Ctx ctx, Object target, String name) {
        if (target instanceof Map<?, ?> map) {
            Object v = lookup(map, name);
            return v == ExprEnv.UNDEFINED ? v : normalize(v);
        }
        if (target == null || target instanceof String || target instanceof Number || target instanceof Boolean
                || target instanceof List<?>) {
            return ExprEnv.UNDEFINED;
        }
        Object v = ctx.env.member(target, name);
        return v == ExprEnv.UNDEFINED ? v : normalize(v);
    }

    private static Object lookup(Map<?, ?> map, Object key) {
        if (map.containsKey(key)) return map.get(key);
        // a map's int keys may be held as Integer
        if (key instanceof Long n && n >= Integer.MIN_VALUE && n <= Integer.MAX_VALUE && map.containsKey((int) (long) n)) {
            return map.get((int) (long) n);
        }
        return ExprEnv.UNDEFINED;
    }

    static boolean equal(Object a, Object b) {
        a = normalize(a);
        b = normalize(b);
        if (a instanceof Number x && b instanceof Number y) {
            if (x instanceof Long l && y instanceof Long m) return l.longValue() == m.longValue();
            return x.doubleValue() == y.doubleValue();
        }
        if (a instanceof List<?> x && b instanceof List<?> y) {
            if (x.size() != y.size()) return false;
            for (int i = 0; i < x.size(); i++) if (!equal(x.get(i), y.get(i))) return false;
            return true;
        }
        if (a instanceof Map<?, ?> x && b instanceof Map<?, ?> y) {
            if (x.size() != y.size()) return false;
            for (Map.Entry<?, ?> e : x.entrySet()) {
                Object other = lookup(y, normalize(e.getKey()));
                if (other == ExprEnv.UNDEFINED || !equal(e.getValue(), other)) return false;
            }
            return true;
        }
        return Objects.equals(a, b);
    }

    /** What {@link #compare} answers for NaN: no order. */
    private static final int UNORDERED = Integer.MIN_VALUE;

    /** The order of two values, {@link #UNORDERED} for NaN; strings by code point, as CEL orders them. */
    private static int compare(int pos, Object a, Object b) {
        if (a instanceof Long x && b instanceof Long y) return Long.compare(x, y);
        if (a instanceof Number x && b instanceof Number y) {
            double l = x.doubleValue(), r = y.doubleValue();
            if (Double.isNaN(l) || Double.isNaN(r)) return UNORDERED;
            return Double.compare(l, r);
        }
        if (a instanceof String x && b instanceof String y) return compareCodePoints(x, y);
        if (a instanceof Boolean x && b instanceof Boolean y) return Boolean.compare(x, y);
        throw overload(pos, typeName(a) + " against " + typeName(b));
    }

    private static int compareCodePoints(String a, String b) {
        int i = 0, j = 0;
        while (i < a.length() && j < b.length()) {
            int x = a.codePointAt(i), y = b.codePointAt(j);
            if (x != y) return Integer.compare(x, y);
            i += Character.charCount(x);
            j += Character.charCount(y);
        }
        return Integer.compare(a.length() - i, b.length() - j);
    }

    private static Object arithmetic(int pos, String op, Object l, Object r) {
        if (l instanceof Long a && r instanceof Long b) {
            try {
                switch (op) {
                    case "+": return Math.addExact(a, b);
                    case "-": return Math.subtractExact(a, b);
                    case "*": return Math.multiplyExact(a, b);
                    case "/":
                        if (b == 0) throw new ExprException(ExprException.OVERFLOW, pos, "divide by zero");
                        if (a == Long.MIN_VALUE && b == -1) throw new ExprException(ExprException.OVERFLOW, pos, "overflow");
                        return a / b;
                    case "%":
                        if (b == 0) throw new ExprException(ExprException.OVERFLOW, pos, "modulus by zero");
                        return a % b;
                    default:
                        break;
                }
            } catch (ArithmeticException overflow) {
                throw new ExprException(ExprException.OVERFLOW, pos, a + " " + op + " " + b + " overflows");
            }
        }
        if (l instanceof Double a && r instanceof Double b) {
            switch (op) {
                case "+": return a + b;
                case "-": return a - b;
                case "*": return a * b;
                case "/": return a / b;
                default: break;
            }
        }
        if (op.equals("+")) {
            if (l instanceof String a && r instanceof String b) {
                if (a.length() + b.length() > MAX_STRING) throw cost("a string past " + MAX_STRING + " characters");
                return a + b;
            }
            if (l instanceof List<?> a && r instanceof List<?> b) {
                if (a.size() + b.size() > MAX_ITEMS) throw cost("a list past " + MAX_ITEMS + " items");
                List<Object> out = new ArrayList<>(a);
                out.addAll(b);
                return Collections.unmodifiableList(out);
            }
        }
        throw overload(pos, typeName(l) + " " + op + " " + typeName(r));
    }

    private static Object call(Ctx ctx, String name, List<Object> v, int pos) {
        switch (name) {
            case "size": {
                Object x = one(name, v, pos);
                if (x instanceof String s) return (long) s.codePointCount(0, s.length());
                if (x instanceof List<?> l) return (long) l.size();
                if (x instanceof Map<?, ?> m) return (long) m.size();
                throw overload(pos, "size(" + typeName(x) + ")");
            }
            case "int": {
                Object x = one(name, v, pos);
                if (x instanceof Long) return x;
                if (x instanceof Double d) {
                    if (d.isNaN() || d >= 0x1p63 || d < -0x1p63) throw new ExprException(ExprException.OVERFLOW, pos, "int(" + d + ")");
                    return (long) (double) d;
                }
                if (x instanceof String s) {
                    try {
                        return Long.parseLong(s.trim());
                    } catch (NumberFormatException bad) {
                        throw overload(pos, "int('" + s + "')");
                    }
                }
                throw overload(pos, "int(" + typeName(x) + ")");
            }
            case "double": {
                Object x = one(name, v, pos);
                if (x instanceof Number n) return n.doubleValue();
                if (x instanceof String s) {
                    try {
                        return Double.parseDouble(s.trim());
                    } catch (NumberFormatException bad) {
                        throw overload(pos, "double('" + s + "')");
                    }
                }
                throw overload(pos, "double(" + typeName(x) + ")");
            }
            case "string": {
                Object x = one(name, v, pos);
                if (x instanceof String || x instanceof Long || x instanceof Double || x instanceof Boolean) return String.valueOf(x);
                throw overload(pos, "string(" + typeName(x) + ")");
            }
            case "contains":
            case "startsWith":
            case "endsWith": {
                if (v.size() != 2 || !(v.get(0) instanceof String s) || !(v.get(1) instanceof String part)) {
                    throw overload(pos, name + " takes two strings");
                }
                return name.equals("contains") ? s.contains(part) : name.equals("startsWith") ? s.startsWith(part) : s.endsWith(part);
            }
            case "t": {
                if (v.isEmpty() || !(v.get(0) instanceof String key)) throw overload(pos, "t(key, args…) takes a key first");
                String text = ctx.env.translate(key, Collections.unmodifiableList(v.subList(1, v.size())));
                if (text.length() > MAX_STRING) throw cost("a string past " + MAX_STRING + " characters");
                return text;
            }
            case "num": {
                if (v.isEmpty() || v.size() > 2 || !(v.get(0) instanceof Number n)) throw overload(pos, "num(x[, decimals])");
                NumberFormat f = NumberFormat.getNumberInstance(ctx.env.locale());
                if (v.size() == 2) {
                    if (!(v.get(1) instanceof Long d) || d < 0 || d > 10) throw overload(pos, "num's decimals are 0 to 10");
                    f.setMinimumFractionDigits((int) (long) d);
                    f.setMaximumFractionDigits((int) (long) d);
                }
                return n instanceof Long l ? f.format((long) l) : f.format(n.doubleValue());
            }
            case "min":
            case "max": {
                if (v.isEmpty()) throw overload(pos, name + "() of nothing");
                Object best = v.get(0);
                for (Object x : v.subList(1, v.size())) {
                    int c = compare(pos, x, best);
                    if (c != UNORDERED && (name.equals("min") ? c < 0 : c > 0)) best = x;
                }
                return best;
            }
            case "abs": {
                Object x = one(name, v, pos);
                if (x instanceof Long n) {
                    if (n == Long.MIN_VALUE) throw new ExprException(ExprException.OVERFLOW, pos, "abs(" + n + ")");
                    return Math.abs(n);
                }
                if (x instanceof Double d) return Math.abs(d);
                throw overload(pos, "abs(" + typeName(x) + ")");
            }
            default:
                throw overload(pos, "no function " + name);
        }
    }

    private static Object one(String name, List<Object> v, int pos) {
        if (v.size() != 1) throw overload(pos, name + " takes one value");
        return v.get(0);
    }

    static String typeName(Object v) {
        if (v == null) return "null";
        if (v instanceof Long) return "int";
        if (v instanceof Double) return "double";
        if (v instanceof String) return "string";
        if (v instanceof Boolean) return "bool";
        if (v instanceof List<?>) return "list";
        if (v instanceof Map<?, ?>) return "map";
        return v.getClass().getSimpleName();
    }

    private static ExprException overload(int pos, String what) {
        return new ExprException(ExprException.NO_MATCHING_OVERLOAD, pos, what);
    }

    private static ExprException cost(String what) {
        return new ExprException(ExprException.COST, -1, what);
    }

    // ── Parsing: CEL's grammar, by recursive descent ────────────────────────────────────────────

    private static final class Parser {
        final String src;
        int pos, count, depth;

        Parser(String src) {
            this.src = Objects.requireNonNull(src, "source");
            if (src.length() > MAX_SOURCE) throw new ExprException(ExprException.COST, 0, "a source past " + MAX_SOURCE + " characters");
        }

        ExprException error(String message) {
            return new ExprException(ExprException.SYNTAX, pos, message + " at " + pos);
        }

        <N extends Node> N made(N node) {
            if (++count > MAX_NODES) throw new ExprException(ExprException.COST, pos, "more than " + MAX_NODES + " nodes");
            return node;
        }

        void enter() {
            if (++depth > MAX_DEPTH) throw new ExprException(ExprException.COST, pos, "nested deeper than " + MAX_DEPTH);
        }

        void skipSpace() {
            while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) pos++;
        }

        boolean atEnd() {
            skipSpace();
            return pos >= src.length();
        }

        void expectEnd() {
            if (!atEnd()) throw error("unexpected '" + src.charAt(pos) + "'");
        }

        boolean peek(char c) {
            skipSpace();
            return pos < src.length() && src.charAt(pos) == c;
        }

        boolean peek(String s) {
            skipSpace();
            return src.startsWith(s, pos);
        }

        boolean accept(char c) {
            if (!peek(c)) return false;
            pos++;
            return true;
        }

        boolean accept(String s) {
            if (!peek(s)) return false;
            pos += s.length();
            return true;
        }

        void expect(char c) {
            if (!accept(c)) throw error("'" + c + "' expected");
        }

        String ident() {
            skipSpace();
            int start = pos;
            if (pos < src.length() && (Character.isLetter(src.charAt(pos)) || src.charAt(pos) == '_')) {
                pos++;
                while (pos < src.length() && (Character.isLetterOrDigit(src.charAt(pos)) || src.charAt(pos) == '_')) pos++;
                return src.substring(start, pos);
            }
            return null;
        }

        Node expr() {
            enter();
            try {
                Node test = or();
                if (!accept('?')) return test;
                int at = pos;
                Node then = or();
                expect(':');
                Node otherwise = expr();
                return made(new Cond(test, then, otherwise, at));
            } finally {
                depth--;
            }
        }

        Node or() {
            Node left = and();
            while (true) {
                int at = pos;
                if (!accept("||")) return left;
                left = made(new Logic(false, left, and(), at));
            }
        }

        Node and() {
            Node left = relation();
            while (true) {
                int at = pos;
                if (!accept("&&")) return left;
                left = made(new Logic(true, left, relation(), at));
            }
        }

        Node relation() {
            Node left = addition();
            while (true) {
                skipSpace();
                int at = pos;
                String op = accept("<=") ? "<=" : accept(">=") ? ">=" : accept("==") ? "==" : accept("!=") ? "!="
                        : accept('<') ? "<" : accept('>') ? ">" : keyword("in") ? "in" : null;
                if (op == null) return left;
                left = made(new Binary(op, left, addition(), at));
            }
        }

        boolean keyword(String word) {
            skipSpace();
            int end = pos + word.length();
            if (!src.startsWith(word, pos) || end < src.length() && (Character.isLetterOrDigit(src.charAt(end)) || src.charAt(end) == '_')) {
                return false;
            }
            pos = end;
            return true;
        }

        Node addition() {
            Node left = multiplication();
            while (true) {
                skipSpace();
                int at = pos;
                if (peek("+")) {
                    pos++;
                    left = made(new Binary("+", left, multiplication(), at));
                } else if (peek("-")) {
                    pos++;
                    left = made(new Binary("-", left, multiplication(), at));
                } else {
                    return left;
                }
            }
        }

        Node multiplication() {
            Node left = unary();
            while (true) {
                skipSpace();
                int at = pos;
                char c = pos < src.length() ? src.charAt(pos) : 0;
                if (c != '*' && c != '/' && c != '%') return left;
                pos++;
                left = made(new Binary(String.valueOf(c), left, unary(), at));
            }
        }

        Node unary() {
            skipSpace();
            int at = pos;
            if (accept('!')) {
                enter();
                try {
                    return made(new Unary('!', unary(), at));
                } finally {
                    depth--;
                }
            }
            if (peek('-') && !(pos + 1 < src.length() && Character.isDigit(src.charAt(pos + 1)))) {
                pos++;
                enter();
                try {
                    return made(new Unary('-', unary(), at));
                } finally {
                    depth--;
                }
            }
            return member();
        }

        Node member() {
            Node node = primary();
            while (true) {
                skipSpace();
                int at = pos;
                if (accept('.')) {
                    String name = ident();
                    if (name == null) throw error("a member name expected");
                    if (accept('(')) {
                        node = made(new Call(name, node, args(), at));
                    } else {
                        node = made(new Member(node, name, at));
                    }
                } else if (accept('[')) {
                    Node index = expr();
                    expect(']');
                    node = made(new Index(node, index, at));
                } else {
                    return node;
                }
            }
        }

        List<Node> args() {
            List<Node> out = new ArrayList<>();
            if (!accept(')')) {
                do out.add(expr());
                while (accept(','));
                expect(')');
            }
            return out;
        }

        Node primary() {
            skipSpace();
            int at = pos;
            if (pos >= src.length()) throw error("an expression expected");
            char c = src.charAt(pos);
            if (c == '(') {
                pos++;
                Node inner = expr();
                expect(')');
                return inner;
            }
            if (c == '[') {
                pos++;
                List<Node> items = new ArrayList<>();
                if (!accept(']')) {
                    do {
                        if (peek(']')) break;
                        items.add(expr());
                    } while (accept(','));
                    expect(']');
                }
                if (items.size() > MAX_ITEMS) throw new ExprException(ExprException.COST, at, "a list past " + MAX_ITEMS + " items");
                return made(new ListLit(items));
            }
            if (c == '{') {
                pos++;
                List<Node> keys = new ArrayList<>(), values = new ArrayList<>();
                if (!accept('}')) {
                    do {
                        if (peek('}')) break;
                        keys.add(expr());
                        expect(':');
                        values.add(expr());
                    } while (accept(','));
                    expect('}');
                }
                return made(new MapLit(keys, values));
            }
            if (c == '\'' || c == '"') return made(new Lit(string(c)));
            if (Character.isDigit(c) || c == '-' || c == '.' && pos + 1 < src.length() && Character.isDigit(src.charAt(pos + 1))) {
                return made(new Lit(number()));
            }
            String name = ident();
            if (name == null) throw error("unexpected '" + c + "'");
            switch (name) {
                case "true": return made(new Lit(Boolean.TRUE));
                case "false": return made(new Lit(Boolean.FALSE));
                case "null": return made(new Lit(null));
                default: break;
            }
            if (accept('(')) return made(new Call(name, null, args(), at));
            return made(new Name(name, at));
        }

        String string(char quote) {
            pos++;
            StringBuilder out = new StringBuilder();
            while (pos < src.length()) {
                char c = src.charAt(pos++);
                if (c == quote) return out.toString();
                if (c == '\\') {
                    if (pos >= src.length()) break;
                    char e = src.charAt(pos++);
                    switch (e) {
                        case 'n': out.append('\n'); break;
                        case 't': out.append('\t'); break;
                        case 'r': out.append('\r'); break;
                        case '\\': case '\'': case '"': out.append(e); break;
                        default: throw error("unknown escape \\" + e);
                    }
                } else {
                    out.append(c);
                }
            }
            throw error("unterminated string");
        }

        Object number() {
            int start = pos;
            if (src.charAt(pos) == '-') pos++;
            if (src.startsWith("0x", pos) || src.startsWith("0X", pos)) {
                pos += 2;
                int digits = pos;
                while (pos < src.length() && Character.digit(src.charAt(pos), 16) >= 0) pos++;
                try {
                    long v = Long.parseLong(src.substring(digits, pos), 16);
                    return src.charAt(start) == '-' ? -v : v;
                } catch (NumberFormatException bad) {
                    throw new ExprException(ExprException.OVERFLOW, start, "int literal out of range");
                }
            }
            boolean real = false;
            while (pos < src.length() && Character.isDigit(src.charAt(pos))) pos++;
            if (pos < src.length() && src.charAt(pos) == '.' && pos + 1 < src.length() && Character.isDigit(src.charAt(pos + 1))) {
                real = true;
                pos++;
                while (pos < src.length() && Character.isDigit(src.charAt(pos))) pos++;
            }
            if (pos < src.length() && (src.charAt(pos) == 'e' || src.charAt(pos) == 'E')) {
                real = true;
                pos++;
                if (pos < src.length() && (src.charAt(pos) == '+' || src.charAt(pos) == '-')) pos++;
                while (pos < src.length() && Character.isDigit(src.charAt(pos))) pos++;
            }
            String text = src.substring(start, pos);
            try {
                return real ? (Object) Double.parseDouble(text) : (Object) Long.parseLong(text);
            } catch (NumberFormatException bad) {
                throw new ExprException(real ? ExprException.SYNTAX : ExprException.OVERFLOW, start, "bad number " + text);
            }
        }
    }
}
