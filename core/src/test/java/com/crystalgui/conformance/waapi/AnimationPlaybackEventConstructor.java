package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;

final class AnimationPlaybackEventConstructor extends WaapiPage {

    AnimationPlaybackEventConstructor() {
        super("web-animations/interfaces/AnimationPlaybackEvent/constructor.html");
        leaveOut("Event created without an event parameter has null time values", "there is no event object here: the signal gives the Animation");
        leaveOut("Created event reflects times specified in constructor", "there is no event object here: the signal gives the Animation");
    }
}
