package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.KeyframeEffect;

final class KeyframeEffectGetKeyframes extends WaapiPage {

    KeyframeEffectGetKeyframes() {
        super("web-animations/interfaces/KeyframeEffect/getKeyframes.html");
        leaveOut("getKeyframes() should serialize its css values with a on keyframe sequence which requires value serilaization of its values", "keyframe values come back as written");
    }
}
