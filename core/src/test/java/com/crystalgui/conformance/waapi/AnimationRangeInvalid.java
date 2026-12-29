package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;

final class AnimationRangeInvalid extends WaapiPage {

    AnimationRangeInvalid() {
        super("web-animations/interfaces/Animation/animation-range-invalid.html");
        leaveOut("range 0", "Chrome fails it too");
        leaveOut("range 1", "Chrome fails it too");
        leaveOut("range 2", "Chrome fails it too");
        leaveOut("range 3", "Chrome fails it too");
        leaveOut("range 4", "Chrome fails it too");
        leaveOut("range 5", "Chrome fails it too");
        leaveOut("range 6", "Chrome fails it too");
        leaveOut("range 7", "Chrome fails it too");
        leaveOut("range 8", "Chrome fails it too");
        leaveOut("range 9", "Chrome fails it too");
        leaveOut("Range with invalid range name via dictionary");
    }
}
