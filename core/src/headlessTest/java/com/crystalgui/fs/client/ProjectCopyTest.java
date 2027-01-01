package com.crystalgui.fs.client;

import com.crystalgui.fs.protocol.FsMessages.ProjectDelta;
import com.crystalgui.fs.protocol.FsMessages.Removed;
import com.crystalgui.fs.protocol.FsMessages.TreeEntry;
import org.junit.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;

/** What the client asked for shows at once, and the server's word replaces it. */
public class ProjectCopyTest {

    private final ProjectCopy copy = new ProjectCopy("p");
    private final Object request = new Object();

    public ProjectCopyTest() {
        copy.apply(new ProjectDelta("p", "e", 1, true, List.of(folder("dir"), file("dir/a")), List.of()));
    }

    private static TreeEntry file(String path) {
        return new TreeEntry(path, false, 1, 0, "h-" + path, "");
    }

    private static TreeEntry folder(String path) {
        return new TreeEntry(path, true, 0, 0, "", "");
    }

    private List<String> all() {
        return copy.all().stream().map(TreeEntry::path).collect(Collectors.toList());
    }

    @Test
    public void aRefusedRemovalComesBack() {
        for (TreeEntry each : copy.subtree("dir")) copy.expect(request, each.path(), null);
        assertEquals(List.of(), all());
        copy.refuse(request);
        assertEquals(List.of("dir", "dir/a"), all());
    }

    @Test
    public void theDeltaTakesOverFromWhatWasExpected() {
        copy.expect(request, "dir/b", file("dir/b"));
        assertEquals(2, copy.children("dir").size());
        copy.confirm(request);
        // The server named it otherwise: what it says stands
        copy.apply(new ProjectDelta("p", "e", 2, false, List.of(file("dir/B")), List.of(new Removed("dir/a", ""))));
        assertEquals(List.of("dir", "dir/B"), all());
    }

    @Test
    public void aHashArrivingForAFileSentWithoutIsNoChange() {
        TreeEntry unread = new TreeEntry("dir/big", false, 9, 5, "", "");
        copy.apply(new ProjectDelta("p", "e", 2, false, List.of(unread), List.of()));
        int shape = copy.shape();

        assertEquals(List.of(), copy.apply(new ProjectDelta("p", "e", 3, false,
                List.of(new TreeEntry("dir/big", false, 9, 5, "h", "")), List.of())));
        assertEquals("no file came or went", shape, copy.shape());

        // Without both hashes, the time says it was written
        copy.apply(new ProjectDelta("p", "e", 4, false, List.of(unread), List.of()));
        assertEquals(1, copy.apply(new ProjectDelta("p", "e", 5, false,
                List.of(new TreeEntry("dir/big", false, 9, 6, "h2", "")), List.of())).size());
    }
}
