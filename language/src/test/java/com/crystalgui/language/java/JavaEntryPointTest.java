package com.crystalgui.language.java;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/** Which rows of a Java file get a run arrow. */
public class JavaEntryPointTest {

    private static final String MAIN = "  public static void main(String[] args) { }\n";

    @Test
    public void aClassAndItsMainAreFound() {
        JavaEntryPoint found = JavaEntryPoint.in("package a;\n\n/** class Not { */\n@Deprecated\npublic class Orrery {\n"
                + "  static final String TEXT = \"}\";\n  void other() { if (true) { } }\n" + MAIN + "}\n");
        assertEquals(new JavaEntryPoint("Orrery", 4, 7), found);
    }

    @Test
    public void everyWayToWriteItCounts() {
        for (String parameter : new String[] {"String[] a", "String... a", "String a[]", "final String[] a", "java.lang.String [] a"}) {
            assertNotNull(parameter, JavaEntryPoint.in("class A { static public void main(" + parameter + ") { } }"));
        }
        assertNotNull(JavaEntryPoint.in("interface A { static void main(String[] a) { } }"));
        assertNotNull(JavaEntryPoint.in("enum A { B { int x; }, C; public static void main(String[] a) { } }"));
        assertNotNull(JavaEntryPoint.in("record A(int x) { public static void main(String[] a) { } }"));
    }

    @Test
    public void whatRunCannotStartIsNotFound() {
        String[] sources = {
                "class A { public void main(String[] a) { } }",
                "class A { static void main(String[] a) { } }",
                "class A { public static void main(int a) { } }",
                "class A { public static int x; void main(String[] a) { } }",
                "class A { static class B { public static void main(String[] a) { } } }",
                "class A { } class B { public static void main(String[] a) { } }",
                "class A { // public static void main(String[] a) { }\n }",
                "class A { String s = \"\"\"\n public static void main(String[] a) { }\n \"\"\"; }",
                "class A { String s = \"public static void main(String[] a) { }\"; }",
                "class A { public static void main(String[", "", "main"};
        for (String source : sources) assertNull(source, JavaEntryPoint.in(source));
    }
}
