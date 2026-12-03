package com.crystalgui.gauntlet.studio;

import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationDocument;
import com.crystalgui.application.ApplicationRegistry;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.app.ClientPortal;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.style.selector.Selector;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import dev.vfyjxf.taffy.geometry.FloatRect;
import org.joml.Vector2f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Finds what a shot names, on the desktop or in an application's window, and says where it is on the game's screen.
 *
 * <pre>{@code
 * StudioElements elements = new StudioElements("wolfquest:quest");
 * Place accept = elements.find("#accept");                          // in the application's window
 * Place row = elements.find("desktop .__app-row__ @ Wolf quest");   // on the desktop, the one showing that text
 * Place frame = elements.find("window");                            // the window itself, title bar included
 * }</pre>
 *
 * <ul>
 *   <li>Places are the game's own pixels, from its top-left.</li>
 *   <li>A name nothing matches, or one with no size, throws {@link StudioFault}: a shot never carries on without it.
 *       Of several, it takes the first in the tree.</li>
 *   <li>Render thread. Each call waits for the documents it reads.</li>
 * </ul>
 */
final class StudioElements {

    /** An element's border box on the screen, and the edges around and inside it, each top, right, bottom, left. */
    record Place(float x, float y, float width, float height, float[] margin, float[] border, float[] padding,
                 boolean hovered) {

        float centreX() {
            return x + width / 2f;
        }

        float centreY() {
            return y + height / 2f;
        }

        /** From {@code originX, originY}, a picture's corner. */
        JsonObject json(int originX, int originY) {
            JsonObject out = new JsonObject();
            out.add("x", new JsonPrimitive(x - originX));
            out.add("y", new JsonPrimitive(y - originY));
            out.add("width", new JsonPrimitive(width));
            out.add("height", new JsonPrimitive(height));
            out.add("margin", edges(margin));
            out.add("border", edges(border));
            out.add("padding", edges(padding));
            return out;
        }

        private static JsonArray edges(float[] of) {
            JsonArray out = new JsonArray();
            for (float edge : of) out.add(new JsonPrimitive(edge));
            return out;
        }
    }

    static final String WINDOW = "window";
    private static final String DESKTOP = "desktop ", SHOWING = " @ ", PART = "::part(";

    private final String kind;

    /** @param kind the application whose window a plain name looks in */
    StudioElements(String kind) {
        this.kind = kind;
    }

    Place find(String name) {
        Place found = look(name);
        if (found == null) throw new StudioFault("nothing matches '" + name + "', or it has no size");
        return found;
    }

    /** As {@link #find}, or null where nothing matches yet. */
    @Nullable
    Place look(String name) {
        Place[] found = new Place[1];
        if (name.equals(WINDOW)) {
            CgUiScreen.run(() -> found[0] = at(window(kind), 0f, 0f));
        } else if (name.startsWith(DESKTOP)) {
            String selector = name.substring(DESKTOP.length());
            CgUiScreen.run(() -> found[0] = at(select(CgUiScreen.document(), selector), 0f, 0f));
        } else {
            // A page is drawn in its window's portal, from the portal's corner
            CgUiScreen.run(() -> found[0] = at(portal(kind), 0f, 0f));
            Place portal = found[0];
            ApplicationDocument document = document(kind);
            found[0] = null;
            if (portal == null || document == null) return null;
            document.run(() -> found[0] = at(select(document.document(), name), portal.x(), portal.y()));
        }
        return found[0];
    }

    /** Gives the first element {@code name} matches the theme {@code id}, on its document's thread; false until it's there. */
    boolean setTheme(String name, String id) {
        ApplicationDocument document = document(kind);
        return document != null && document.ask(() -> {
            UIElement found = select(document.document(), name);
            if (found == null) return false;
            found.setTheme(id);
            return true;
        });
    }

    /** Stops every text box in the application's window blinking its caret, so a shot shows it and can hold still. */
    void steadyCarets() {
        ApplicationDocument document = document(kind);
        if (document != null) document.run(() -> steady(document.document()));
    }

    private static void steady(UIElement in) {
        if (in instanceof TextField field) field.setCaretBlinkSeconds(0f);
        for (UIElement child : in.composedChildren()) steady(child);
    }

    /** Whether the pointer is over anything inside the application's window. */
    boolean anythingHovered() {
        ApplicationDocument document = document(kind);
        return document != null && document.ask(() -> {
            UIElement over = document.document().input().hoverTarget();
            return over != null && over.isHovered();
        });
    }

    /** Whether anything in the application or on the desktop has a transition running, or waiting out its delay. */
    boolean transitioning() {
        boolean[] found = new boolean[1];
        CgUiScreen.run(() -> found[0] = CgUiScreen.document().styles().isTransitioning());
        ApplicationDocument document = document(kind);
        return found[0] || document != null && document.ask(() -> document.document().styles().isTransitioning());
    }

    /** {@code kind}'s window, on the desktop's thread; null while it has none. */
    @Nullable
    static WindowFrame window(String kind) {
        Desktop desktop = CgUiScreen.desktop();
        if (desktop == null) return null;
        String wears = WindowFrame.applicationClass(kind);
        for (WindowFrame frame : desktop.windowManager().windows()) {
            if (frame.hasClass(wears) && !frame.content().hasClass(Desktop.LOADING_CLASS)) return frame;
        }
        return null;
    }

    /** Where {@code kind}'s window shows its page, on the desktop's thread; null until it does. */
    @Nullable
    static ClientPortal portal(String kind) {
        WindowFrame frame = window(kind);
        return frame == null ? null : portalIn(frame.content());
    }

    @Nullable
    private static ClientPortal portalIn(UIElement root) {
        if (root instanceof ClientPortal portal) return portal;
        for (UIElement child : root.composedChildren()) {
            ClientPortal found = portalIn(child);
            if (found != null) return found;
        }
        return null;
    }

    /** The document {@code kind} runs in; null while it isn't running. */
    @Nullable
    static ApplicationDocument document(String kind) {
        Application running = running(kind);
        return running == null ? null : applications().documentOf(running);
    }

    @Nullable
    static Application running(String kind) {
        ApplicationRegistry applications = applications();
        for (Application application : applications.running()) {
            if (applications.kindOf(application).id().equals(kind)) return application;
        }
        return null;
    }

    static ApplicationRegistry applications() {
        return CgUiScreen.desktop().applications();
    }

    @Nullable
    private static UIElement select(UIDocument document, String name) {
        int showing = name.indexOf(SHOWING);
        String selector = showing < 0 ? name : name.substring(0, showing);
        String text = showing < 0 ? null : name.substring(showing + SHOWING.length());
        // A selector never matches a part on its own: find the host, then its part by name
        int part = selector.indexOf(PART);
        if (part < 0) return first(document, Selector.parse(selector), text);
        String wanted = selector.substring(part + PART.length(), selector.indexOf(')', part)).trim();
        // Every host, not the first: the app's own containers can match too, such as its page's scroller view
        return withPart(document, Selector.parse(selector.substring(0, part)), text, wanted);
    }

    @Nullable
    private static UIElement withPart(UIElement in, Selector host, @Nullable String text, String wanted) {
        if (host.matches(in) && in.box() != null && (text == null || text(in).contains(text))) {
            UIElement found = part(in, in, wanted);
            if (found != null) return found;
        }
        for (UIElement child : in.composedChildren()) {
            UIElement found = withPart(child, host, text, wanted);
            if (found != null) return found;
        }
        return null;
    }

    @Nullable
    private static UIElement part(UIElement host, UIElement in, String wanted) {
        for (UIElement child : in.composedChildren()) {
            String names = child.partName();
            Box box = child.box();
            if (names != null && child.shadowHost() == host && box != null && box.width() > 0f && box.height() > 0f
                    && Arrays.asList(names.trim().split("\\s+")).contains(wanted)) return child;
            UIElement found = part(host, child, wanted);
            if (found != null) return found;
        }
        return null;
    }

    // The flat tree, a widget's own parts too: querySelector stops at a widget
    @Nullable
    private static UIElement first(UIElement in, Selector selector, @Nullable String text) {
        if (selector.matches(in) && in.box() != null && (text == null || text(in).contains(text))) return in;
        for (UIElement child : in.composedChildren()) {
            UIElement found = first(child, selector, text);
            if (found != null) return found;
        }
        return null;
    }

    private static String text(UIElement in) {
        List<String> out = new ArrayList<>();
        collect(in, out);
        return String.join(" ", out);
    }

    private static void collect(UIElement in, List<String> out) {
        if (in instanceof UIText text) out.add(text.getText());
        else if (in instanceof Button button) out.add(button.getText());
        for (UIElement child : in.composedChildren()) collect(child, out);
    }

    /** On its document's thread: {@code element}'s place, its document's corner at {@code originX, originY}. */
    @Nullable
    private static Place at(@Nullable UIElement element, float originX, float originY) {
        Box box = element == null ? null : element.box();
        if (box == null || !(box.width() > 0f) || !(box.height() > 0f)) return null;
        Vector2f from = Transform2D.apply(box.localToWorld(), 0f, 0f, new Vector2f());
        Vector2f to = Transform2D.apply(box.localToWorld(), box.width(), box.height(), new Vector2f());
        float scale = box.zoom();
        return new Place(originX + from.x, originY + from.y, to.x - from.x, to.y - from.y,
                edges(box.margin(), scale), edges(box.border(), scale), edges(box.padding(), scale),
                hovered(element));
    }

    // A part the mouse ignores, such as a slider's handle, is pointed at whenever its host is
    private static boolean hovered(UIElement element) {
        return element.isHovered()
                || !element.isHitTest() && element.shadowHost() instanceof UIElement host && host.isHovered();
    }

    private static float[] edges(FloatRect of, float scale) {
        return new float[] {of.top * scale, of.right * scale, of.bottom * scale, of.left * scale};
    }
}
