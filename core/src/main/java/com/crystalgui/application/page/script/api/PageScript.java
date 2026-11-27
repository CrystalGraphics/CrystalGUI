package com.crystalgui.application.page.script.api;

/**
 * A page script in Java: the public class a {@code .java} script declares, made once its page is built.
 *
 * <pre>{@code
 * public class Interest implements PageScript {
 *     public void start(Page page) {
 *         page.watch("gold", gold -> page.set("interest", "text", "" + Math.round((Double) gold * 0.05)));
 *     }
 * }
 * }</pre>
 *
 * <ul>
 *   <li>One public class with a public no-argument constructor; its name is the file's.</li>
 *   <li>It reaches only this package, the language's basics and the collections a page needs; a reach for anything
 *       else refuses the script before it runs.</li>
 * </ul>
 */
public interface PageScript {

    /** Its page is built; wire its handlers. */
    void start(Page page);
}
