package com.crystalgui;

import java.util.function.Supplier;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.text.syntax.LanguageKinds;
import com.crystalgui.ui.dom.NodeKinds;
import com.crystalgui.widget.surface.extension.SurfaceExtension;
import com.crystalgui.workbench.extension.WorkbenchExtension;

/**
 * The one class a jar lists what it adds to CrystalGUI in: its applications, its element tags, its themes, its
 * languages and its surface and workbench extensions. Found on a client and on a dedicated server alike.
 *
 * <pre>{@code
 * public final class MyModUi implements CrystalGuiPlugin {
 *     @Override public void register(Registrar add) {
 *         add.application(PetApp.APP);
 *         add.elements(MyWidgets::new);            // a NodeKinds group: your tags
 *         add.theme("mymod:midnight");             // assets/mymod/ui/themes/midnight.css
 *         add.workbenchExtension(PetPanel::new);
 *     }
 * }
 * // META-INF/services/com.crystalgui.CrystalGuiPlugin  ->  mymod.MyModUi
 * }</pre>
 *
 * <p>A jar with a primary application, the one a host opens when asked for "the application":</p>
 *
 * <pre>{@code
 * add.primaryApplication(MyEditor.KIND);
 * }</pre>
 *
 * <ul>
 *   <li>{@code register} lists and builds nothing: groups and extensions are handed over as suppliers and made at
 *       their registry's first read, so a dedicated server running every plug-in constructs none of them.</li>
 *   <li>One line in {@code META-INF/services/com.crystalgui.CrystalGuiPlugin} a jar; a second class there is a second
 *       plug-in, which works but says the jar twice.</li>
 *   <li>An application's server half ({@code ApplicationKind.Builder.server}) runs once at common init because it is
 *       listed here; nothing else calls it.</li>
 *   <li>A plug-in that throws costs only what it listed: the rest of CrystalGUI starts without it, and the log names
 *       it.</li>
 * </ul>
 */
public interface CrystalGuiPlugin {

    /** Lists what this jar adds. Once a process, at start, on every side. */
    void register(Registrar add);

    /**
     * What a plug-in lists into. Every method answers the registrar, so a list reads as one expression.
     *
     * <pre>{@code
     * add.application(Planner.KIND).application(Viewer.KIND).elements(PlannerWidgets::new);
     * }</pre>
     */
    interface Registrar {

        /** An application any runtime offers. A second kind under one id is refused, by name, in the log. */
        Registrar application(ApplicationKind kind);

        /** An application, and the one a host opens when asked for "the application". The first claim wins. */
        Registrar primaryApplication(ApplicationKind kind);

        /** Element tags: a group that registers its kinds with {@code UIElementRegistry} when first asked. */
        Registrar elements(Supplier<? extends NodeKinds> group);

        /**
         * A theme, from {@code assets/{namespace}/ui/themes/{path}.css}. It's read on the client, before the first
         * document's first frame, and never on a dedicated server.
         *
         * <pre>{@code
         * add.theme("mymod:wolf-den").theme("mymod:winter-den");
         * ApplicationKind.define("mymod:quest_board").theme("mymod:wolf-den");   // the @id its file declares
         * }</pre>
         *
         * <ul>
         *   <li>Names the file, not the theme: an application or element names the file's {@code @id}, so keep the two
         *       the same.</li>
         *   <li>A file that is missing or doesn't parse is refused, and the log says why. The rest still register.</li>
         *   <li>A theme made while the game runs, such as one a player writes, goes through
         *       {@code ThemeRegistry.registerTheme} instead.</li>
         * </ul>
         */
        Registrar theme(String namespacedPath);

        /**
         * An editor colour scheme, from {@code assets/{namespace}/ui/schemes/{path}.css}, read as {@link #theme} is.
         *
         * <pre>{@code
         * add.scheme("mymod:midnight");
         * }</pre>
         */
        Registrar scheme(String namespacedPath);

        /** Languages: a group that switches its grammars and engines on when a file is first classified. */
        Registrar languages(Supplier<? extends LanguageKinds> group);

        /** A surface extension, available to any surface that names its id. */
        Registrar surfaceExtension(Supplier<? extends SurfaceExtension> extension);

        /** A workbench extension, available to any workbench whose kind names its id. */
        Registrar workbenchExtension(Supplier<? extends WorkbenchExtension> extension);
    }
}
