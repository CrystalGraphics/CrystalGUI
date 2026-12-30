package com.crystalgui.html.element;

import com.crystalgui.core.data.PageLink;
import com.crystalgui.html.element.form.HtmlBar;
import com.crystalgui.html.element.form.HtmlInput;
import com.crystalgui.html.element.media.HtmlImage;
import com.crystalgui.html.element.media.HtmlMedia;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.ui.dom.TextPlace;
import com.crystalgui.ui.dom.TextReader;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Makes elements from a page's tree.
 *
 * <pre>{@code
 * HtmlElementFactory factory = new HtmlElementFactory(host);
 * UIElement list = factory.create(HtmlParser.fragment("<ul><li>one").first("ul"));   // with everything in it
 * }</pre>
 *
 * <p>They look like a page only in an {@link com.crystalgui.html.view.HtmlView}, whose sheets say how.</p>
 */
public final class HtmlElementFactory {

    private final HtmlHost host;
    private final BiFunction<HtmlNode, UIElement, UIElement> finish;
    private final Map<HtmlNode, UIElement> made = new IdentityHashMap<>();

    public HtmlElementFactory(HtmlHost host) {
        this(host, (node, element) -> element);
    }

    /** @param finish given each element with everything in it, and answers what goes in the page for it: itself, or one around it */
    public HtmlElementFactory(HtmlHost host, BiFunction<HtmlNode, UIElement, UIElement> finish) {
        this.host = host;
        this.finish = finish;
    }

    /** What stands for {@code node} in the page, or null where nothing does. */
    @Nullable
    public UIElement made(HtmlNode node) {
        return made.get(node);
    }

    /** {@code node} has taken the place of {@code before}, or of nothing where that is null; its element is the same. */
    void moved(@Nullable HtmlNode before, HtmlNode node) {
        UIElement element = made.remove(before);
        if (element != null) made.put(node, element);
    }

    /** Forgets {@code node} and all that is in it. */
    void forget(HtmlNode node) {
        made.remove(node);
        for (HtmlNode each : node.children()) forget(each);
    }

    /** Forgets every page made so far. */
    public void clear() {
        made.clear();
    }

    /** The element of {@code node} and all that is in it, or null for what shows nothing: a comment, a script. */
    @Nullable
    public UIElement create(HtmlNode node) {
        UIElement element = make(node);
        if (element == null) return null;
        element = finish.apply(node, element);
        made.put(node, element);
        return element;
    }

    @Nullable
    private UIElement make(HtmlNode node) {
        if (node.kind() == HtmlNode.Kind.TEXT) return UIText.node(node.text());
        if (node.kind() != HtmlNode.Kind.ELEMENT) return null;
        if (node.space() == HtmlNode.Space.SVG && node.name().equals("svg")) {
            return SvgElement.parse(node.markup());
        }
        switch (node.name()) {
            case "img", "image" -> {
                return image(node);
            }
            case "video", "audio" -> {
                return styled(new HtmlMedia(node, host));
            }
            case "linkcard" -> {
                return styled(new HtmlLinkCard(node, host));
            }
            case "iframe" -> {
                // A frame of a file or of nothing stays an empty box
                if (HtmlLinkCard.framed(node) != null) return styled(new HtmlLinkCard(node, host));
            }
            case "object", "embed" -> {
                // One that is not a picture shows what is in it
                if (HtmlImage.shows(node)) return styled(new HtmlImage(node, host));
            }
            case "input" -> {
                HtmlInput input = styled(new HtmlInput(node));
                if ("file".equalsIgnoreCase(node.attribute("type"))) {
                    input.append(create(HtmlNode.element("button").append(HtmlNode.text("Choose File"))));
                    input.append(UIText.node(" No file chosen"));
                }
                return input;
            }
            case "progress", "meter" -> {
                return styled(new HtmlBar(node));
            }
            case "details" -> {
                return details(node);
            }
            case "br" -> {
                HtmlElement line = new HtmlElement(node);
                line.append(UIText.node("\n"));
                line.html().style();
                return line;
            }
            case "script", "style", "title", "meta", "link", "base", "template", "noscript", "textarea" -> {
                HtmlElement silent = new HtmlElement(node);
                if (node.name().equals("textarea") && !node.text().isEmpty()) silent.append(UIText.node(node.text()));
                silent.html().style();
                return silent;
            }
            default -> {
            }
        }
        HtmlElement made = new HtmlElement(node);
        made.html().style();
        if (node.is("a")) link(made);
        if (node.is("label")) label(made, node);
        fill(made, node.children());
        if (node.is("select")) choose(node);
        return made;
    }

    /** Marks the choice a closed {@code <select>} shows: the last that is selected, or the first that can be. */
    private void choose(HtmlNode select) {
        List<HtmlNode> options = new ArrayList<>();
        every(select, "option", options);
        HtmlNode chosen = null;
        for (HtmlNode each : options) if (each.attribute("selected") != null) chosen = each;
        for (int i = 0; chosen == null && i < options.size(); i++) if (options.get(i).attribute("disabled") == null) chosen = options.get(i);
        if (chosen != null && made.get(chosen) instanceof HtmlElement shown) shown.addClass("-html-chosen");
    }

    private static void every(HtmlNode in, String tag, List<HtmlNode> out) {
        for (HtmlNode each : in.children()) {
            if (each.is(tag)) out.add(each);
            every(each, tag, out);
        }
    }

    /** A click on a label is one on its control: the one it names, or the first in it. */
    private void label(HtmlElement label, HtmlNode node) {
        label.events.getGroup(MouseEvent.Up.class).connect(event -> {
            if (event.getButtonId() != 0 || !event.isWasPressTarget() || event.getTarget() instanceof HtmlInput) return;
            HtmlNode top = node;
            while (top.parent() != null) top = top.parent();
            String id = node.attribute("for");
            List<HtmlNode> inputs = new ArrayList<>();
            every(id == null ? node : top, "input", inputs);
            for (HtmlNode each : inputs) {
                if (id != null && !id.equals(each.attribute("id"))) continue;
                if (made.get(each) instanceof HtmlInput input) input.press();
                return;
            }
        });
    }

    private static <T extends UIElement & HtmlTag> T styled(T made) {
        made.html().style();
        return made;
    }

    /** Appends an element for each of {@code nodes} that has one. */
    public void fill(UINode parent, List<HtmlNode> nodes) {
        boolean text = false;
        for (HtmlNode each : nodes) {
            UIElement made = create(each);
            if (made == null) continue;
            text |= made.isTextNode();
            parent.append(made);
        }
        if (parent instanceof HtmlElement element) element.holdsText(text);
    }

    private UIElement image(HtmlNode node) {
        if (HtmlImage.address(node, host) == null) return words(node);
        HtmlImage picture = styled(new HtmlImage(node, host));
        picture.onFailed(() -> {
            UINode in = picture.parent();
            if (in == null || made.get(node) != picture) return;
            UIElement words = finish.apply(node, words(node));
            in.insertAt(in.children().indexOf(picture), words);
            in.remove(picture);
            made.put(node, words);
        });
        return picture;
    }

    /** What stands for a picture that has nothing to load or can't be read: its {@code alt}. */
    private static UIElement words(HtmlNode node) {
        HtmlElement words = new HtmlElement(node);
        words.html().style();
        String alt = node.attribute("alt");
        if (alt != null && !alt.isEmpty()) words.append(UIText.node(alt));
        words.addClass("-html-no-picture");
        return words;
    }

    private UIElement details(HtmlNode node) {
        HtmlDetails details = new HtmlDetails(node);
        details.html().style();
        boolean summarised = false;
        for (HtmlNode each : node.children()) {
            UIElement made = create(each);
            if (made == null) continue;
            if (!summarised && each.is("summary")) {
                details.summary(made);
                summarised = true;
            }
            details.append(made);
        }
        if (!summarised) {
            UIElement words = create(HtmlNode.element("summary").append(HtmlNode.text("Details")));
            details.summary(words);
            details.insertAt(0, words);
        }
        return details;
    }

    private void link(HtmlElement link) {
        link.link = new PageLink() {
            @Override
            public String address() {
                String address = link.attribute("href");
                return address == null ? "" : address;
            }

            @Override
            public String title() {
                return TextReader.read(TextPlace.of(link, 0), TextPlace.of(link, link.composedChildren().size())).trim();
            }

            @Override
            public void open() {
                host.open(address());
            }
        };
        link.events.getGroup(MouseEvent.Up.class).connect(event -> {
            String address = link.attribute("href");
            if (address == null || event.getButtonId() != 0 || !event.isWasPressTarget()) return;
            // A drag that selected words of the link is not a click on it
            if (link.document().input().releaseEndedDrag()) return;
            host.open(address);
            event.stopPropagation();
        });
        link.events.getGroup(MouseEvent.Enter.class).connect(event -> host.over(link.attribute("href")));
        link.events.getGroup(MouseEvent.Leave.class).connect(event -> host.over(null));
    }
}
