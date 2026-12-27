package com.crystalgui.workbench.preview;

import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.document.Document;
import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.html.view.HtmlFrame;
import com.crystalgui.html.view.HtmlView;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.workbench.WorkbenchContext;

/** An HTML file as a browser shows it, in a window as large as the preview. Its stylesheets are read, and its scripts are not. */
public final class HtmlPreview extends PagePreview {

    public static final String CLASS = "html-preview";

    private static final String ZOOM = "page.zoom";
    /** Chromium's, in percent ({@code components/zoom/page_zoom_constants.cc}). */
    private static final int[] ZOOMS = {25, 33, 50, 67, 75, 80, 90, 100, 110, 125, 150, 175, 200, 250, 300, 400, 500};

    private final HtmlFrame frame = new HtmlFrame(host);
    private int zoom = 100;

    public HtmlPreview(WorkbenchContext workbench, Document document) {
        super(workbench, document);
        root.addClass(CLASS);
        holds(frame);
    }

    @Override
    public HtmlView page() {
        return frame.page();
    }

    /** The window the page is in. */
    public HtmlFrame frame() {
        return frame;
    }

    @Override
    public ScrollerView scroller() {
        return frame.scroller();
    }

    @Override
    protected HtmlNode read(String text) {
        return HtmlParser.document(text);
    }

    /** How big the page is, in percent. */
    public int zoom() {
        return zoom;
    }

    @Override
    public void zoomBy(int steps) {
        int to = zoom;
        for (int each : ZOOMS) {
            if (steps > 0 && each > zoom) {
                to = each;
                break;
            }
            if (steps < 0 && each < zoom) to = each;
        }
        zoomTo(to);
    }

    @Override
    public void resetZoom() {
        zoomTo(100);
    }

    @Override
    public boolean canZoom(int steps) {
        return steps > 0 ? zoom < ZOOMS[ZOOMS.length - 1] : zoom > ZOOMS[0];
    }

    private void zoomTo(int percent) {
        zoom = percent;
        frame.setZoom(percent / 100f);
        pill.show("Zoom: " + percent + "%", "Reset to 100%");
    }

    @Override
    public <T> void writeViewState(CgStateMap<T> out) {
        super.writeViewState(out);
        out.putInt(ZOOM, zoom);
    }

    @Override
    public <T> void readViewState(CgStateMap<T> in) {
        super.readViewState(in);
        zoom = in.getInt(ZOOM, 100);
        frame.setZoom(zoom / 100f);
    }
}
