package com.crystalgui.ui.contract;

import com.crystalgraphics.serialization.CgStateMap;

/**
 * How a widget is being looked at (a scroll offset, an expanded row), kept with an application's snapshot so an
 * instance rebuilt after an eviction or a restart opens as it was left. Not authored state: a {@link State} never
 * declares it, and a server never sends it.
 *
 * <pre>{@code
 * public class ScrollerView extends UIElement implements ViewState {
 *     @Override public void saveView(CgStateMap<?> out) { out.putFloat("top", scrollTop()); }
 *     @Override public void restoreView(CgStateMap<?> in) { setScroll(0f, in.getFloat("top", 0f)); }
 * }
 * }</pre>
 *
 * <ul>
 *   <li>Only a widget with an id is kept: the id is how the rebuilt page finds it again.</li>
 *   <li>{@code restoreView} runs before the rebuilt page's first layout, so a value that needs a measured size is
 *       aimed at, not clamped.</li>
 * </ul>
 */
public interface ViewState {

    void saveView(CgStateMap<?> out);

    void restoreView(CgStateMap<?> in);
}
