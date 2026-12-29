package com.crystalgui.widget.config.control;

import com.crystalgraphics.media.image.codec.CgImageTypes;
import com.crystalgraphics.platform.CgFileDialog;
import com.crystalgui.core.config.ConfigDescriptor;
import com.crystalgui.ui.contract.Event;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.TransferPicture;
import com.crystalgui.ui.service.TransferProvider;
import com.crystalgui.widget.config.ConfigControlContracts;
import com.crystalgui.widget.display.UIImage;

import javax.annotation.Nullable;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * A picture's address, with the picture above it. Typed, pasted or browsed to, like an {@link AssetControl}.
 *
 * <pre>{@code
 * PictureControl icon = new PictureControl(ConfigDescriptor.picture("icon", "Icon"), "mymod:textures/wolf.png");
 * icon.changed.connect(() -> item.setIcon(icon.getValue()));
 * }</pre>
 *
 * <p>A pasted screenshot has no file, so a host says where it is kept, and then the control takes one:</p>
 *
 * <pre>{@code
 * icon.keepsPictures((picture, kept) ->
 *         ProjectImport.picture(workbench, picture, folder, path -> kept.accept(path.name())));
 * }</pre>
 */
public class PictureControl extends AssetControl {

    public static final Name NAME = Name.of("picturecontrol");

    /** A picture's address. */
    public static final Event<PictureControl, String> CHANGED = ConfigControlContracts.changed();

    public static final WidgetContract<PictureControl> CONTRACT = ConfigControlContracts.register(
            PictureControl.class, "picturecontrol", StateTypes.STRING, "", CHANGED);

    public static final String THUMBNAIL_CLASS = "picture-thumbnail";
    public static final String EMPTY_STATE = "empty";

    private final UIImage preview = new UIImage();

    public PictureControl() {
        this(ConfigDescriptor.picture("", ""), null);
    }

    public PictureControl(ConfigDescriptor descriptor, @Nullable String defaultValue) {
        super(NAME, descriptor, defaultValue);
        preview.addClass(THUMBNAIL_CLASS);
        preview.setFocusPolicy(FocusPolicy.CLICK);
        UIElement frame = new UIElement();
        frame.addClass("picture-frame");
        frame.append(preview);
        insertAt(0, frame);
        field().attachListener(this::showPicture);
        showPicture(getValue());
    }

    /** Takes pasted pictures: {@code keep} saves one and answers its address. */
    public PictureControl keepsPictures(BiConsumer<TransferPicture, Consumer<String>> keep) {
        TransferProvider.of(TransferPicture.class, "Use this picture", picture -> keep.accept(picture, this::choose)).on(this);
        return this;
    }

    @Override
    protected CgFileDialog fileDialog() {
        return CgFileDialog.file().filter("Pictures", CgImageTypes.globs()).filter("All files", "*.*");
    }

    @Override
    protected void writeToWidgets(@Nullable String value) {
        super.writeToWidgets(value);
        showPicture(value);
    }

    @Override
    public void choose(String path) {
        super.choose(path);
        showPicture(path);
    }

    private void showPicture(@Nullable String address) {
        // The base constructor writes before the preview exists
        if (preview == null) return;
        String shown = address == null ? "" : address;
        preview.src().set(shown);
        setState(EMPTY_STATE, shown.isBlank());
    }
}
