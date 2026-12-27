package com.crystalgui.html.view;

import com.crystalgui.core.CrystalGuiCore;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

import javax.annotation.Nullable;

/** Opens a web page in the user's browser. */
public final class WebLink {

    private WebLink() {
    }

    /** {@code address} as a page a browser may be given, or null: a file, a script and anything else a document can name are none. */
    @Nullable
    public static URI of(String address) {
        try {
            URI uri = new URI(address.trim());
            String scheme = uri.getScheme();
            return uri.getHost() != null && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) ? uri : null;
        } catch (URISyntaxException wrong) {
            return null;
        }
    }

    /** The system's own opener, as Minecraft does: AWT, which has one too, is off while the game runs. */
    public static void open(URI page) {
        String system = System.getProperty("os.name", "").toLowerCase(Locale.ROOT), address = page.toASCIIString();
        ProcessBuilder opener = system.contains("win") ? new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", address)
                : new ProcessBuilder(system.contains("mac") ? "open" : "xdg-open", address);
        try {
            opener.start();
        } catch (IOException failed) {
            CrystalGuiCore.LOGGER.warn("[cgui] no browser for {}: {}", address, failed.getMessage());
        }
    }
}
