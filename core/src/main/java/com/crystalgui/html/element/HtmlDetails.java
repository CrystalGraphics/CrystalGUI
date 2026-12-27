package com.crystalgui.html.element;

import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UISlot;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.input.FocusPolicy;
import dev.vfyjxf.taffy.style.TaffyDisplay;

/** {@code <details>}: its summary, and the rest only while it is {@code open}. The HTML Standard's two slots. */
public final class HtmlDetails extends HtmlElement {

    private static final String SUMMARY = "summary";

    private final UISlot rest = new UISlot("");

    HtmlDetails(HtmlNode node) {
        super(node);
        ShadowRoot shadow = attachShadow();
        UISlot summary = new UISlot(SUMMARY);
        summary.getStyle().getLayoutGroup().display(TaffyDisplay.BLOCK);
        shadow.append(summary);
        shadow.append(rest);
        attributesChanged();
    }

    /** The first summary is what is clicked; a second is content. */
    void summary(UIElement summary) {
        summary.set(Attribute.SLOT, SUMMARY);
        summary.set(Attribute.FOCUS_POLICY, FocusPolicy.CLICK);
        // Enter and Space press what has the focus, so they get here too
        summary.events.getGroup(MouseEvent.Up.class).connect(event -> {
            if (event.getButtonId() != 0 || !event.isWasPressTarget()) return;
            // A link in a summary is a link
            for (UIElement at = event.getTarget() instanceof UIElement hit ? hit : null; at != null && at != summary; at = at.parentElement()) {
                if (at instanceof HtmlTag tag && tag.html().has("href")) return;
            }
            attribute("open", isOpen() ? null : "");
        });
    }

    @Override
    public boolean isOpen() {
        return html().has("open");
    }

    @Override
    public void attributesChanged() {
        rest.getStyle().getLayoutGroup().display(isOpen() ? TaffyDisplay.BLOCK : TaffyDisplay.NONE);
    }
}
