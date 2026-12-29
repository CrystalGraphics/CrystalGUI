package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/display-none-transition-finished.html}. */
final class CssDisplayNoneTransition extends CssPage {

    CssDisplayNoneTransition() {
        super("css/css-transitions/display-none-transition-finished.html",
                ".partial-box { display: block; opacity: 1; transition: display 100s allow-discrete, opacity 100s } .partial-box.hidden { display: none; opacity: 0 } .fade-box { opacity: 1; transition: opacity 100s }");
        leaveOut("Closing dialog allow-discrete transitions finish cleanly without canceling", "no top layer overlay property");
        leaveOut("On-demand style flush to display:none after transitions reach end does not cancel them", "no top layer overlay property");
        leaveOut("Hiding popover allow-discrete transitions finish cleanly without canceling", "no top layer overlay property");
        leaveOut("On-demand style flush to display:none after popover transitions reach end does not cancel them", "no top layer overlay property");
        leaveOut("Light-dismissing popover via pointer click finishes allow-discrete transitions without canceling", "no top layer overlay property");
        css("Completed display transition finishes while still-running sibling transition cancels", () -> {
            UIElement div = addDiv();
            div.addClass("partial-box");
            List<String> said = transitions(div);
            frames(2);
            div.addClass("hidden");
            List<Animation> both = div.getAnimations();
            assertEquals(2, both.size());
            Animation display = both.stream().filter(each -> each.transitionProperty().equals("display")).findFirst().get();
            Animation opacity = both.stream().filter(each -> each != display).findFirst().get();
            ready(display);
            ready(opacity);
            frame(16);
            display.currentTime(100_000);
            assertEquals("NONE", styleOf(div, "display"));
            frames(2);
            assertEquals(List.of("END display"), said.stream().filter(each -> each.startsWith("END")).map(each -> each.substring(0, each.lastIndexOf(' '))).toList());
            assertEquals(List.of("CANCEL opacity"), said.stream().filter(each -> each.startsWith("CANCEL")).map(each -> each.substring(0, each.lastIndexOf(' '))).toList());
            assertEquals(PlayState.FINISHED, display.playState());
            assertEquals(PlayState.IDLE, opacity.playState());
        });
        css("Retargeting or removing transition-property after transition reaches end finishes cleanly", () -> {
            for (String mode : List.of("remove-property", "retarget")) {
                UIElement div = addDiv();
                div.addClass("fade-box");
                List<String> said = transitions(div);
                frames(2);
                style(div, "opacity", "0");
                Animation anim = div.getAnimations().get(0);
                assertEquals("opacity", anim.transitionProperty());
                ready(anim);
                frame(16);
                anim.currentTime(100_000);
                if (mode.equals("remove-property")) style(div, "transition-property", "none");
                else style(div, "opacity", "0.5");
                styleOf(div, "opacity");
                frames(2);
                assertEquals(mode + said, 1, said.stream().filter(each -> each.startsWith("END opacity")).count());
                assertEquals(mode + said, 0, said.stream().filter(each -> each.startsWith("CANCEL")).count());
                assertEquals(mode, PlayState.FINISHED, anim.playState());
            }
        });
    }
}
