package com.crystalgui.headless;

import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.net.protocol.CgProtocolErrors;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgui.fs.client.ProjectCopy;
import com.crystalgui.fs.client.Workspace;
import com.crystalgui.fs.protocol.FsMethods;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

/** A project's first read can outlast a request's deadline, so following it asks again. */
public class ProjectFollowTest {

    @Test
    public void aTimedOutSubscribeIsAskedAgain() {
        List<Consumer<String>> subscribes = new ArrayList<>();
        Workspace workspace = Workspace.over((method, args, onResult, onError) -> {
            if (FsMethods.SUBSCRIBE.name().equals(method)) subscribes.add(onError);
        }, (method, handler) -> { }, CgPlainOps.INSTANCE);

        CgReply<ProjectCopy> reply = workspace.follow("notes");
        subscribes.get(0).accept(CgProtocolErrors.TIMEOUT);

        assertEquals(2, subscribes.size());
        assertFalse("still waiting, rather than failed", reply.isDone());
    }
}
