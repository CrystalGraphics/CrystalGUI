package com.crystalgui.conformance.waapi;

final class AnimationTriggerEvents extends WaapiPage {

    AnimationTriggerEvents() {
        super("web-animations/animation-trigger/");
        leaveOut("event trigger 0", "Chrome fails it too");
        leaveOut("event trigger 1", "Chrome fails it too");
        leaveOut("event trigger 2", "Chrome fails it too");
        leaveOut("event trigger 3", "Chrome fails it too");
        leaveOut("event trigger 4", "Chrome fails it too");
    }
}
