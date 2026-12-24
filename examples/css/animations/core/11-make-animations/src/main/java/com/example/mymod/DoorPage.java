package com.example.mymod;

import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;

/** A door with a password. A wrong one shakes the text box. */
public final class DoorPage extends UIElement {

    public DoorPage() {
        addClass("page");
        UIText question = new UIText("Who goes there?");
        TextField password = new TextField();
        password.setText("a friend");

        Button knock = new Button("Knock");
        knock.onPressed.connect(() -> password.animate(300,
                Keyframe.at(0.2).set("translate", "-8px 0"), Keyframe.at(0.4).set("translate", "8px 0"),
                Keyframe.at(0.6).set("translate", "-5px 0"), Keyframe.at(0.8).set("translate", "5px 0")));

        append(question, password, knock);
    }
}
