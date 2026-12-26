package com.crystalgui.conformance;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * web-platform-tests at the one version every score is for, in {@code ~/.cache/crystalgui/wpt}: the folder
 * {@code tools/conformance/wpt.py} fetches the same way, so either finds the other's.
 *
 * <pre>{@code
 * Path wpt = WptCheckout.here(progress);   // fetched first, with git, where it isn't that version yet
 * }</pre>
 */
final class WptCheckout {

    private static final String COMMIT = "0a65532a38716077c4d2117ac244a149beb0df71";
    private static final List<String> FOLDERS =
            List.of("css", "svg", "web-animations", "fonts", "images", "resources", "common", "acid");

    static Path here(PrintStream progress) throws IOException, InterruptedException {
        Path home = Path.of(System.getProperty("user.home"), ".cache", "crystalgui", "wpt");
        // Written last by a checkout, so half a download is seen as none
        Path done = home.resolve(".git").resolve("crystalgui-version");
        if (Files.isRegularFile(done) && Files.readString(done, StandardCharsets.UTF_8).trim().equals(COMMIT)) return home;
        progress.println("  Downloading web-platform-tests from github.com, once: about 70 MB, 350 MB on disk.");
        Files.createDirectories(home);
        if (!Files.isDirectory(home.resolve(".git"))) {
            git(home, "init", "-q");
            git(home, "remote", "add", "origin", "https://github.com/web-platform-tests/wpt.git");
            git(home, "config", "core.longpaths", "true");
            git(home, "config", "core.autocrlf", "false");
            git(home, "config", "remote.origin.promisor", "true");
            git(home, "config", "remote.origin.partialclonefilter", "blob:none");
        }
        List<String> sparse = new ArrayList<>(List.of("sparse-checkout", "set"));
        sparse.addAll(FOLDERS);
        git(home, sparse.toArray(String[]::new));
        git(home, "fetch", "-q", "--depth", "1", "--filter=blob:none", "origin", COMMIT);
        git(home, "checkout", "-q", "--detach", COMMIT);
        Files.writeString(done, COMMIT + "\n", StandardCharsets.UTF_8);
        return home;
    }

    private static void git(Path home, String... arguments) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>(List.of("git", "-C", home.toString()));
        command.addAll(List.of(arguments));
        if (new ProcessBuilder(command).inheritIO().start().waitFor() != 0) {
            throw new IOException("git " + arguments[0] + " failed; web-platform-tests needs git to download");
        }
    }
}
