package com.crystalgui.app.effectgallery;

import com.crystalgui.app.gallery.GalleryKit;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/**
 * A page's samples written in CSS: each sample's declarations become a class's rule in the page's one stylesheet, added
 * to the gallery's document when the page is first shown, and the same text is shown under the sample. What the reader
 * sees is what draws it.
 *
 * <pre>{@code
 * Samples samples = new Samples("strokes", this);
 * card.append(samples.word("Outset", "stroke-color: #2A1060; stroke-width: 3px;"));
 * }</pre>
 */
final class Samples {

    /** The sample word every text tile draws, at a size its effects read at. */
    static final String WORD = "Effect";

    private final String prefix;
    private final StringBuilder css = new StringBuilder();
    private int count;
    private boolean added;

    Samples(String name, UIElement page) {
        this.prefix = "eg-" + name + "-";
        page.onConnected(() -> {
            UIDocument d = page.document();
            if (added || d == null) return;
            added = true;
            d.styles().addStylesheet(StyleSheet.parse(css.toString(), "the Effect Gallery's " + name + " samples"));
        });
    }

    /** An at-rule of this page's sheet, as written. */
    void define(String rule) {
        css.append(rule).append((char) 10);
    }

    /** {@code declarations} as a class of this page's sheet, put on {@code element}; answers the element. */
    <E extends UIElement> E styled(E element, String declarations) {
        String cls = prefix + count++;
        css.append('.').append(cls).append(" { ").append(declarations).append(" }").append((char) 10);
        element.addClass(cls);
        return element;
    }

    /** {@code declarations} on {@code element}'s part {@code part}, captioned, the rule under it: an item's icon. */
    UIElement part(UIElement element, String caption, String part, String declarations) {
        String cls = prefix + count++;
        css.append('.').append(cls).append("::part(").append(part).append(") { ").append(declarations).append(" }")
                .append((char) 10);
        element.addClass(cls);
        return GalleryKit.tile(element, caption, "::part(" + part + ") { " + declarations + " }");
    }

    /** The sample word in {@code declarations}, captioned, its CSS under it. */
    UIElement word(String caption, String declarations) {
        return word(WORD, caption, declarations);
    }

    UIElement word(String text, String caption, String declarations) {
        UIText word = styled(new UIText(text), declarations);
        word.addClass("eg-word");
        return GalleryKit.tile(word, caption, declarations);
    }

    /** An element of the shown size whose {@code overlay} and effects {@code declarations} set: a picture's sample. */
    UIElement picture(String caption, String declarations) {
        return picture(caption, declarations, declarations);
    }

    /** As {@link #picture(String, String)}, showing {@code written} under it where the declarations are too long. */
    UIElement picture(String caption, String declarations, String written) {
        UIElement shown = styled(new UIElement(), declarations);
        shown.addClass("eg-picture");
        return GalleryKit.tile(shown, caption, written);
    }
}
