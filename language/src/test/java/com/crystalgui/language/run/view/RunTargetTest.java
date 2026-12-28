package com.crystalgui.language.run.view;

import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class RunTargetTest {

    private final RunTarget target = new RunTarget();

    /** The one run or chosen last is first, once, and only so many are kept. */
    @Test
    public void recentScriptsAreNewestFirst() {
        target.ran(script("a.js"));
        target.choose(script("b.js"));
        target.ran(script("a.js"));
        assertEquals(List.of(script("a.js"), script("b.js")), target.recent());
        for (int i = 0; i < 30; i++) target.ran(script(i + ".js"));
        assertEquals(10, target.recent().size());
        assertEquals("choosing outlives being recent", script("b.js"), target.chosen());
    }

    @Test
    public void aFailureLastsUntilTheScriptRuns() {
        target.failed(script("a.js"), RunTarget.Failure.COMPILE);
        assertEquals(RunTarget.Failure.COMPILE, target.failureOf(script("a.js")));
        target.ran(script("a.js"));
        assertNull(target.failureOf(script("a.js")));
    }

    @Test
    public void itFollowsItsFile() {
        target.choose(script("a.js"));
        target.failed(script("a.js"), RunTarget.Failure.RUN);
        target.retarget(script("a.js"), script("b.js"));
        assertEquals(script("b.js"), target.chosen());
        assertEquals(List.of(script("b.js")), target.recent());
        assertEquals(RunTarget.Failure.RUN, target.failureOf(script("b.js")));

        target.forget(script("b.js"));
        assertNull("deleted, Run follows the file in front again", target.chosen());
        assertEquals(List.of(), target.recent());
    }

    private static Resource script(String name) {
        return Resource.of(CgPath.of("project", name));
    }
}
