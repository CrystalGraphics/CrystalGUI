package com.crystalgui.workbench.editor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import com.crystalgui.fs.CgPath;
import com.crystalgui.style.theme.ResolvedTheme;
import com.crystalgui.style.variable.VariableTable;
import com.crystalgui.workbench.search.ProjectIndex;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

/** An edit that sets no variable makes nothing again; one that does is seen from every sheet. */
public class SheetVariablesWorkTest {

    private static final CgPath OWN = CgPath.of("p", "ui/panel.css"), COLORS = CgPath.of("p", "ui/colors.css");

    private final Map<CgPath, String> texts = new HashMap<>();
    private final ProjectIndex index = new ProjectIndex(List::of, null, texts::get, null, null);
    private final SheetVariables variables = new SheetVariables(null,
            project -> index);

    private VariableTable table() {
        return variables.tablesOf(List.of(OWN), List.of(OWN, COLORS), ResolvedTheme.NONE).get(OWN);
    }

    @Test
    public void onlyAnotherDefinitionMakesATableAgain() {
        texts.put(OWN, "a { color: var(--gold); }");
        texts.put(COLORS, ":root { --gold: #ffcc00; }");
        VariableTable first = table();
        assertEquals("#ffcc00", first.get("--gold"));

        texts.put(OWN, "a { color: var(--gold); margin: 4px; }");
        texts.put(COLORS, "/* Gold */ :root { --gold: #ffcc00; } b { top: 0; }");
        assertSame(first, table());

        texts.put(COLORS, ":root { --gold: #ffdd00; }");
        assertNotSame(first, table());
        assertEquals("#ffdd00", table().get("--gold"));
    }
}
