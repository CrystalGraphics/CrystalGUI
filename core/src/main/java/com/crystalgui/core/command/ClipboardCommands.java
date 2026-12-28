package com.crystalgui.core.command;

import com.crystalgui.ui.service.TransferHtml;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.ui.dom.PageHtml;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.core.data.DataContext;
import com.crystalgui.core.data.PageLink;
import com.crystalgui.core.data.ClipboardActions;
import com.crystalgui.ui.data.UiDataKeys;

import javax.annotation.Nullable;
import java.util.function.Predicate;

/**
 * {@code Edit ▸ Cut/Copy/Paste} — one row each, acting on whatever you are in.
 *
 * <h3>Why these exist beside {@code editor.cut} and {@code tree.cut}</h3>
 *
 * <p>They are not replacements. Each widget keeps its own command, its own binding on its own element
 * keymap, and its own place in the palette — that is what makes {@code Mod+X} mean the right thing
 * without anything resolving anything. What the specific commands cannot do is fill <b>one</b> menu row:
 * a menu bar has a single Cut, and naming {@code editor.cut} there is what left it greyed out over the
 * file tree while {@code explorer.cut} sat unreachable two lines away in the same registry.</p>
 *
 * <p>So the menu names these, and these ask {@link UiDataKeys#CLIPBOARD}. IntelliJ's {@code $Cut}
 * exactly. @see ClipboardActions</p>
 */
public final class ClipboardCommands {

    private ClipboardCommands() {
    }

    public static final String CUT = "edit.cut";
    public static final String COPY = "edit.copy";
    public static final String PASTE = "edit.paste";
    public static final String SELECT_ALL = "edit.selectAll";
    public static final String OPEN_LINK = "link.open";
    /** Copies the picture under {@code UiDataKeys.PICTURE_ADDRESS}. */
    public static final String COPY_IMAGE = "image.copy";
    public static final String COPY_LINK = "link.copy";

    /** Registers into {@link Commands#global()}. Idempotent. */
    public static void register() {
        Commands.process().contribute(ClipboardCommands.class, ClipboardCommands::declare);
    }

    private static void declare(Commands registry) {
        declareMore(registry);
        registry.register(Command.of(CUT, "Cut")
                .icon(ActionIcons.CUT)
                .menu(MenuId.MAIN_EDIT, "2_clipboard", 10)
                .enabledWhereData(where(ClipboardActions::canCut))
                .runWithData(data -> {
                    ClipboardActions actions = data.get(UiDataKeys.CLIPBOARD);
                    // RE-ASKED, not assumed from enablement. The menu may have been open while the
                    // selection changed under it -- the same reason MenuBuilder re-checks at activation.
                    if (actions != null && actions.canCut()) actions.cut();
                }));

        registry.register(Command.of(COPY, "Copy")
                .icon(ActionIcons.COPY)
                .menu(MenuId.MAIN_EDIT, "2_clipboard", 20)
                .enabledWhereData(where(ClipboardActions::canCopy))
                .runWithData(data -> {
                    ClipboardActions actions = data.get(UiDataKeys.CLIPBOARD);
                    if (actions != null && actions.canCopy()) actions.copy();
                }));

        registry.register(Command.of(PASTE, "Paste")
                .icon(ActionIcons.PASTE)
                .menu(MenuId.MAIN_EDIT, "2_clipboard", 30)
                .enabledWhereData(where(ClipboardActions::canPaste))
                .runWithData(data -> {
                    ClipboardActions actions = data.get(UiDataKeys.CLIPBOARD);
                    if (actions != null && actions.canPaste()) actions.paste();
                }));
    }

    private static void declareMore(Commands registry) {
        registry.register(Command.of(SELECT_ALL, "Select All")
                .enabledWhereData(where(ClipboardActions::canSelectPage))
                .runWithData(data -> {
                    ClipboardActions actions = data.get(UiDataKeys.CLIPBOARD);
                    if (actions != null && actions.canSelectPage()) actions.selectPage();
                }));
        registry.register(Command.of(COPY_IMAGE, "Copy Image")
                .icon(ActionIcons.COPY)
                .enabledWhereData(data -> data.get(UiDataKeys.PICTURE_ADDRESS) != null)
                .runWithData(data -> {
                    String address = data.get(UiDataKeys.PICTURE_ADDRESS);
                    if (address != null) UiClipboard.process().copyImage(address);
                }));
        registry.register(Command.of(OPEN_LINK, "Open Link")
                .enabledWhereData(data -> data.get(UiDataKeys.LINK) != null)
                .runWithData(data -> {
                    PageLink link = data.get(UiDataKeys.LINK);
                    if (link != null) link.open();
                }));
        registry.register(Command.of(COPY_LINK, "Copy Link Address")
                .enabledWhereData(data -> data.get(UiDataKeys.LINK) != null)
                .runWithData(data -> {
                    PageLink link = data.get(UiDataKeys.LINK);
                    if (link != null) copy(link);
                }));
    }

    /** The address, and beside it the titled link for a program that keeps formatting. */
    private static void copy(PageLink link) {
        String address = link.address(), title = link.title();
        if (title.isEmpty() || title.equals(address) || !address.contains(":")) {
            UiClipboard.process().setText(address);
            return;
        }
        String html = "<a href=\"" + PageHtml.escape(address) + "\">" + PageHtml.escape(title) + "</a>";
        UiClipboard.process().put(TransferData.of(new TransferHtml(html), address));
    }

    /** Greyed when nothing here provides a clipboard at all, which is an honest answer rather than a
     * missing one — there genuinely is nothing to cut when focus is on chrome. */
    private static Predicate<DataContext> where(Predicate<ClipboardActions> test) {
        return data -> {
            @Nullable ClipboardActions actions = data.get(UiDataKeys.CLIPBOARD);
            return actions != null && test.test(actions);
        };
    }
}
