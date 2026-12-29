package com.crystalgui.fs.protocol;

import com.crystalgraphics.serialization.CgCodec;

/**
 * One request of the workspace protocol: its name on the wire, and the types of its arguments and answer.
 *
 * <pre>{@code
 * calls.send(FsMethods.STAT, new FsMessages.PathRequest(path));   // client
 * router.file(FsMethods.STAT, request -> ...);                    // server
 * }</pre>
 */
public record FsMethod<A, R>(String name, CgCodec<A> args, CgCodec<R> result) {
}
