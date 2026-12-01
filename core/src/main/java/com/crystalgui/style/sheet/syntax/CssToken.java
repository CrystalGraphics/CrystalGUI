package com.crystalgui.style.sheet.syntax;

/** What a token is, as {@link CssTokenizer} reads them. {@link #NUMBER} is also a percentage and a dimension. */
public enum CssToken {
    IDENT,
    /** A name and its {@code (}: {@code rgba(}. {@code url(} is one only before a quoted string. */
    FUNCTION,
    AT_KEYWORD,
    HASH,
    STRING,
    /** A string its line ended before its quote did. */
    BAD_STRING,
    /** A whole unquoted {@code url(...)}. */
    URL,
    BAD_URL,
    NUMBER,
    /** Any other single character. */
    DELIMITER,
    WHITESPACE,
    COMMENT,
    COLON,
    SEMICOLON,
    COMMA,
    LEFT_PARENTHESIS,
    RIGHT_PARENTHESIS,
    LEFT_BRACKET,
    RIGHT_BRACKET,
    LEFT_BRACE,
    RIGHT_BRACE,
    EOF;

    /** Whether it opens a block that {@link #closes} closes. */
    public boolean opens() {
        return this == FUNCTION || this == LEFT_PARENTHESIS || this == LEFT_BRACKET || this == LEFT_BRACE;
    }

    /** Whether it closes a block. */
    public boolean closes() {
        return this == RIGHT_PARENTHESIS || this == RIGHT_BRACKET || this == RIGHT_BRACE;
    }

    /** Whether it separates tokens and is nothing itself. */
    public boolean blank() {
        return this == WHITESPACE || this == COMMENT;
    }
}
