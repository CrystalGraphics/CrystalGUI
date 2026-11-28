package com.crystalgui.desktop.app;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.core.async.UiSequence;
import com.crystalgui.ui.dom.UIDocument;

/** A document whose thread has stopped drops what is posted, so nothing may wait on it. */
public class StoppedDocumentTest {

    @Test(timeout = 10_000)
    public void anAskIntoAStoppedDocumentThrowsInsteadOfWaiting() {
        UiSequence sequence = UiSequence.create("probe:stopped");
        UIDocument document = new UIDocument();
        AppDocument app = new AppDocument(document, new Sequenced(sequence));
        document.own(new UIDocument.Owner() {
            @Override
            public boolean isCurrent() {
                return sequence.isCurrent();
            }

            @Override
            public void execute(Runnable work) {
                sequence.execute(work);
            }

            @Override
            public String name() {
                return sequence.name();
            }
        });
        assertTrue(app.answers());
        sequence.abandon();
        assertFalse(app.answers());
        assertThrows(IllegalStateException.class, () -> app.ask(() -> 1));
    }

    private static final class Sequenced implements AppDocument.Backend {
        private final UiSequence sequence;

        Sequenced(UiSequence sequence) {
            this.sequence = sequence;
        }

        @Override
        public boolean stopped() {
            return sequence.isClosed();
        }

        @Override
        public void close() {
            sequence.close();
        }

        @Override
        public boolean consumeMouseEvent(CgSystemInput.Mouse.Event event) {
            return false;
        }

        @Override
        public boolean consumeKeyboardEvent(CgSystemInput.Keyboard.Event event) {
            return false;
        }
    }
}
