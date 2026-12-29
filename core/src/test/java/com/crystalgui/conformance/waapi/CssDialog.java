package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.widget.overlay.Dialog;
import com.crystalgui.style.animation.Animation;

/** {@code css/css-animations/dialog-animation.html}. */
final class CssDialog extends CssPage {

    CssDialog() {
        super("css/css-animations/dialog-animation.html",
                "dialog:open { animation: dialog-open-animation 1ms } @keyframes dialog-open-animation { from { opacity: 0 } }");
        css("CSS Animations tied to <dialog open> are canceled and restarted as the dialog is hidden and shown", () -> {
            Dialog dialog = new Dialog();
            document.append(dialog);
            dialog.show();
            assertEquals(1, dialog.getAnimations().size());
            Animation shown = dialog.getAnimations().get(0);
            frame(16);
            frame(16);
            finished(shown);
            dialog.close();
            assertEquals(0, dialog.getAnimations().size());
            frame(16);
            dialog.show();
            assertEquals(1, dialog.getAnimations().size());
        });
    }
}
