package com.crystalgui.conformance.waapi;

import com.crystalgui.widget.overlay.Dialog;
import static org.junit.Assert.assertEquals;

import com.crystalgui.style.animation.Animation;

/** {@code css/css-animations/dialog-backdrop-animation.html}. */
final class CssDialogBackdrop extends CssPage {

    CssDialogBackdrop() {
        super("css/css-animations/dialog-backdrop-animation.html",
                "dialog:open::backdrop { animation: dialog-backdrop-animation 1ms } @keyframes dialog-backdrop-animation { from { opacity: 0 } }");
        css("CSS Animations on a <dialog> ::backdrop are canceled and restarted as the dialog is hidden and shown", () -> {
            Dialog dialog = new Dialog();
            document.append(dialog);
            dialog.showModal();
            assertEquals(1, dialog.getAnimations(true).size());
            Animation shown = dialog.getAnimations(true).get(0);
            frame(16);
            frame(16);
            finished(shown);
            dialog.close();
            assertEquals(0, dialog.getAnimations(true).size());
            frame(16);
            dialog.showModal();
            assertEquals(1, dialog.getAnimations(true).size());
        });
    }
}
