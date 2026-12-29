package com.crystalgui.conformance.waapi;

final class Framed extends WaapiPage {

    Framed() {
        super("web-animations/interfaces/Animatable/getAnimations-iframe.html");
        leaveOut("Returns view transition animations with pseudoElement option", "Chrome fails it too");
        leaveOut("Iframe style flush", "there are no frames within a document here");
        leaveOut("sibling-iframe-timeline", "there are no frames within a document here");
        leaveOut("no browsing context 0", "there is no document without a window here");
        leaveOut("no browsing context 1", "there is no document without a window here");
        leaveOut("no browsing context 2", "there is no document without a window here");
        leaveOut("no browsing context 3", "there is no document without a window here");
    }
}
