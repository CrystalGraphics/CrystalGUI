package com.crystalgui.widget.config.control;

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
 * sound.onBrowse.connect(() -> openPicker(sound::choose));
 * // A pasted file sets its path; a project copies it in instead
 * sound.takesFiles(file -> copyIn(file, sound::choose));
 * }</pre>
 *
 * <p>Unity reference: the material/texture reference rows in
 * {@code docs/research/unity-inspector/04-inspector-custom-function.png}.</p>
 *
 * <h3>The browser is deliberately not here</h3>
 * <p>P6.1.10's asset browser does not exist yet, and this control does not wait on it: {@link #onBrowse}
 * fires when the {@code ...} button is pressed and a host that has a browser connects to it, exactly the
 * way {@link ConfigControl#changed changed} reports an edit without this class knowing what a document
 * or an undo stack is. Until then the field is still fully usable — a path is text, and typing one in is
 * a legitimate way to set an asset reference whether or not a picker exists yet.</p>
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

    /** Fires when the {@code ...} button is pressed. Never fires from typing — that goes through
     * {@link ConfigControl#changed changed} like every other edit. */
    public final Signal.Action onBrowse = new Signal.Action();

    private final TextField field = new TextField();
    private final Button browse = new Button("...");

    private Consumer<Path> takes = file -> choose(file.toString());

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
        browse.attachListener(onBrowse::emit);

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

    /** What a pasted file does, in place of setting the value to its path. */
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

    /** The {@code ...} button, for a host wiring a real picker on top of {@link #onBrowse}. */
    public Button browseButton() {
        return browse;
    }
}
