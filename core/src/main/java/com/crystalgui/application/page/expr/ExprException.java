package com.crystalgui.application.page.expr;

/**
 * An expression refused, at parse or at evaluation, with what is wrong and where. A page shows a binding that throws
 * as its slot's fallback and counts it; a document that does not parse is refused naming its node.
 *
 * <pre>{@code
 * try {
 *     Expr.parse("gold +");
 * } catch (ExprException e) {
 *     e.code();       // "syntax"
 *     e.position();   // 6: where in the source
 * }
 * }</pre>
 */
public final class ExprException extends RuntimeException {

    /** A source that does not parse. */
    public static final String SYNTAX = "syntax";
    /** A name or member that is not there (CEL's {@code no_such_field}). */
    public static final String NO_SUCH_FIELD = "no_such_field";
    /** An operator or function given values it has no meaning for (CEL's {@code no_matching_overload}). */
    public static final String NO_MATCHING_OVERLOAD = "no_matching_overload";
    /** An integer past its range, or a division by zero. */
    public static final String OVERFLOW = "overflow";
    /** A source, a value or an evaluation past its cap. */
    public static final String COST = "cost";

    private final String code;
    private final int position;

    public ExprException(String code, int position, String message) {
        super(message);
        this.code = code;
        this.position = position;
    }

    /** One of {@link #SYNTAX}, {@link #NO_SUCH_FIELD}, {@link #NO_MATCHING_OVERLOAD}, {@link #OVERFLOW}, {@link #COST}. */
    public String code() {
        return code;
    }

    /** Where in the source, from 0; -1 for an evaluation error. */
    public int position() {
        return position;
    }
}
