package com.crystalgui.widget.media;

import com.crystalgui.core.data.DataKey;

/**
 * Something around a video that can get out of its way, as a site's theater mode does. A {@link UIVideo} inside one
 * offers the button and the T key; one with no host around it offers neither.
 *
 * <pre>{@code
 * final class Page extends UIElement implements DataProvider, TheaterHost {
 *     public Object getData(DataKey<?> key) { return key == TheaterHost.KEY ? this : null; }
 *     public boolean isTheater() { return hasState("theater"); }
 *     public void theater(boolean on) { setState("theater", on); }     // the sheet hides what is around the video
 * }
 * }</pre>
 */
public interface TheaterHost {

    DataKey<TheaterHost> KEY = DataKey.create("theaterHost", TheaterHost.class);

    boolean isTheater();

    void theater(boolean on);
}
