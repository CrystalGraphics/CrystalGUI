package com.crystalgui.widget.game;

import com.crystalgraphics.mc.render.label.CgLabelPicture;
import com.crystalgraphics.mc.render.label.CgLabels;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgui.core.property.Property;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.widget.text.UIText;

/**
 * A line of text drawn by Minecraft in its own font, at its natural size: a container screen's title, pixel for pixel
 * what the game's screen shows.
 *
 * <pre>{@code
 * LabelView title = new LabelView();
 * title.text().set("container.furnace");     // a translation key, as the game titles its furnace
 * title.translated().set(true);
 * title.color().set(0xFF404040);              // vanilla's title grey, no shadow
 * }</pre>
 *
 * <ul>
 *   <li>Sized by its text once Minecraft has measured it, a frame or so after it is set.</li>
 *   <li>Where no host draws labels (the harness, a test), its {@code text} part shows the line in the document's font,
 *       a translation key as the key.</li>
 *   <li>In a {@code .cgui}: {@code "state": {"text": "container.furnace", "translated": true}}.</li>
 * </ul>
 */
public class LabelView extends PictureView {

    public static final Name NAME = Name.of("labelview");
    /** The line in the document's font, where no host draws labels. */
    public static final String TEXT_PART = "text";

    /** Vanilla's container titles: dark grey, no shadow. */
    private static final int TITLE_GREY = 0xFF404040;

    public static final State<LabelView, String> TEXT = State.<LabelView, String>of("text", StateTypes.STRING,
            v -> v.text().get(), (v, t) -> v.text().set(t), "").omittedWhen("")
            .describedAs("The text, or a translation key when translated.");
    public static final State<LabelView, Boolean> TRANSLATED = State.<LabelView, Boolean>of("translated", StateTypes.BOOL,
            v -> v.translated().get(), (v, on) -> v.translated().set(on), false).omittedWhen(false)
            .describedAs("Whether the text is a translation key, shown in the player's language.");
    public static final State<LabelView, Integer> COLOR = State.<LabelView, Integer>of("color", StateTypes.INT,
            v -> v.color().get(), (v, c) -> v.color().set(c), TITLE_GREY).omittedWhen(TITLE_GREY)
            .describedAs("Its colour, ARGB.");
    public static final State<LabelView, Boolean> SHADOW = State.<LabelView, Boolean>of("shadow", StateTypes.BOOL,
            v -> v.shadow().get(), (v, on) -> v.shadow().set(on), false).omittedWhen(false)
            .describedAs("Whether Minecraft draws its shadow.");

    public static final WidgetContract<LabelView> CONTRACT = WidgetContracts.register(
            WidgetContract.of(LabelView.class, "labelview").state(TEXT).state(TRANSLATED).state(COLOR).state(SHADOW).build());

    private final Property<String> text = Property.of("");
    private final Property<Boolean> translated = Property.of(false);
    private final Property<Integer> color = Property.of(TITLE_GREY);
    private final Property<Boolean> shadow = Property.of(false);
    private final UIText fallback = new UIText("");

    @Override
    public Name webDefaultsFor() {
        return NAME;
    }

    public LabelView() {
        super(NAME);
        fallback.set(Attribute.PART, TEXT_PART);
        fallback.setDisplayed(false);
        fallback.setHitTest(false);
        attachShadow().append(fallback);
        text.changed.connect((was, now) -> changed());
        translated.changed.connect((was, now) -> changed());
        color.changed.connect((was, now) -> changed());
        shadow.changed.connect((was, now) -> changed());
    }

    /** The text, or a translation key when {@link #translated}. */
    public Property<String> text() {
        return text;
    }

    public Property<Boolean> translated() {
        return translated;
    }

    /** ARGB. */
    public Property<Integer> color() {
        return color;
    }

    public Property<Boolean> shadow() {
        return shadow;
    }

    // One picture for what it says now: the same handle for the same text, colour and shadow; the text part where no
    // host draws one
    private void changed() {
        String t = text.get();
        boolean none = t == null || t.isEmpty();
        boolean drawn = CgPlatform.get(CgLabels.HOST).absent() == null;
        int argb = color.get() == null ? TITLE_GREY : color.get();
        boolean shade = Boolean.TRUE.equals(shadow.get());
        picture(none || !drawn ? null : Boolean.TRUE.equals(translated.get())
                ? CgLabelPicture.translated(t, argb, shade) : CgLabelPicture.of(t, argb, shade));
        fallback.setText(none ? "" : t);
        fallback.setDisplayed(!none && !drawn);
        notifyStateChanged();
    }
}
