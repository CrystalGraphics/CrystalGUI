package com.crystalgui.fs;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * A file's version: what its bytes are. A save names the one it started from, and two copies with the same one
 * hold the same file.
 *
 * <pre>{@code
 * String version = ContentHash.of(bytes);
 *
 * ContentHash hash = new ContentHash();   // a file read in pieces
 * hash.add(first).add(second);
 * String same = hash.value();
 * }</pre>
 */
public final class ContentHash {

    private final MessageDigest digest;

    public ContentHash() {
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    public static String of(byte[] content) {
        return new ContentHash().add(content).value();
    }

    public ContentHash add(byte[] piece) {
        digest.update(piece);
        return this;
    }

    /** 32 hex characters. Ends this hash: add nothing afterwards. */
    public String value() {
        byte[] sum = digest.digest();
        StringBuilder out = new StringBuilder(32);
        for (int i = 0; i < 16; i++) {
            out.append(Character.forDigit((sum[i] >> 4) & 0xF, 16)).append(Character.forDigit(sum[i] & 0xF, 16));
        }
        return out.toString();
    }
}
