package com.crystalgui.gauntlet.studio;

/** Why a shot can't be taken as asked: its own picture is dropped, and the next shot still plays. */
final class StudioFault extends RuntimeException {

    StudioFault(String why) {
        super(why);
    }
}
