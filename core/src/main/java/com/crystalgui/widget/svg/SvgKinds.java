package com.crystalgui.widget.svg;

import com.crystalgraphics.svg.SvgPictureEngine;
import com.crystalgraphics.platform.CgPlatform;
import java.util.List;

import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElementRegistry;
import com.crystalgui.ui.dom.NodeContract;
import com.crystalgui.ui.dom.KindInfo;

/**
 * Registers the UI type of each SVG tag, so a theme's {@code circle { }} or {@code lineargradient { }} has a type to match.
 * One element class ({@link SvgTwin}) serves every tag but three: the {@code svg}, a foreign object and a style sheet.
 *
 * <pre>{@code
 * SvgKinds.register();     // once, with the other widgets
 * }</pre>
 */
public final class SvgKinds {

    /** The tags a sheet reaches by type; a tag that another widget owns ({@code switch}) is left out. */
    private static final List<String> TAGS = List.of("g", "defs", "symbol", "clippath", "filter", "pattern", "image",
            "marker", "mask", "stop", "use");

    private SvgKinds() {
    }

    /** Registers every SVG tag's type. */
    public static void register() {
        // A file with CSS or animation beyond CrystalGraphics' reader is drawn by the cascade
        CgPlatform.provide(SvgPictureEngine.SERVICE, new SvgPictureCascade());
        UIElementRegistry.register(SvgElement.NAME, SvgElement::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(SvgForeignObjectElement.NAME, SvgForeignObjectElement::new, NodeContract.INERT,
                KindInfo.hidden());
        UIElementRegistry.register(SvgStyleElement.NAME, () -> new SvgStyleElement("", null), NodeContract.INERT, KindInfo.hidden());
        for (String tag : TAGS) {
            Name name = SvgElement.nameOf(tag);
            UIElementRegistry.register(name, () -> new SvgTwin(name), NodeContract.INERT, KindInfo.hidden());
        }
    }
}
