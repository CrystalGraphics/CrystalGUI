package com.crystalgui.gauntlet.studio;

import com.crystalgraphics.serialization.format.CgJsonOps;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.ui.dom.UIDocument;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import javax.annotation.Nullable;
import com.crystalgraphics.variable.CgVar;
import java.util.Map;

/**
 * A stage's still written as numbers with no window and no painting: its document is built, framed until two dumps match
 * and written, all in one frame of the game.
 *
 * <pre>{@code
 * if (StudioDirect.takes(shot)) files.text(out(id + ".numbers"), StudioDirect.numbers(shot, scale));
 * }</pre>
 *
 * <p>Only a still that needs nothing of a window: no clip, pointer or other action, application, theme, scoped sheet or
 * log line it expects.
 * Its numbers are not a painted shot's line for line, so compare two records taken this way.</p>
 */
final class StudioDirect {

    private static final String STAGE = "studio:stage";
    private static final String FILL = ".studio-direct { width: 100%; height: 100%; }";
    /** The window's title bar, unscaled: a shot's window is measured with it. */
    private static final float TITLE_BAR = 40f;
    private static final float SETTLE = 3f, STEP = 0.5f;
    private static final int MOST_FRAMES = 20;

    private StudioDirect() {
    }

    private static final boolean ON = CgVar.bool("crystalgui.studio.direct", true, CgVar.DEV | CgVar.RESTART,
            "The picture studio writes a stage's still with no window; off, every shot is taken as its picture is.").get();

    static boolean takes(JsonObject shot) {
        if (!ON || !shot.has("numbers") || !shot.has("stage")) return false;
        for (String key : new String[] {"clip", "do", "app", "theme", "game", "opening", "expects"}) {
            if (shot.has(key)) return false;
        }
        if (shot.has("sheets")) {
            for (Map.Entry<String, JsonElement> sheet : shot.getAsJsonObject("sheets").entrySet()) {
                if (!sheet.getKey().equals(STAGE)) return false;
            }
        }
        return !CgJsonOps.toText(shot.get("stage")).contains(StudioStage.SCOPED);
    }

    static String numbers(JsonObject shot, float scale) {
        float width = 480f, height = 360f;
        if (shot.has("window")) {
            JsonArray window = shot.getAsJsonArray("window");
            width = window.get(2).getAsFloat();
            height = window.get(3).getAsFloat();
        }
        width *= scale;
        height = (height - TITLE_BAR) * scale;

        StudioStage lane = StudioStage.lane(0);
        lane.document(CgJsonOps.toText(shot.get("stage")));
        UIDocument document = new UIDocument();
        UiThemeManager themes = UiThemeManager.getInstance();
        themes.installInto(document.styles());
        themes.followUserSettings();
        document.addClass(CgUiScreen.ROOT_CLASS);
        if (shot.has("sheets")) {
            for (Map.Entry<String, JsonElement> sheet : shot.getAsJsonObject("sheets").entrySet()) {
                document.styles().addStylesheet(StyleSheet.parse(sheet.getValue().getAsString()));
            }
        }
        document.styles().setZoom(scale, 1f);
        // As a window's content area sizes the page it shows
        document.styles().addStylesheet(StyleSheet.parse(FILL));
        document.append(lane.page().addClass("studio-direct"));
        String last = null;
        for (int i = 0; i < MOST_FRAMES; i++) {
            document.frame(i == 1 ? SETTLE : STEP, width, height);
            String dump = dump(document);
            // The first frames resolve what a page takes from its own styles
            if (i > 2 && dump.equals(last)) return done(document, dump);
            last = dump;
        }
        return done(document, last);
    }

    private static String dump(UIDocument document) {
        StringBuilder out = new StringBuilder();
        StudioNumbers.write(out, "stage", document, document);
        return out.toString();
    }

    private static String done(UIDocument document, @Nullable String dump) {
        // Off the tree, so what the page subscribed to lets go
        document.children().stream().toList().forEach(document::remove);
        return dump;
    }
}
