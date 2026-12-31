package com.crystalgui.viewport;

import static org.junit.Assert.assertSame;

import java.util.concurrent.Executor;

import org.junit.Test;

import com.crystalgui.core.async.Broadcast;
import com.crystalgui.ui.dom.UIDocument;

/**
 * One document working in another's thread on the spot, as a shell or an editor building an application: what asks
 * where it is must be told the other, or its replies and signals go to the caller's thread.
 */
public class NestedDocumentTest {

    @Test
    public void workAskedFromInsideAnotherDocumentBelongsToTheOneAsked() {
        UIDocument caller = new UIDocument(), built = new UIDocument();
        CgUiViewport from = CgUiViewport.open(caller, CgUiViewport.Threading.LOCKSTEP, "nested:caller");
        CgUiViewport into = CgUiViewport.open(built, CgUiViewport.Threading.LOCKSTEP, "nested:built");
        try {
            Executor[] home = new Executor[1];
            from.run(() -> {
                try (UIDocument.Running ignored = caller.makeCurrent()) {
                    home[0] = into.ask(Broadcast::sequenceHere);
                }
            });
            UIDocument[] answered = new UIDocument[1];
            home[0].execute(() -> answered[0] = UIDocument.current());
            into.run(() -> { });
            assertSame("a reply sent home runs on the document that asked for it", built, answered[0]);
        } finally {
            from.close();
            into.close();
        }
    }
}
