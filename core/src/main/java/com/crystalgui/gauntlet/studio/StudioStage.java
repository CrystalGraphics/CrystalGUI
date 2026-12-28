package com.crystalgui.gauntlet.studio;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.template.UiTemplates;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyDisplay;

import java.util.ArrayList;
import java.util.List;

/**
 * The applications a picture with no application of its own is taken in: a lane each, so a batch shows several at once.
 * A lane's page is the UI document its shot sends, and its sheets are its own.
 *
 * <pre>{@code
 * StudioStage lane = StudioStage.lane(2);   // made the first time, then installed by whoever opens it
 * lane.document(json);                      // before it opens: each launch shows the newest
 * lane.sheet("studio:stage")                // "studio:stage-2": where the shot's CSS for the stage goes
 * }</pre>
 *
 * <p>An element with the class {@value #SHADOW} keeps its children in its shadow tree, not its light tree, and one with
 * {@value #SCOPED} has the lane's {@code studio:scoped} sheet in its shadow root, as Java gives a widget a scoped
 * stylesheet: a document can say neither itself.</p>
 *
 * <p>A {@code text} with the class {@value #SVG} is SVG markup, and the {@code svg} it describes stands in its place.</p>
 *
 * <p>A {@code tooltip} in a document is the tooltip of the element holding it, shown by pointing there, with the
 * tooltip's classes. One with the class {@value #SHOWN} stands where it is instead. Its text is
 * {@code label|shortcut|description}, the last two optional.</p>
 */
final class StudioStage {

    static final String SHADOW = "studio-shadow", SCOPED = "studio-scoped", SHOWN = "studio-tooltip-shown",
            SVG = "studio-svg";
    private static final String SHEET = "studio:stage", SCOPED_SHEET = "studio:scoped";

    // Threads: guarded by the class
    private static final List<StudioStage> LANES = new ArrayList<>();

    final ApplicationKind kind;
    private final String suffix;
    private volatile String document = "";
    /** The document the page on screen was made from. */
    private volatile String shown;

    private StudioStage(int lane) {
        suffix = lane == 0 ? "" : "-" + lane;
        // Routes, not content(): a page shown with content() doesn't get its kind's sheet
        kind = ApplicationKind.define("crystalgui:studio-stage" + suffix)
                .title("Studio")
                // Larger than any shot's window: every shot sizes it, and a first layout in less room warns that it overflows
                .window(w -> w.size(960f, 720f))
                .sheet(SHEET + suffix)
                .routes(r -> r.page("main", app -> new Page(this)))
                .start("main")
                .build();
    }

    static synchronized StudioStage lane(int lane) {
        while (LANES.size() <= lane) LANES.add(new StudioStage(LANES.size()));
        return LANES.get(lane);
    }

    /** The newest document's page, for a tree of its own rather than a window. */
    UIElement page() {
        return new Page(this);
    }

    /** This lane's id for a sheet a shot names, or the name itself when it isn't one of the stage's. */
    String sheet(String named) {
        return named.equals(SHEET) || named.equals(SCOPED_SHEET) ? named + suffix : named;
    }

    void document(String json) {
        shown = null;
        document = json;
    }

    /** Whether the page on screen is the newest document's, not one an earlier shot left. */
    boolean current() {
        return document.equals(shown);
    }

    private static final class Page extends UIElement {
        Page(StudioStage lane) {
            String made = lane.document;
            UIElement root = UiTemplates.parse(made, "the studio's stage").inflate();
            shadow(root, lane.sheet(SCOPED_SHEET));
            tooltips(root);
            UIElement page = svgs(root);
            append(page);
            set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
            // The studio's own frame around a shot: a column whatever starting values it has
            layout(l -> l.display(TaffyDisplay.FLEX).flexDirection(FlexDirection.COLUMN));
            lane.shown = made;
        }

        /** {@code element} with every svg in it drawn; what stands in its own place. */
        private static UIElement svgs(UIElement element) {
            if (element instanceof UIText markup && markup.hasClass(SVG)) {
                SvgElement svg = SvgElement.parse(markup.getText());
                if (svg == null) throw new StudioFault("a stage's svg isn't SVG");
                return svg;
            }
            for (UIElement child : new ArrayList<>(element.children())) {
                UIElement drawn = svgs(child);
                if (drawn == child) continue;
                int at = element.indexOf(child);
                element.remove(child);
                element.insertAt(at, drawn);
            }
            return element;
        }

        private static void tooltips(UIElement element) {
            for (UIElement child : new ArrayList<>(element.children())) tooltips(child);
            if (!(element instanceof Tooltip tooltip)) return;
            String[] said = tooltip.getBaseText().split("\\|", 3);
            tooltip.setText(said[0])
                    .setShortcut(said.length > 1 ? said[1] : null)
                    .setDescription(said.length > 2 ? said[2] : null);
            if (tooltip.hasClass(SHOWN)) {
                tooltip.presentInline().setState(Tooltip.OPEN_STATE, true);
                return;
            }
            UIElement anchor = element.parentElement();
            anchor.remove(tooltip);
            anchor.whileConnected(() -> {
                Tooltip attached = Tooltip.attach(anchor, tooltip.getBaseText())
                        .setShortcut(tooltip.getShortcut())
                        .setDescription(tooltip.getDescription());
                for (String name : tooltip.classes()) attached.addClass(name);
                return attached::detach;
            });
        }

        private static void shadow(UIElement element, String scoped) {
            for (UIElement child : new ArrayList<>(element.children())) shadow(child, scoped);
            if (element.hasClass(SCOPED)) {
                element.whileConnected(() -> {
                    StyleSheet sheet = StyleSheetRegistry.of(scoped);
                    StyleEngine styles = element.document().styles();
                    styles.addStylesheet(sheet, element.shadowRoot());
                    return () -> styles.removeStylesheet(sheet, element.shadowRoot());
                });
            }
            if (!element.hasClass(SHADOW)) return;
            ShadowRoot root = element.attachShadow();
            for (UIElement child : new ArrayList<>(element.children())) root.append(child);
        }
    }
}
