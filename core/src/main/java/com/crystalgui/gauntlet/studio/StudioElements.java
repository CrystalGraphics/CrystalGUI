package com.crystalgui.gauntlet.studio;

import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationDocument;
import com.crystalgui.application.ApplicationRegistry;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.app.ClientPortal;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.style.selector.Selector;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.game.FluidView;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.game.PictureView;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import dev.vfyjxf.taffy.geometry.FloatRect;
import org.joml.Vector2f;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Finds what a shot names, on the desktop or in an application's window, and says where it is on the game's screen.
 *
 * <pre>{@code
 * StudioElements elements = new StudioElements(application);
 * Place accept = elements.find("#accept");                          // in the application's window
 * Place row = elements.find("desktop .launcher-row @ Wolf quest");   // on the desktop, the one showing that text
 * Place frame = elements.find("window");                            // the window itself, title bar included
 * }</pre>
 *
 * <ul>
 *   <li>Places are the game's own pixels, from its top-left.</li>
 *   <li>A name nothing matches, or one with no size, throws {@link StudioFault}: a shot never carries on without it.
 *       Of several, it takes the first in the tree.</li>
 *   <li>Render thread. Each call waits for the documents it reads.</li>
 *   <li>One instance's: two of one kind, as a batch opens, each have their own.</li>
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
    static final String DESKTOP = "desktop ";
    private static final String SHOWING = " @ ", PART = "::part(";

    @Nullable
    private final Application application;

    /** @param application whose window a plain name looks in; null for the desktop alone */
    StudioElements(@Nullable Application application) {
        this.application = application;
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
            CgUiScreen.run(() -> found[0] = at(window(), 0f, 0f));
        } else if (name.startsWith(DESKTOP)) {
            String selector = name.substring(DESKTOP.length());
            CgUiScreen.run(() -> found[0] = at(select(CgUiScreen.document(), selector), 0f, 0f));
        } else {
            // A page is drawn in its window's portal, from the portal's corner
            CgUiScreen.run(() -> found[0] = at(portal(), 0f, 0f));
            Place portal = found[0];
            ApplicationDocument document = document();
            found[0] = null;
            if (portal == null || document == null) return null;
            document.run(() -> found[0] = at(select(document.document(), name), portal.x(), portal.y()));
        }
        return found[0];
    }

    /**
     * Whether something only the game draws (an item, an entity, a block, a fluid) is in this part of the screen: what
     * a host with no game can only stand in for.
     */
    boolean showsGame(int left, int top, int width, int height) {
        ApplicationDocument document = document();
        if (document == null) return false;
        Place[] portal = new Place[1];
        CgUiScreen.run(() -> portal[0] = at(portal(), 0f, 0f));
        return portal[0] != null && document.ask(() -> gameIn(document.document(), portal[0].x(), portal[0].y(), left, top,
                left + width, top + height));
    }

    private static boolean gameIn(UIElement in, float originX, float originY, int left, int top, int right, int bottom) {
        if (in instanceof ItemView || in instanceof PictureView || in instanceof FluidView) {
            Place at = at(in, originX, originY);
            if (at != null && at.x() < right && at.x() + at.width() > left && at.y() < bottom && at.y() + at.height() > top) {
                return true;
            }
        }
        for (UIElement child : in.composedChildren()) {
            if (gameIn(child, originX, originY, left, top, right, bottom)) return true;
        }
        return false;
    }

    /** Gives the first element {@code name} matches the theme {@code id}, on its document's thread; false until it's there. */
    boolean setTheme(String name, String id) {
        ApplicationDocument document = document();
        return document != null && document.ask(() -> {
            UIElement found = select(document.document(), name);
            if (found == null) return false;
            found.setTheme(id);
            return true;
        });
    }

    /** Moves the animation clock of the svg {@code name} chooses to {@code seconds}. */
    boolean setSvgTime(String name, float seconds) {
        ApplicationDocument document = document();
        return document != null && document.ask(() -> {
            if (!(select(document.document(), name) instanceof SvgElement svg)) return false;
            svg.setCurrentTime(seconds);
            return true;
        });
    }

    boolean setDrawing(String name, String markup) {
        ApplicationDocument document = document();
        return document != null && document.ask(() -> {
            if (!(select(document.document(), name) instanceof SvgElement svg)) return false;
            try {
                Path file = Files.createTempFile("studio-drawing", ".svg");
                Files.write(file, markup.getBytes(StandardCharsets.UTF_8));
                svg.src(file.toString());
                file.toFile().deleteOnExit();
            } catch (IOException problem) {
                throw new UncheckedIOException(problem);
            }
            return true;
        });
    }

    boolean transition(String name, String className, boolean scoped) {
        ApplicationDocument document = document();
        return document != null && document.ask(() -> {
            UIElement found = select(document.document(), name);
            if (found == null) return false;
            Runnable toggle = () -> {
                if (found.hasClass(className)) found.removeClass(className);
                else found.addClass(className);
            };
            // As Java does: panel.startViewTransition(...), for an element with view-transition-scope: all
            if (scoped) found.startViewTransition(toggle);
            else found.document().startViewTransition(toggle);
            return true;
        });
    }

    /** Gives the text box {@code name} chooses its emoji button. */
    boolean showEmojiButton(String name) {
        ApplicationDocument document = document();
        return document != null && document.ask(() -> {
            if (!(select(document.document(), name) instanceof TextField field)) return false;
            field.setEmojiButton(true);
            return true;
        });
    }

    /**
     * What a picture of this would be made of, as {@link StudioNumbers}: the application's document, and its window on
     * the desktop. With no window of its own, the whole desktop.
     */
    String numbers() {
        StringBuilder out = new StringBuilder();
        CgUiScreen.run(() -> {
            WindowFrame frame = window();
            StudioNumbers.write(out, "desktop", CgUiScreen.document(), frame == null ? CgUiScreen.document() : frame);
        });
        ApplicationDocument document = document();
        if (document != null) document.run(() -> StudioNumbers.write(out, "app", document.document(), document.document()));
        return out.toString();
    }

    /** Stops every text box in the application's window blinking its caret, so a shot shows it and can hold still. */
    void steadyCarets() {
        ApplicationDocument document = document();
        if (document != null) document.run(() -> steady(document.document()));
    }

    private static void steady(UIElement in) {
        if (in instanceof TextField field) field.setCaretBlinkSeconds(0f);
        for (UIElement child : in.composedChildren()) steady(child);
    }

    /** Whether the pointer is over anything inside the application's window. */
    boolean anythingHovered() {
        ApplicationDocument document = document();
        return document != null && document.ask(() -> {
            UIElement over = document.document().input().hoverTarget();
            return over != null && over.isHovered();
        });
    }

    /** Whether anything in the application or on the desktop has a transition running, or waiting out its delay. */
    boolean transitioning() {
        boolean[] found = new boolean[1];
        CgUiScreen.run(() -> found[0] = CgUiScreen.document().styles().isTransitioning());
        ApplicationDocument document = document();
        return found[0] || document != null && document.ask(() -> document.document().styles().isTransitioning());
    }

    /** Its window, on the desktop's thread; null while it has none. */
    @Nullable
    WindowFrame window() {
        if (application == null) return null;
        WindowFrame frame = DesktopApplicationHost.windowOf(application);
        return frame == null || frame.content().hasState(Desktop.LOADING_STATE) ? null : frame;
    }

    /** Where its window shows its page, on the desktop's thread; null until it does. */
    @Nullable
    ClientPortal portal() {
        WindowFrame frame = window();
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

    /** The document it runs in; null for the desktop alone. */
    @Nullable
    ApplicationDocument document() {
        return application == null ? null : applications().documentOf(application);
    }

    /** The first running instance of {@code kind}, or null. */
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
