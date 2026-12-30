package com.crystalgui.workbench.preview;

import com.crystalgraphics.api.material.CgMaterial;
import com.crystalgraphics.api.material.CgMaterialArchetypes;
import com.crystalgraphics.api.material.CgMaterialDefinition;
import com.crystalgraphics.api.material.CgMaterialDefinitions;
import com.crystalgraphics.api.material.CgMaterialDomain;
import com.crystalgraphics.api.material.CgMaterialInstance;
import com.crystalgraphics.api.texture.CgSampler;
import com.crystalgraphics.api.texture.CgTexture;
import com.crystalgraphics.asset.kind.CgLookKinds;
import com.crystalgraphics.asset.tree.CgAssetData;
import com.crystalgraphics.asset.tree.CgAssetException;
import com.crystalgraphics.gpu.resource.CgTextureSettings;
import com.crystalgraphics.material.shader.CgShaderSpec;
import com.crystalgraphics.render.graph.CgGraphTexture;
import com.crystalgraphics.serialization.format.file.YamlDocument;
import com.crystalgraphics.shadergraph.CgMainPreviewRenderer;
import com.crystalgraphics.shadergraph.CgPreviewMesh;
import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.document.Document;
import com.crystalgui.document.DocumentEditor;
import com.crystalgui.document.TextDocumentModel;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.text.diagnostic.Diagnostic;
import com.crystalgui.text.diagnostic.DiagnosticSeverity;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.workbench.WorkbenchContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

/**
 * A material as it is written: a {@code .shader}, or a material {@code .yaml} with its values, on a shape to turn; a
 * {@code #domain ui} one on a card. Unsaved text counts, the shader's too where it is open.
 *
 * <ul>
 *   <li>Drag turns the shape, the wheel zooms; the toolbar chooses the shape.</li>
 *   <li>While the text does not compile, the last that did stays up and the strip below says why.</li>
 * </ul>
 */
public final class MaterialPreview implements DocumentEditor {

    public static final DataKey<MaterialPreview> MATERIAL = DataKey.create("workbench.materialPreview", MaterialPreview.class);

    /** A wheel notch, and how fast the picture glides to the zoom it was given. */
    private static final float ZOOM_STEP = 1.15f, ZOOM_EASE = 18f;
    private static final float PITCH_LIMIT = (float) (Math.PI / 2) - 0.01f;

    private final WorkbenchContext workbench;
    private final Document document;
    private final boolean asset;
    private final UIElement root = new UIElement(), toolbar = new UIElement();
    private final Surface surface = new Surface();
    private static final String DRAGGING_STATE = "dragging", TRANSPARENCY_STATE = "transparency";
    private static final String OWNER = "crystalgui:material";
    /** A GLSL error without the generated source's name and line, which mean nothing to the author. */
    private static final Pattern COMPILER_ERROR = Pattern.compile("(?m)error: (.+)$");

    private final ActionButton pause, backdrop;
    private ActionButton reset;
    private UIElement rule;
    private final UIText name = new UIText(""), problem = new UIText("");
    private final Map<CgPreviewMesh, ActionButton> shapes = new LinkedHashMap<>();
    /** The other files it reads: its shader, and its parent materials. */
    private final Map<Resource, FollowedFile> followed = new HashMap<>();
    @Nullable
    private CgMainPreviewRenderer renderer;

    private CgPreviewMesh mesh = CgPreviewMesh.SPHERE;
    private float yaw = 0.6f, pitch = 0.35f, zoom = 1f, zoomTarget = 1f, dragYaw, dragPitch;
    private boolean paused, transparency;

    private boolean stale = true;
    /** The followed files' texts as they were last read from. */
    private final Map<Resource, Object> read = new HashMap<>();
    @Nullable
    private String source;
    @Nullable
    private CgMaterialDefinition values;
    private CgMaterialDomain domain = CgMaterialDomain.SURFACE;
    private int revision;
    /** The error as last reported, whole. */
    private String reported = "";
    private String broken = "";
    /** The UI material on the card, made of {@link #source} at {@link #cardRevision}. */
    @Nullable
    private CgMaterialInstance card;
    private int cardRevision = -1;

    public MaterialPreview(WorkbenchContext workbench, Document document) {
        MaterialCommands.register();
        this.workbench = workbench;
        this.document = document;
        asset = !document.resource().name().endsWith(".shader");
        root.addClass("material-preview");
        toolbar.addClass("material-pill");
        name.addClass("material-name");
        name.setHitTest(false);
        problem.addClass("material-problem");
        problem.setDisplayed(false);
        for (CgPreviewMesh each : CgPreviewMesh.values()) {
            ActionButton button = ActionButton.command(MaterialCommands.shape(each)).icon(MaterialCommands.icon(each))
                    .context(surface);
            shapes.put(each, button);
            toolbar.append(button);
        }
        pause = ActionButton.command(MaterialCommands.PAUSE).icon(ActionIcons.PAUSE).context(surface);
        backdrop = ActionButton.command(MaterialCommands.BACKDROP).icon(ActionIcons.TRANSPARENCY).context(surface);
        rule = new UIElement().addClass("material-pill-rule");
        reset = ActionButton.command(MaterialCommands.RESET).icon(MaterialCommands.RESET_ICON).context(surface);
        toolbar.append(rule, pause, backdrop, reset);
        UIElement dock = new UIElement().addClass("material-dock");
        dock.setHitTest(false);
        dock.append(problem, toolbar);
        root.append(surface, name, dock);
        root.setFocusPolicy(FocusPolicy.CLICK);
        root.whileConnected(() -> document.model().onChanged().connect(() -> stale = true));
        root.onConnected(() -> root.document().scheduler().every(root, seconds -> tick(seconds)));
        show();
    }

    @Override
    public UIElement view() {
        return root;
    }

    public CgPreviewMesh mesh() {
        return mesh;
    }

    public void setMesh(CgPreviewMesh shape) {
        mesh = shape;
        show();
    }

    public void resetView() {
        yaw = 0.6f;
        pitch = 0.35f;
        zoomTarget = 1f;
    }

    public boolean isPaused() {
        return paused;
    }

    /** Holds the time the shader reads where it is. */
    public void setPaused(boolean held) {
        paused = held;
        if (renderer != null) renderer.pause(held);
        show();
    }

    public boolean isTransparencyShown() {
        return transparency;
    }

    /** Draws squares behind the picture, to see what it lets through. */
    public void setTransparencyShown(boolean shown) {
        transparency = shown;
        surface.setState(TRANSPARENCY_STATE, shown);
        show();
    }

    /** What the text is wrong about, while an older picture is up; empty otherwise. */
    public String problem() {
        return problem.isDisplayed() ? problem.getText() : "";
    }

    /** Whether it is drawn on a card rather than a shape. */
    public boolean isFlat() {
        return domain == CgMaterialDomain.UI;
    }

    private void show() {
        pause.setState(PreviewSplit.SELECTED_STATE, paused);
        pause.icon(paused ? ActionIcons.PLAY : ActionIcons.PAUSE);
        backdrop.setState(PreviewSplit.SELECTED_STATE, transparency);
        // A flat card has no view to reset, and its time is the frame's own
        pause.setDisplayed(!isFlat());
        reset.setDisplayed(!isFlat());
        rule.setDisplayed(!isFlat());
        shapes.forEach((each, button) -> {
            button.setState(PreviewSplit.SELECTED_STATE, each == mesh);
            button.setDisplayed(!isFlat());
        });
    }

    private void tick(float seconds) {
        if (root.box() == null) return;
        zoom += (zoomTarget - zoom) * (1f - (float) Math.exp(-ZOOM_EASE * seconds));
        for (Map.Entry<Resource, FollowedFile> each : followed.entrySet()) {
            each.getValue().poll();
            if (each.getValue().source() != read.get(each.getKey())) stale = true;
        }
        if (stale) {
            stale = false;
            compile();
        }
        String driver = renderer == null ? null : renderer.lastDriverError();
        String wrong = !broken.isEmpty() ? broken : driver == null ? "" : driver;
        if (!wrong.equals(reported)) report(wrong);
    }

    /** The strip under the picture says the first; Problems lists them all. */
    private void report(String wrong) {
        reported = wrong;
        Set<String> messages = new LinkedHashSet<>();
        Matcher compiler = COMPILER_ERROR.matcher(wrong);
        while (compiler.find()) messages.add(compiler.group(1).trim());
        if (messages.isEmpty() && !wrong.isEmpty()) messages.add(wrong.split("\n", 2)[0]);
        String first = messages.isEmpty() ? "" : messages.iterator().next();
        problem.setText(first);
        problem.setDisplayed(!first.isEmpty());
        List<Diagnostic> found = new ArrayList<>(messages.size());
        for (String message : messages) {
            found.add(new Diagnostic(Diagnostic.NO_POSITION, Diagnostic.NO_POSITION, DiagnosticSeverity.ERROR, message, "material", null));
        }
        document.diagnostics().changeOne(OWNER, found);
    }

    // ── Reading ─────────────────────────────────────────────────────────

    private String text() {
        return ((TextDocumentModel) document.model()).buffer().document().toString();
    }

    /** Where {@code ns:path} is in this project: beside the {@code assets} folder this file is under. */
    @Nullable
    private Resource inProject(String location) {
        int colon = location.indexOf(':');
        CgPath own = document.resource().asPath();
        // A project file's own path, without the project: an outside file's is the whole of it
        String path = "/" + (own != null ? own.path() : document.resource().path());
        int assets = path.lastIndexOf("/assets/");
        if (colon < 0 || assets < 0) return null;
        String found = path.substring(1, assets + 1) + "assets/" + location.substring(0, colon) + "/" + location.substring(colon + 1);
        return own != null ? Resource.of(CgPath.of(own.project(), found)) : Resource.of(document.resource().scheme(), found);
    }

    /**
     * The text of {@code ns:path}: the project's, else the game's resources'. Null while it is on its way.
     *
     * @throws CgAssetException where neither has it
     */
    @Nullable
    private String load(String location) {
        Resource file = inProject(location);
        if (file != null && !file.equals(document.resource())) {
            FollowedFile follow = followed.computeIfAbsent(file, f -> new FollowedFile(workbench, f));
            Object now = follow.source();
            read.put(file, now);
            if (now != null && !follow.isMissing()) return now.toString();
            if (follow.isLoading()) return null;
        }
        String resource = CgIO.loadSource(location);
        if (resource == null) throw new CgAssetException(location + " is not found");
        return resource;
    }

    /** A material's tree over its parents', or null while one is on its way. */
    @Nullable
    private CgAssetData data(String id, Object tree, int depth) {
        if (!(tree instanceof Map<?, ?> map)) throw new CgAssetException(id + " is not a material");
        CgAssetData parent = null;
        if (map.get("parent") instanceof String named) {
            if (depth > 16) throw new CgAssetException(id + " is among its own parents");
            int colon = named.indexOf(':');
            String text = load(named.substring(0, colon + 1) + "materials/" + named.substring(colon + 1) + ".yaml");
            if (text == null) return null;
            parent = data(named, YamlDocument.tree(text), depth + 1);
            if (parent == null) return null;
        }
        return CgAssetData.of(id, CgLookKinds.MATERIAL, map, parent);
    }

    private void compile() {
        try {
            String shader;
            CgMaterialDefinition definition = null;
            if (asset) {
                CgAssetData data = data("preview:" + document.resource().name(), YamlDocument.tree(text()), 0);
                if (data == null) return;
                Object named = data.resolved().get("shader");
                if (!(named instanceof String path)) throw new CgAssetException("This material names no shader, nor does a parent");
                shader = load(path);
                if (shader == null) return;
                String written = shader;
                definition = CgMaterialDefinitions.compile(data, new CgMaterialArchetypes() {
                    @Override
                    public CgShaderSpec parse(String at) {
                        return CgShaderSpec.read(written, at);
                    }

                    @Override
                    public CgMaterialDomain domain(String at) {
                        return CgMaterialDomain.ofSource(written);
                    }
                });
                if (!path.equals(name.getText())) name.setText(path);
            } else {
                shader = text();
                CgShaderSpec.read(shader, document.resource().name());
                name.setText(document.resource().name());
            }
            source = shader;
            values = definition;
            domain = CgMaterialDomain.ofSource(shader);
            revision++;
            broken = "";
            show();
        } catch (RuntimeException wrong) {
            broken = wrong.getMessage() == null ? wrong.toString() : wrong.getMessage();
        }
    }

    private CgMaterialInstance card() {
        if (cardRevision != revision) {
            cardRevision = revision;
            if (card != null) card.delete();
            card = CgMaterial.fromSource(source).instance();
            apply(card);
        }
        return card;
    }

    /** The asset's own values, over the shader's defaults. */
    private void apply(CgMaterialInstance instance) {
        if (values == null) return;
        for (Map.Entry<String, float[]> each : values.constants().entrySet()) {
            float[] v = each.getValue();
            if (v.length == 1) instance.set1f(each.getKey(), v[0]);
            else if (v.length == 2) instance.vec2(each.getKey(), v[0], v[1]);
            else if (v.length == 4) instance.vec4(each.getKey(), v[0], v[1], v[2], v[3]);
            else instance.array(each.getKey(), v);
        }
        int unit = 0;
        for (Map.Entry<String, CgMaterialDefinition.Texture> each : values.textures().entrySet()) {
            CgSampler sampler = CgTextureSettings.sampler(each.getValue().sampler());
            CgTexture texture = each.getValue().resolve();
            if (sampler == null) instance.sampler(each.getKey(), unit++, texture);
            else instance.sampler(each.getKey(), unit++, texture, sampler);
        }
    }

    @Override
    public void disposeView() {
        document.diagnostics().changeOne(OWNER, null);
        followed.values().forEach(FollowedFile::close);
        followed.clear();
        if (card != null) card.delete();
        card = null;
        if (renderer != null) renderer.delete();
        renderer = null;
    }

    // ── Drawing ─────────────────────────────────────────────────────────

    private final class Surface extends UIElement implements DataProvider {

        Surface() {
            addClass("material-surface");
            setFocusPolicy(FocusPolicy.CLICK);
            onMouseDown.connect(event -> {
                if (event.getButtonId() != 0 || isFlat()) return;
                if (event.getDetail() == 2) {
                    resetView();
                    return;
                }
                dragYaw = yaw;
                dragPitch = pitch;
                // The shape's radius on screen: one radian a radius, so the point grabbed follows the pointer
                float perUnit = 2f / Math.max(1f, Math.min(box().width(), box().height()) * zoom);
                setState(DRAGGING_STATE, true);
                Drag.start(this, event.getPosition().x(), event.getPosition().y(), event.getButtonId(), null, 0f, new Drag.Listener() {
                    @Override
                    public void onDragUpdate(float mouseX, float mouseY, float startX, float startY, float dx, float dy) {
                        yaw = dragYaw + dx * perUnit;
                        // Short of the poles, where the view basis degenerates
                        pitch = Math.max(-PITCH_LIMIT, Math.min(PITCH_LIMIT, dragPitch + dy * perUnit));
                    }

                    @Override
                    public void onDragEnd(float mouseX, float mouseY, float startX, float startY) {
                        setState(DRAGGING_STATE, false);
                    }

                    @Override
                    public void onDragCancel() {
                        yaw = dragYaw;
                        pitch = dragPitch;
                        setState(DRAGGING_STATE, false);
                    }
                });
            });
            onMouseScroll.connect(event -> {
                zoomTarget = Math.max(0.25f, Math.min(4f, zoomTarget * (event.getScroll() > 0 ? 1f / ZOOM_STEP : ZOOM_STEP)));
                event.preventDefault();
                event.stopPropagation();
            });
        }

        @Override
        public Object getData(DataKey<?> key) {
            return key == MATERIAL ? MaterialPreview.this : null;
        }

        private CgGraphTexture picture;

        @Override
        public void paintContent(CgUiPaintContext ctx, Box box) {
            super.paintContent(ctx, box);
            float w = box.width(), h = box.height();
            if (source == null || w <= 0f || h <= 0f) return;
            if (renderer == null) {
                renderer = new CgMainPreviewRenderer();
                renderer.pause(paused);
            }
            // A UI material is a flat card seen head on: the quad, at a size that leaves room round it
            boolean flat = isFlat();
            if (flat) {
                float cardW = Math.min(w - 32f, 360f), cardH = Math.min(h - 32f, cardW * 0.625f);
                if (cardW <= 0f || cardH <= 0f) return;
                ctx.canvas().box((w - cardW) / 2f, (h - cardH) / 2f, cardW, cardH).material(card()).draw();
                return;
            }
            // At the box's own device pixels, so it is as sharp as the screen at any size and UI scale
            float scale = ctx.canvas().deviceScale();
            int pixelsWide = Math.round(w * scale), pixelsHigh = Math.round(h * scale);
            ctx.passes(recording -> picture = renderer.renderSource(source, MaterialPreview.this::apply, revision, mesh,
                    yaw, pitch, zoom, pixelsWide, pixelsHigh, recording));
            // Bottom-left origin in the target, top-left in the UI
            if (picture != null) ctx.canvas().box(0f, 0f, w, h).fill(picture).region(0f, 1f, 1f, 0f).draw();
        }
    }
}
