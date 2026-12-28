package com.crystalgui.fs.server;

import com.crystalgui.fs.protocol.FsError;

/** A request the binding will not serve, with the {@link FsError} code saying why. */
final class FsRefusal extends RuntimeException {

    FsRefusal(String code, String detail) {
        super(code + " " + detail, null, false, false);
    }
}
