package com.crystalgui.widget.config.control;

import com.crystalgraphics.platform.CgFileDialog;
import com.crystalgui.ui.service.UiFileDialog;
import com.crystalgui.widget.config.ConfigControlContracts;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.Event;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.config.ConfigControl;
import com.crystalgui.core.config.ConfigDescriptor;
import com.crystalgui.widget.config.ValueControl;

import javax.annotation.Nullable;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.TransferProvider;

import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * A resource path: typed, pasted or browsed to.
 *
 * <pre>{@code
 * AssetControl sound = new AssetControl(ConfigDescriptor.asset("sound", "Sound"), "mymod:sounds/howl.ogg");
 * // A file that is pasted, or picked with "...", sets its path; a project copies it in instead
 * sound.takesFiles(file -> copyIn(file, sound::choose));
 * }</pre>
 *
 * <p>Unity reference: the material/texture reference rows in
 * {@code docs/research/unity-inspector/04-inspector-custom-function.png}.</p>
 *
 * <p>{@code ...} asks for a file of this computer with the system's dialog. Something with a browser of its own, such
 * as a list of a project's assets, takes the button instead:</p>
 *
 * <pre>{@code
 * sound.browses(() -> openSoundList(sound::choose));
 * }</pre>
 */
public class AssetControl extends ValueControl<String> {

    public static final Name NAME = Name.of("assetcontrol");

    /** An asset id -- picked, not typed. */
    public static final Event<AssetControl, String> CHANGED =
            ConfigControlContracts.changed();

    public static final WidgetContract<AssetControl> CONTRACT = ConfigControlContracts.register(
            AssetControl.class, "assetcontrol", StateTypes.STRING, "", CHANGED);


    public static final String FIELD_CLASS = "asset-field";
    public static final String BROWSE_CLASS = "asset-browse";

    /** The no-argument constructor the registry's factory needs, over a NEUTRAL
     * descriptor -- an unlabelled control of this kind, which is a real thing rather than a
     * placeholder. Nothing decodes one: the kit is {@code localOnly}, and the registration
     * exists so a theme can address {@code assetcontrol } by tag. */
    public AssetControl() {
        this(ConfigDescriptor.text("", ""), null);
    }

    private final TextField field = new TextField();
    private final Button browse = new Button("...");

    private Consumer<Path> takes = file -> choose(file.toString());
    private Runnable browsing = this::askForFile;

    public AssetControl(ConfigDescriptor descriptor, @Nullable String defaultValue) {
        this(NAME, descriptor, defaultValue);
    }

    AssetControl(Name name, ConfigDescriptor descriptor, @Nullable String defaultValue) {
        super(name, descriptor, defaultValue == null ? "" : defaultValue);
        field.addClass(FIELD_CLASS);
        field.setText(defaultValue == null ? "" : defaultValue);
        if (descriptor.commitsWhileTyping()) field.setUpdateMode(TextField.UpdateMode.IMMEDIATE);
        field.attachListener(this::commit);

        browse.addClass(BROWSE_CLASS);
        browse.attachListener(() -> browsing.run());
        browse.setEnabled(CgFileDialog.isAvailable());

        append(field);
        append(browse);

        TransferProvider.of(TransferFiles.class, "Use this file", files -> {
            if (!files.files().isEmpty()) takes.accept(files.files().get(0));
        }).on(this);
    }

    /** Sets the value as though it had been typed and entered. */
    public void choose(String path) {
        field.setText(path);
        commit(path);
    }

    /** The dialog the {@code ...} button shows: any file. */
    protected CgFileDialog fileDialog() {
        return CgFileDialog.file();
    }

    private void askForFile() {
        UiFileDialog.show(fileDialog(), chosen -> takes.accept(chosen.get(0)));
    }

    /** What {@code ...} does, in place of the system's dialog. */
    public AssetControl browses(Runnable open) {
        browsing = open;
        browse.setEnabled(true);
        return this;
    }

    /** What a pasted or picked file does, in place of setting the value to its path. */
    public AssetControl takesFiles(Consumer<Path> take) {
        takes = take;
        return this;
    }

    @Override
    protected void writeToWidgets(@Nullable String value) {
        field.setText(value == null ? "" : value);
    }

    /** The path field, for a host that needs to reach the widget — focus, selection, a max length. */
    public TextField field() {
        return field;
    }

    /** The {@code ...} button. */
    public Button browseButton() {
        return browse;
    }
}
