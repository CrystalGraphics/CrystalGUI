package com.crystalgui.workbench.search;

import com.crystalgui.fs.CgPath;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

public class ProjectIndexNamesTest {

    @Test
    public void aClassAndAModuleOfOneNameAreBothFound() {
        CgPath js = CgPath.parse("app:src/main/js/Main.js");
        CgPath java = CgPath.parse("app:src/main/java/Main.java");
        ProjectIndex index = new ProjectIndex(() -> List.of(js, java), null,
                path -> path.equals(java) ? "class Main {}" : "console.log(1)", null, null);

        assertEquals("class Main {}", index.sourceOf("Main"));
        assertEquals(java.toString(), index.pathOf("Main"));
        assertEquals("console.log(1)", index.modules().sourceOf("Main"));
        assertEquals(js.toString(), index.modules().pathOf("Main"));
        assertEquals(List.of("Main"), index.declaredTypes());
    }
}
