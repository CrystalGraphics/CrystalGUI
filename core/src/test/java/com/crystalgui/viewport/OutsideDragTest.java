package com.crystalgui.viewport;

import com.crystalgui.widget.control.TextField;
import static org.junit.Assert.assertTrue;
import com.crystalgui.widget.texteditor.TextEditor;
import static org.junit.Assert.assertEquals;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import com.crystalgraphics.platform.input.CgClipboard;
import com.crystalgraphics.platform.input.CgDragDrop;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.TransferProvider;

/** A drag from another program, handed to a viewport as a window toolkit hands it. */
public class OutsideDragTest extends UiDocumentTestBase {

    private static CgDragDrop.Incoming files(float x, float y) {
        return files(x, y, CgModifiers.NONE);
    }

    private static CgDragDrop.Incoming files(float x, float y, int held) {
        return new CgDragDrop.Incoming() {
            @Override
            public List<String> formats() {
                return Collections.singletonList(CgClipboard.FILES);
            }

            @Override
            public byte[] read(String format) {
                return "file:///C:/shots/big%20wolf.png\r\n".getBytes(StandardCharsets.UTF_8);
            }

            @Override
            public float x() {
                return x;
            }

            @Override
            public float y() {
                return y;
            }

            @Override
            public int modifiers() {
                return held;
            }
        };
    }

    @Test
    public void filesDroppedOnATakerArriveAndElsewhereAreRefused() {
        UIElement field = new UIElement().layout(l -> l.width(100).height(100));
        document.append(field);
        List<String> taken = new ArrayList<>();
        TransferProvider.of(TransferFiles.class, "Use", got -> taken.add(got.files().get(0).getFileName().toString()))
                .on(field);
        frame();
        CgUiViewport viewport = CgUiViewport.open(document, CgUiViewport.Threading.INLINE, "drag-test");

        assertEquals(CgDragDrop.NONE, viewport.over(files(400, 400)));
        assertEquals(CgDragDrop.COPY, viewport.over(files(20, 20)));
        assertEquals(CgDragDrop.COPY, viewport.drop(files(20, 20)));
        assertEquals(List.of("big wolf.png"), taken);
    }
    @Test
    public void anEditorWritesAnOutsideDropWhereItLands() {
        TextEditor editor = new TextEditor();
        editor.layout(l -> l.width(300).height(100));
        editor.setText("first\nsecond");
        document.append(editor);
        frame();
        CgUiViewport viewport = CgUiViewport.open(document, CgUiViewport.Threading.INLINE, "drag-test");

        // Without Shift a file is left to whatever opens it
        assertEquals(CgDragDrop.NONE, viewport.over(files(280, 8)));
        assertEquals(CgDragDrop.COPY, viewport.over(files(280, 8, CgModifiers.SHIFT)));
        assertEquals(CgDragDrop.COPY, viewport.drop(files(280, 8, CgModifiers.SHIFT)));
        assertTrue(editor.getText(), editor.getText().startsWith("first"));
        assertTrue(editor.getText(), editor.getText().contains("big wolf.png\nsecond"));
    }
    @Test
    public void aTextFieldTakesTheTextDroppedOnIt() {
        TextField field = new TextField();
        field.layout(l -> l.width(300).height(32));
        document.append(field);
        frame();
        CgUiViewport viewport = CgUiViewport.open(document, CgUiViewport.Threading.INLINE, "drag-test");

        assertEquals(CgDragDrop.COPY, viewport.over(files(280, 8)));
        viewport.drop(files(280, 8));
        assertTrue(field.getText(), field.getText().endsWith("big wolf.png"));
    }
}
